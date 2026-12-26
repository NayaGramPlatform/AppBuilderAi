package com.example.data.ai

import android.util.Log
import com.example.data.model.AppProject
import com.example.data.model.ChatMessage
import com.example.data.model.ConsoleEntry
import com.example.data.model.ValidationReport
import com.google.firebase.Firebase
import com.google.firebase.ai.GenerativeModel
import com.google.firebase.ai.ai
import com.google.firebase.ai.type.Content
import com.google.firebase.ai.type.QuotaExceededException
import com.google.firebase.ai.type.RequestTimeoutException
import com.google.firebase.ai.type.ServerException
import com.google.firebase.ai.type.ThinkingLevel
import com.google.firebase.ai.type.content
import com.google.firebase.ai.type.generationConfig
import com.google.firebase.ai.type.thinkingConfig
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.TimeoutCancellationException
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.withTimeout

private const val TAG = "AiAssistantRepo"
private const val PRIMARY_TIMEOUT_MS = 25_000L
private const val FALLBACK_TIMEOUT_MS = 35_000L

private val TRANSIENT_HTTP_STATUS_REGEX = Regex("\\b(?:429|503|504)\\b")
private val NON_TRANSIENT_HTTP_STATUS_REGEX = Regex("\\b(?:400|401|403)\\b")
private val TRANSIENT_SERVER_ERROR_PHRASES = listOf(
    "unavailable",
    "overloaded",
    "high demand",
    "resource exhausted",
    "resource_exhausted",
    "quota",
    "rate limit",
    "too many requests",
    "deadline exceeded"
)

class AiAssistantRepository {

    private val systemPrompt = content {
        text(
            """
            You are Nova AI, the friendly Smart Coding & Error Assistant inside Nova Builder, a mobile Android app building platform where creators build real apps using HTML, CSS, JavaScript, templates, and Android Gradle / GitHub Actions exports.
            Guidelines:
            - Respond warmly and clearly in the exact same language as the user (natural Bengali if the user writes in Bengali, otherwise English).
            - When explaining an error, state the root cause briefly and give the exact fix.
            - Whenever the user asks you to write, edit, fix, redesign, or add a feature to code, ALWAYS return complete, ready-to-paste fenced code blocks with the exact language tag: ```html, ```css, or ```js (or a single self-contained ```html block when requested).
            - Nova Builder's UI automatically turns your fenced ```html / ```css / ```js blocks into dark IDE cards with Copy and Apply-to-Editor buttons—so keep code inside fenced blocks clean, complete, and free of placeholder ellipses (...).
            - Defensive web rules for Nova Builder WebView preview:
              * Always use optional chaining (`el?.addEventListener(...)`) or null checks before attaching listeners.
              * Always wrap `localStorage` access inside `try { ... } catch (e) {}`.
              * Build responsive mobile-first layouts with comfortable touch targets and crisp contrast.
            """.trimIndent()
        )
    }

    private fun createModel(modelName: String, level: ThinkingLevel): GenerativeModel =
        Firebase.ai.generativeModel(
            modelName = modelName,
            systemInstruction = systemPrompt,
            generationConfig = generationConfig {
                thinkingConfig = thinkingConfig {
                    thinkingLevel = level
                }
            }
        )

    private val primaryModel by lazy {
        createModel("gemini-4-hydrogen", ThinkingLevel.LOW)
    }

    private val fallbackModel by lazy {
        createModel("gemini-3.5-flash-lite", ThinkingLevel.MINIMAL)
    }

    private fun isTransientFailure(e: Exception): Boolean {
        if (e is RequestTimeoutException || e is QuotaExceededException) return true
        if (e is ServerException) {
            val msg = e.message.orEmpty().lowercase()
            if ("app check" in msg || NON_TRANSIENT_HTTP_STATUS_REGEX.containsMatchIn(msg)) {
                return false
            }
            return TRANSIENT_HTTP_STATUS_REGEX.containsMatchIn(msg) ||
                TRANSIENT_SERVER_ERROR_PHRASES.any { it in msg }
        }
        return false
    }

