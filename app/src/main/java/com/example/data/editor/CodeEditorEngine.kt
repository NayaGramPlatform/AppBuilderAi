package com.example.data.editor

import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.OffsetMapping
import androidx.compose.ui.text.input.TransformedText
import androidx.compose.ui.text.input.VisualTransformation
import com.example.ui.theme.SyntaxAttr
import com.example.ui.theme.SyntaxComment
import com.example.ui.theme.SyntaxKeyword
import com.example.ui.theme.SyntaxNumber
import com.example.ui.theme.SyntaxProperty
import com.example.ui.theme.SyntaxString
import com.example.ui.theme.SyntaxTag

enum class CodeLanguage { HTML, CSS, JS, JSON, PLAIN }

data class FindReplaceResult(
    val updatedText: String,
    val matchCount: Int,
    val replacedCount: Int
)

data class AutoCloseResult(
    val text: String,
    val cursor: Int
)

data class CodeSuggestion(
    val label: String,
    val insertText: String,
    val detail: String
)

/**
 * Pure Kotlin engine backing NG AppBuilder's Advanced Code Editor:
 * - Syntax highlighting for HTML, CSS, JavaScript, and JSON
 * - Auto-indentation & formatting
 * - Auto-closing brackets, quotes, and HTML tags
 * - Find & Replace with match counting
 * - Context-aware autocomplete suggestions
 * - Bounded Undo/Redo history stack
 */
object CodeEditorEngine {

    private val VOID_HTML_TAGS = setOf(
        "area", "base", "br", "col", "embed", "hr", "img", "input",
        "link", "meta", "param", "source", "track", "wbr"
    )

    private val HTML_COMMENT_REGEX = Regex("<!--[\\s\\S]*?-->")
    private val HTML_TAG_REGEX = Regex("</?[a-zA-Z!][a-zA-Z0-9:-]*|/?>")
    private val HTML_ATTR_REGEX = Regex("\\b([a-zA-Z_:][a-zA-Z0-9_.:-]*)(?=\\s*=)")
    private val STRING_REGEX = Regex("\"(?:\\\\.|[^\"\\\\])*\"|'(?:\\\\.|[^'\\\\])*'|`(?:\\\\.|[^`\\\\])*`")

    private val BLOCK_COMMENT_REGEX = Regex("/\\*[\\s\\S]*?\\*/")
    private val LINE_COMMENT_REGEX = Regex("//.*")
    private val CSS_PROP_REGEX = Regex("(?<=^|[;{\\s])([a-zA-Z-]+)(?=\\s*:)", RegexOption.MULTILINE)
    private val CSS_COLOR_REGEX = Regex("#[0-9a-fA-F]{3,8}\\b")
    private val CSS_SELECTOR_REGEX = Regex("([.#]?[a-zA-Z_][a-zA-Z0-9_-]*)(?=\\s*[,{])")

    private val JS_KEYWORD_REGEX = Regex(
        "\\b(const|let|var|function|return|if|else|for|while|do|switch|case|break|continue|new|try|catch|finally|throw|async|await|class|extends|import|export|from|default|true|false|null|undefined|typeof|this|document|window|console)\\b"
    )
    private val NUMBER_REGEX = Regex("\\b\\d+(?:\\.\\d+)?(?:px|rem|em|vh|vw|%|ms|s)?\\b")

    fun languageForFileName(fileName: String): CodeLanguage =
        when (fileName.substringAfterLast('.', "").lowercase()) {
            "html", "htm" -> CodeLanguage.HTML
            "css" -> CodeLanguage.CSS
            "js", "mjs", "ts" -> CodeLanguage.JS
            "json" -> CodeLanguage.JSON
            else -> CodeLanguage.PLAIN
        }

    fun visualTransformation(language: CodeLanguage): VisualTransformation =
        VisualTransformation { text ->
            TransformedText(highlightCode(text.text, language), OffsetMapping.Identity)
        }