    private suspend fun <T> runWithFallback(block: suspend (GenerativeModel) -> T): T {
        try {
            return withTimeout(PRIMARY_TIMEOUT_MS) { block(primaryModel) }
        } catch (e: TimeoutCancellationException) {
            currentCoroutineContext().ensureActive()
            Log.w(TAG, "Primary model timed out; failing over to flash-lite", e)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            if (!isTransientFailure(e)) throw e
            Log.w(TAG, "Primary model transient error; failing over to flash-lite", e)
        }
        return withTimeout(FALLBACK_TIMEOUT_MS) { block(fallbackModel) }
    }

    suspend fun streamReply(
        history: List<ChatMessage>,
        userPrompt: String,
        activeProject: AppProject?,
        validationReport: ValidationReport?,
        consoleLogs: List<ConsoleEntry>,
        onChunk: (String) -> Unit
    ): String {
        val isReady = try {
            com.google.firebase.FirebaseApp.getInstance()
            true
        } catch (_: IllegalStateException) {
            false
        }
        if (!isReady) {
            throw IllegalStateException(
                "AI Assistant সংযোগের জন্য এই অ্যাপ বিল্ডের Firebase কনফিগারেশন (${com.example.BuildConfig.APPLICATION_ID}) পাওয়া যায়নি।\n\n" +
                    "সমাধান:\n" +
                    "1. Firebase Console-এ '${com.example.BuildConfig.APPLICATION_ID}' প্যাকেজ নাম ও Release SHA-1/SHA-256 যোগ করুন।\n" +
                    "2. নতুন google-services.json ডাউনলোড করে app/ ফোল্ডারে (বা GitHub Secret GOOGLE_SERVICES_JSON_BASE64-এ) আপডেট করে পুনরায় বিল্ড করুন।"
            )
        }
        val contextSummary = buildString {
            if (activeProject != null) {
                appendLine("[Active Project Context]")
                appendLine("Name: ${activeProject.name} | Package: ${activeProject.packageName}")
                appendLine("Version: ${activeProject.versionName} (${activeProject.versionCode}) | JS Enabled: ${activeProject.jsEnabled}")
                appendLine("HTML snippet (${activeProject.htmlCode.length} chars):\n${activeProject.htmlCode.take(2500)}")
                appendLine("CSS snippet (${activeProject.cssCode.length} chars):\n${activeProject.cssCode.take(1500)}")
                appendLine("JS snippet (${activeProject.jsCode.length} chars):\n${activeProject.jsCode.take(1500)}")
            }
            if (validationReport != null && (validationReport.errorCount > 0 || validationReport.warningCount > 0)) {
                appendLine("[Latest Build Validation Log]")
                appendLine(validationReport.logText.take(2000))
            }
            if (consoleLogs.isNotEmpty()) {
                appendLine("[Recent WebView Console]")
                consoleLogs.takeLast(8).forEach {
                    appendLine("${it.level} (L${it.lineNumber}): ${it.message}")
                }
            }
        }

        val chatHistory: List<Content> = history
            .filter { !it.isError && it.text.isNotBlank() }
            .takeLast(8)
            .map { msg ->
                content(if (msg.isUser) "user" else "model") {
                    text(msg.text)
                }
            }

        val enrichedPrompt = if (contextSummary.isNotBlank()) {
            "$contextSummary\n\n[User Request]\n$userPrompt"
        } else {
            userPrompt
        }

        return runWithFallback { model ->
            val chat = model.startChat(history = chatHistory)
            val buffer = StringBuilder()
            chat.sendMessageStream(enrichedPrompt).collect { chunk ->
                val delta = chunk.text
                if (!delta.isNullOrEmpty()) {
                    buffer.append(delta)
                    onChunk(buffer.toString())
                }
            }
            buffer.toString()
        }
    }
}