    fun highlightCode(code: String, language: CodeLanguage): AnnotatedString {
        if (code.isEmpty() || language == CodeLanguage.PLAIN) {
            return AnnotatedString(code)
        }
        val builder = AnnotatedString.Builder(code)
        when (language) {
            CodeLanguage.HTML -> {
                applyRegex(builder, HTML_TAG_REGEX, code, SpanStyle(color = SyntaxTag, fontWeight = FontWeight.SemiBold))
                applyRegex(builder, HTML_ATTR_REGEX, code, SpanStyle(color = SyntaxAttr))
                applyRegex(builder, STRING_REGEX, code, SpanStyle(color = SyntaxString))
                applyRegex(builder, HTML_COMMENT_REGEX, code, SpanStyle(color = SyntaxComment, fontStyle = FontStyle.Italic))
            }
            CodeLanguage.CSS -> {
                applyRegex(builder, CSS_SELECTOR_REGEX, code, SpanStyle(color = SyntaxTag, fontWeight = FontWeight.Medium))
                applyRegex(builder, CSS_PROP_REGEX, code, SpanStyle(color = SyntaxProperty))
                applyRegex(builder, NUMBER_REGEX, code, SpanStyle(color = SyntaxNumber))
                applyRegex(builder, CSS_COLOR_REGEX, code, SpanStyle(color = SyntaxKeyword, fontWeight = FontWeight.Medium))
                applyRegex(builder, STRING_REGEX, code, SpanStyle(color = SyntaxString))
                applyRegex(builder, BLOCK_COMMENT_REGEX, code, SpanStyle(color = SyntaxComment, fontStyle = FontStyle.Italic))
            }
            CodeLanguage.JS -> {
                applyRegex(builder, NUMBER_REGEX, code, SpanStyle(color = SyntaxNumber))
                applyRegex(builder, JS_KEYWORD_REGEX, code, SpanStyle(color = SyntaxKeyword, fontWeight = FontWeight.SemiBold))
                applyRegex(builder, STRING_REGEX, code, SpanStyle(color = SyntaxString))
                applyRegex(builder, BLOCK_COMMENT_REGEX, code, SpanStyle(color = SyntaxComment, fontStyle = FontStyle.Italic))
                applyRegex(builder, LINE_COMMENT_REGEX, code, SpanStyle(color = SyntaxComment, fontStyle = FontStyle.Italic))
            }
            CodeLanguage.JSON -> {
                applyRegex(builder, NUMBER_REGEX, code, SpanStyle(color = SyntaxNumber))
                applyRegex(builder, Regex("\\b(true|false|null)\\b"), code, SpanStyle(color = SyntaxKeyword, fontWeight = FontWeight.SemiBold))
                applyRegex(builder, STRING_REGEX, code, SpanStyle(color = SyntaxString))
                applyRegex(builder, Regex("\"[^\"]+\"(?=\\s*:)"), code, SpanStyle(color = SyntaxAttr))
            }
            CodeLanguage.PLAIN -> Unit
        }
        return builder.toAnnotatedString()
    }

    private fun applyRegex(
        builder: AnnotatedString.Builder,
        regex: Regex,
        source: String,
        style: SpanStyle
    ) {
        regex.findAll(source).forEach { match ->
            if (match.range.first <= match.range.last && match.range.last < source.length) {
                builder.addStyle(style, match.range.first, match.range.last + 1)
            }
        }
    }

    fun formatCode(code: String, language: CodeLanguage): String {
        val rawLines = code.replace("\r\n", "\n").split('\n')
        if (rawLines.isEmpty()) return code
        return when (language) {
            CodeLanguage.HTML -> formatHtml(rawLines)
            CodeLanguage.CSS, CodeLanguage.JS, CodeLanguage.JSON -> formatBraced(rawLines)
            CodeLanguage.PLAIN -> rawLines.joinToString("\n") { it.trimEnd() }
        }
    }

    private fun formatBraced(lines: List<String>): String {
        var indent = 0
        val out = mutableListOf<String>()
        for (raw in lines) {
            val line = raw.trim()
            if (line.isEmpty()) {
                out.add("")
                continue
            }
            if (line.startsWith("}") || line.startsWith("]") || line.startsWith(")")) {
                indent = (indent - 1).coerceAtLeast(0)
            }
            out.add("  ".repeat(indent) + line)
            val opens = line.count { it == '{' || it == '[' }
            val closes = line.count { it == '}' || it == ']' }
            val adjustedClose = if (line.startsWith("}") || line.startsWith("]")) closes - 1 else closes
            indent = (indent + opens - adjustedClose).coerceAtLeast(0)
        }
        return out.joinToString("\n")
    }

    private fun formatHtml(lines: List<String>): String {
        var indent = 0
        val out = mutableListOf<String>()
        val openTagRegex = Regex("^<([a-zA-Z][a-zA-Z0-9-]*)\\b[^>]*>$")
        val closeTagRegex = Regex("^</([a-zA-Z][a-zA-Z0-9-]*)\\s*>$")
        for (raw in lines) {
            val line = raw.trim()
            if (line.isEmpty()) {
                out.add("")
                continue
            }
            val isClosingFirst = line.startsWith("</")
            if (isClosingFirst) {
                indent = (indent - 1).coerceAtLeast(0)
            }
            out.add("  ".repeat(indent) + line)
            val closeOnly = closeTagRegex.matches(line)
            val openMatch = openTagRegex.find(line)
            if (!closeOnly && openMatch != null && !line.endsWith("/>")) {
                val tag = openMatch.groupValues[1].lowercase()
                if (tag !in VOID_HTML_TAGS && !line.contains("</$tag", ignoreCase = true)) {
                    indent += 1
                }
            }
        }
        return out.joinToString("\n")
    }

    fun applyAutoClose(
        oldText: String,
        newText: String,
        newCursor: Int,
        language: CodeLanguage
    ): AutoCloseResult {
        if (newText.length != oldText.length + 1 || newCursor <= 0 || newCursor > newText.length) {
            return AutoCloseResult(newText, newCursor)
        }
        val inserted = newText[newCursor - 1]
        val pair = when (inserted) {
            '{' -> "}"
            '(' -> ")"
            '[' -> "]"
            '"' -> "\""
            '\'' -> "'"
            else -> null
        }
        if (pair != null && language != CodeLanguage.PLAIN) {
            val nextChar = newText.getOrNull(newCursor)
            // Skip auto-quote if user is closing an existing quote
            if ((inserted == '"' || inserted == '\'') && nextChar == inserted) {
                return AutoCloseResult(newText, newCursor)
            }
            val updated = newText.substring(0, newCursor) + pair + newText.substring(newCursor)
            return AutoCloseResult(updated, newCursor)
        }
        if (inserted == '>' && language == CodeLanguage.HTML) {
            val before = newText.substring(0, newCursor)
            val tagMatch = Regex("<([a-zA-Z][a-zA-Z0-9-]*)[^/<>]*>$").find(before)
            if (tagMatch != null) {
                val tagName = tagMatch.groupValues[1]
                if (tagName.lowercase() !in VOID_HTML_TAGS && !before.endsWith("/>")) {
                    val closing = "</$tagName>"
                    val updated = newText.substring(0, newCursor) + closing + newText.substring(newCursor)
                    return AutoCloseResult(updated, newCursor)
                }
            }
        }
        return AutoCloseResult(newText, newCursor)
    }

    fun findAndReplace(
        code: String,
        query: String,
        replacement: String,
        replaceAll: Boolean,
        matchCase: Boolean = false
    ): FindReplaceResult {
        if (query.isEmpty()) return FindReplaceResult(code, 0, 0)
        val options = if (matchCase) emptySet() else setOf(RegexOption.IGNORE_CASE)
        val regex = Regex(Regex.escape(query), options)
        val matches = regex.findAll(code).count()
        if (matches == 0) return FindReplaceResult(code, 0, 0)
        val safeReplacement = Regex.escapeReplacement(replacement)
        return if (replaceAll) {
            FindReplaceResult(regex.replace(code, safeReplacement), matches, matches)
        } else {
            FindReplaceResult(regex.replaceFirst(code, safeReplacement), matches, 1)
        }
    }

    fun countMatches(code: String, query: String, matchCase: Boolean = false): Int {
        if (query.isEmpty()) return 0
        val options = if (matchCase) emptySet() else setOf(RegexOption.IGNORE_CASE)
        return Regex(Regex.escape(query), options).findAll(code).count()
    }

    fun suggestionsFor(prefix: String, language: CodeLanguage): List<CodeSuggestion> {
        val pool = when (language) {
            CodeLanguage.HTML -> htmlSuggestions
            CodeLanguage.CSS -> cssSuggestions
            CodeLanguage.JS -> jsSuggestions
            CodeLanguage.JSON -> jsonSuggestions
            CodeLanguage.PLAIN -> emptyList()
        }
        val clean = prefix.trim().lowercase()
        if (clean.isEmpty()) return pool.take(8)
        return pool.filter {
            it.label.lowercase().contains(clean) || it.detail.lowercase().contains(clean)
        }.ifEmpty { pool }.take(8)
    }

    private val htmlSuggestions = listOf(
        CodeSuggestion("div", "<div class=\"card\">\n  \n</div>", "Container"),
        CodeSuggestion("button", "<button class=\"btn\" id=\"\">Click</button>", "Button"),
        CodeSuggestion("section", "<section>\n  <h2>Title</h2>\n</section>", "Section"),
        CodeSuggestion("img", "<img src=\"assets/\" alt=\"Image\" />", "Image"),
        CodeSuggestion("input", "<input type=\"text\" placeholder=\"Enter...\" />", "Input"),
        CodeSuggestion("nav", "<nav class=\"nav\">\n  <a href=\"#\">Home</a>\n</nav>", "Navbar"),
        CodeSuggestion("form", "<form id=\"form\">\n  \n</form>", "Form"),
        CodeSuggestion("h1", "<h1>Heading</h1>", "Title"),
        CodeSuggestion("p", "<p>Paragraph text</p>", "Text"),
        CodeSuggestion("a", "<a href=\"https://\">Link</a>", "Anchor")
    )

    private val cssSuggestions = listOf(
        CodeSuggestion("display: flex", "display: flex;\n  align-items: center;\n  justify-content: space-between;", "Flexbox"),
        CodeSuggestion("display: grid", "display: grid;\n  grid-template-columns: repeat(2, 1fr);\n  gap: 12px;", "Grid"),
        CodeSuggestion("border-radius", "border-radius: 16px;", "Corners"),
        CodeSuggestion("box-shadow", "box-shadow: 0 8px 24px rgba(15, 40, 122, 0.12);", "Shadow"),
        CodeSuggestion("background", "background: #1D4ED8;", "Fill"),
        CodeSuggestion("padding", "padding: 16px;", "Spacing"),
        CodeSuggestion("color", "color: #FFFFFF;", "Text color"),
        CodeSuggestion("@media", "@media (max-width: 600px) {\n  \n}", "Responsive")
    )

    private val jsSuggestions = listOf(
        CodeSuggestion("console.log", "console.log(\"\");", "Debug log"),
        CodeSuggestion("getElementById", "document.getElementById(\"\")", "DOM lookup"),
        CodeSuggestion("addEventListener", "addEventListener(\"click\", () => {\n  \n});", "Click event"),
        CodeSuggestion("function", "function name() {\n  \n}", "Function"),
        CodeSuggestion("const", "const value = \"\";", "Constant"),
        CodeSuggestion("querySelector", "document.querySelector(\"\")", "CSS selector"),
        CodeSuggestion("localStorage", "localStorage.setItem(\"key\", JSON.stringify({}));", "Storage"),
        CodeSuggestion("try / catch", "try {\n  \n} catch (err) {\n  console.error(err);\n}", "Error guard")
    )

    private val jsonSuggestions = listOf(
        CodeSuggestion("key/value", "\"key\": \"value\"", "String field"),
        CodeSuggestion("array", "\"items\": []", "List"),
        CodeSuggestion("object", "\"config\": {\n  \n}", "Nested object")
    )
}

class UndoRedoStack(private val maxDepth: Int = 60) {
    private val undoStack = ArrayDeque<String>()
    private val redoStack = ArrayDeque<String>()

    val canUndo: Boolean get() = undoStack.isNotEmpty()
    val canRedo: Boolean get() = redoStack.isNotEmpty()

    fun pushSnapshot(previousText: String) {
        if (undoStack.lastOrNull() == previousText) return
        if (undoStack.size >= maxDepth) undoStack.removeFirst()
        undoStack.addLast(previousText)
        redoStack.clear()
    }

    fun undo(currentText: String): String? {
        if (undoStack.isEmpty()) return null
        redoStack.addLast(currentText)
        return undoStack.removeLast()
    }

    fun redo(currentText: String): String? {
        if (redoStack.isEmpty()) return null
        undoStack.addLast(currentText)
        return redoStack.removeLast()
    }

    fun clear() {
        undoStack.clear()
        redoStack.clear()
    }
}
