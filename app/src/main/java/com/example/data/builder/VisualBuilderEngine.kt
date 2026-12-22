package com.example.data.builder

import org.json.JSONArray
import org.json.JSONObject
import java.util.UUID

enum class VisualBlockType(val label: String, val badge: String) {
    NAVBAR("Navigation", "NAV"),
    TEXT("Text", "TXT"),
    BUTTON("Button", "BTN"),
    IMAGE("Image", "IMG"),
    INPUT("Input", "INP"),
    CARD("Card", "CRD"),
    CONTAINER("Container", "BOX");

    companion object {
        fun fromRaw(raw: String): VisualBlockType =
            entries.firstOrNull { it.name == raw } ?: TEXT
    }
}

data class VisualBlock(
    val id: String = UUID.randomUUID().toString().take(8),
    val type: VisualBlockType = VisualBlockType.TEXT,
    val text: String = "Heading",
    val subText: String = "",
    val bgColorHex: String = "#FFFFFF",
    val textColorHex: String = "#0F172A",
    val fontSizeSp: Int = 16,
    val borderColorHex: String = "#CBD5E1",
    val borderWidthPx: Int = 1,
    val radiusPx: Int = 14,
    val elevationPx: Int = 4,
    val alignment: String = "left", // "left", "center", "right"
    val paddingPx: Int = 16,
    val imageUrl: String = "https://images.unsplash.com/photo-1518770660439-4636190af475?w=600"
)

data class GeneratedVisualCode(
    val htmlCode: String,
    val cssCode: String
)

/**
 * Pure Kotlin engine for NG AppBuilder's Visual App Builder:
 * - JSON serialization/deserialization persisted inside AppProject.visualBlocksJson
 * - Safe block reordering
 * - Clean, responsive HTML + CSS generation synced directly into project code
 */
object VisualBuilderEngine {

    private val HEX_REGEX = Regex("^#[0-9a-fA-F]{6}$")
    private val ALLOWED_ALIGN = setOf("left", "center", "right")

    fun createDefaultBlock(
        type: VisualBlockType,
        primaryHex: String = "#1D4ED8",
        secondaryHex: String = "#0891B2"
    ): VisualBlock {
        val safePrimary = safeHex(primaryHex, "#1D4ED8")
        val safeSecondary = safeHex(secondaryHex, "#0891B2")
        return when (type) {
            VisualBlockType.NAVBAR -> VisualBlock(
                type = type,
                text = "My NG App",
                subText = "Home · Explore · Profile",
                bgColorHex = safePrimary,
                textColorHex = "#FFFFFF",
                fontSizeSp = 18,
                borderWidthPx = 0,
                radiusPx = 12,
                elevationPx = 6,
                alignment = "left",
                paddingPx = 16
            )
            VisualBlockType.TEXT -> VisualBlock(
                type = type,
                text = "Build Modern Android Apps",
                subText = "Edit this text in the Properties panel and sync directly to HTML/CSS.",
                bgColorHex = "#FFFFFF",
                textColorHex = "#0F172A",
                fontSizeSp = 22,
                borderWidthPx = 0,
                radiusPx = 12,
                elevationPx = 0,
                alignment = "left",
                paddingPx = 12
            )
            VisualBlockType.BUTTON -> VisualBlock(
                type = type,
                text = "Get Started",
                bgColorHex = safePrimary,
                textColorHex = "#FFFFFF",
                fontSizeSp = 16,
                borderWidthPx = 0,
                radiusPx = 14,
                elevationPx = 4,
                alignment = "center",
                paddingPx = 14
            )
            VisualBlockType.IMAGE -> VisualBlock(
                type = type,
                text = "Hero Preview Image",
                bgColorHex = "#E8EEF8",
                textColorHex = "#475569",
                fontSizeSp = 13,
                borderColorHex = "#CBD5E1",
                borderWidthPx = 1,
                radiusPx = 16,
                elevationPx = 2,
                alignment = "center",
                paddingPx = 0,
                imageUrl = "assets/banner.png"
            )
            VisualBlockType.INPUT -> VisualBlock(
                type = type,
                text = "Enter your email...",
                subText = "Email Address",
                bgColorHex = "#F8FAFC",
                textColorHex = "#0F172A",
                fontSizeSp = 15,
                borderColorHex = safeSecondary,
                borderWidthPx = 1,
                radiusPx = 12,
                elevationPx = 0,
                alignment = "left",
                paddingPx = 12
            )
            VisualBlockType.CARD -> VisualBlock(
                type = type,
                text = "Featured Module",
                subText = "Tap sync to compile this styled card into clean responsive HTML & CSS.",
                bgColorHex = "#FFFFFF",
                textColorHex = "#0F172A",
                fontSizeSp = 18,
                borderColorHex = "#E2E8F0",
                borderWidthPx = 1,
                radiusPx = 18,
                elevationPx = 8,
                alignment = "left",
                paddingPx = 18
            )
            VisualBlockType.CONTAINER -> VisualBlock(
                type = type,
                text = "Section Container",
                subText = "Responsive layout block with custom spacing and border radius.",
                bgColorHex = "#DBEAFE",
                textColorHex = "#0F287A",
                fontSizeSp = 15,
                borderColorHex = safePrimary,
                borderWidthPx = 1,
                radiusPx = 16,
                elevationPx = 0,
                alignment = "center",
                paddingPx = 20
            )
        }
    }

    fun toJson(blocks: List<VisualBlock>): String {
        val arr = JSONArray()
        blocks.forEach { b ->
            arr.put(JSONObject().apply {
                put("id", b.id)
                put("type", b.type.name)
                put("text", b.text)
                put("subText", b.subText)
                put("bgColorHex", safeHex(b.bgColorHex, "#FFFFFF"))
                put("textColorHex", safeHex(b.textColorHex, "#0F172A"))
                put("fontSizeSp", b.fontSizeSp.coerceIn(10, 48))
                put("borderColorHex", safeHex(b.borderColorHex, "#CBD5E1"))
                put("borderWidthPx", b.borderWidthPx.coerceIn(0, 8))
                put("radiusPx", b.radiusPx.coerceIn(0, 48))
                put("elevationPx", b.elevationPx.coerceIn(0, 24))
                put("alignment", safeAlign(b.alignment))
                put("paddingPx", b.paddingPx.coerceIn(0, 48))
                put("imageUrl", b.imageUrl.take(300))
            })
        }
        return arr.toString()
    }

    fun fromJson(raw: String): List<VisualBlock> {
        if (raw.isBlank() || raw.trim() == "[]") return emptyList()
        return try {
            val arr = JSONArray(raw)
            buildList {
                for (i in 0 until arr.length()) {
                    val obj = arr.optJSONObject(i) ?: continue
                    add(
                        VisualBlock(
                            id = obj.optString("id", UUID.randomUUID().toString().take(8)),
                            type = VisualBlockType.fromRaw(obj.optString("type", "TEXT")),
                            text = obj.optString("text", "Block"),
                            subText = obj.optString("subText", ""),
                            bgColorHex = safeHex(obj.optString("bgColorHex", "#FFFFFF"), "#FFFFFF"),
                            textColorHex = safeHex(obj.optString("textColorHex", "#0F172A"), "#0F172A"),
                            fontSizeSp = obj.optInt("fontSizeSp", 16).coerceIn(10, 48),
                            borderColorHex = safeHex(obj.optString("borderColorHex", "#CBD5E1"), "#CBD5E1"),
                            borderWidthPx = obj.optInt("borderWidthPx", 1).coerceIn(0, 8),
                            radiusPx = obj.optInt("radiusPx", 14).coerceIn(0, 48),
                            elevationPx = obj.optInt("elevationPx", 4).coerceIn(0, 24),
                            alignment = safeAlign(obj.optString("alignment", "left")),
                            paddingPx = obj.optInt("paddingPx", 16).coerceIn(0, 48),
                            imageUrl = obj.optString("imageUrl", "").take(300)
                        )
                    )
                }
            }
        } catch (_: Exception) {
            emptyList()
        }
    }

    fun moveBlock(blocks: List<VisualBlock>, fromIndex: Int, toIndex: Int): List<VisualBlock> {
        if (fromIndex !in blocks.indices || toIndex !in blocks.indices || fromIndex == toIndex) {
            return blocks
        }
        val mutable = blocks.toMutableList()
        val item = mutable.removeAt(fromIndex)
        mutable.add(toIndex, item)
        return mutable
    }

    fun generateHtmlAndCss(
        blocks: List<VisualBlock>,
        appName: String,
        primaryHex: String = "#1D4ED8",
        secondaryHex: String = "#0891B2"
    ): GeneratedVisualCode {
        val safeTitle = htmlEscape(appName.ifBlank { "NG Visual App" })
        val safePrimary = safeHex(primaryHex, "#1D4ED8")
        val safeSecondary = safeHex(secondaryHex, "#0891B2")

        val bodyBuilder = StringBuilder()
        val cssBuilder = StringBuilder()

        cssBuilder.appendLine(
            """
:root {
  --ng-primary: $safePrimary;
  --ng-secondary: $safeSecondary;
  --ng-bg: #F4F7FC;
}
* { box-sizing: border-box; margin: 0; padding: 0; }
body {
  font-family: -apple-system, BlinkMacSystemFont, "Segoe UI", sans-serif;
  background: var(--ng-bg);
  color: #0F172A;
  padding: 16px;
}
.ng-canvas {
  max-width: 720px;
  margin: 0 auto;
  display: flex;
  flex-direction: column;
  gap: 12px;
}
.ng-nav-links {
  font-size: 12px;
  opacity: 0.9;
  margin-top: 4px;
}
.ng-btn {
  width: 100%;
  border: none;
  cursor: pointer;
  font-weight: 700;
}
.ng-input {
  width: 100%;
  outline: none;
  background: transparent;
  color: inherit;
  border: none;
  font-size: inherit;
}
.ng-img {
  width: 100%;
  display: block;
  object-fit: cover;
  max-height: 220px;
}
            """.trimIndent()
        )

        blocks.forEachIndexed { idx, block ->
            val cls = "ng-b-${idx + 1}"
            val bg = safeHex(block.bgColorHex, "#FFFFFF")
            val fg = safeHex(block.textColorHex, "#0F172A")
            val bc = safeHex(block.borderColorHex, "#CBD5E1")
            val align = safeAlign(block.alignment)
            val shadow = if (block.elevationPx > 0) {
                "0 ${block.elevationPx}px ${block.elevationPx * 2}px rgba(15, 23, 42, 0.12)"
            } else "none"
            val border = if (block.borderWidthPx > 0) "${block.borderWidthPx}px solid $bc" else "none"

            cssBuilder.appendLine(
                """
.$cls {
  background: $bg;
  color: $fg;
  font-size: ${block.fontSizeSp.coerceIn(10, 48)}px;
  border: $border;
  border-radius: ${block.radiusPx.coerceIn(0, 48)}px;
  box-shadow: $shadow;
  text-align: $align;
  padding: ${block.paddingPx.coerceIn(0, 48)}px;
  overflow: hidden;
}
                """.trimIndent()
            )

            val safeText = htmlEscape(block.text)
            val safeSub = htmlEscape(block.subText)
            when (block.type) {
                VisualBlockType.NAVBAR -> {
                    bodyBuilder.appendLine("    <nav class=\"$cls\">")
                    bodyBuilder.appendLine("      <strong>$safeText</strong>")
                    if (safeSub.isNotBlank()) {
                        bodyBuilder.appendLine("      <div class=\"ng-nav-links\">$safeSub</div>")
                    }
                    bodyBuilder.appendLine("    </nav>")
                }
                VisualBlockType.TEXT -> {
                    bodyBuilder.appendLine("    <div class=\"$cls\">")
                    bodyBuilder.appendLine("      <h2>$safeText</h2>")
                    if (safeSub.isNotBlank()) {
                        bodyBuilder.appendLine("      <p style=\"font-size:14px;opacity:0.8;margin-top:4px;\">$safeSub</p>")
                    }
                    bodyBuilder.appendLine("    </div>")
                }
                VisualBlockType.BUTTON -> {
                    bodyBuilder.appendLine("    <button class=\"ng-btn $cls\" type=\"button\">$safeText</button>")
                }
                VisualBlockType.IMAGE -> {
                    val safeSrc = sanitizeUrl(block.imageUrl)
                    bodyBuilder.appendLine("    <figure class=\"$cls\">")
                    bodyBuilder.appendLine("      <img class=\"ng-img\" src=\"$safeSrc\" alt=\"$safeText\" />")
                    if (safeText.isNotBlank()) {
                        bodyBuilder.appendLine("      <figcaption style=\"padding:8px;font-size:12px;opacity:0.8;\">$safeText</figcaption>")
                    }
                    bodyBuilder.appendLine("    </figure>")
                }
                VisualBlockType.INPUT -> {
                    bodyBuilder.appendLine("    <label class=\"$cls\" style=\"display:block;\">")
                    if (safeSub.isNotBlank()) {
                        bodyBuilder.appendLine("      <span style=\"display:block;font-size:12px;margin-bottom:4px;opacity:0.8;\">$safeSub</span>")
                    }
                    bodyBuilder.appendLine("      <input class=\"ng-input\" type=\"text\" placeholder=\"$safeText\" />")
                    bodyBuilder.appendLine("    </label>")
                }
                VisualBlockType.CARD -> {
                    bodyBuilder.appendLine("    <article class=\"$cls\">")
                    bodyBuilder.appendLine("      <h3>$safeText</h3>")
                    if (safeSub.isNotBlank()) {
                        bodyBuilder.appendLine("      <p style=\"font-size:14px;opacity:0.82;margin-top:6px;\">$safeSub</p>")
                    }
                    bodyBuilder.appendLine("    </article>")
                }
                VisualBlockType.CONTAINER -> {
                    bodyBuilder.appendLine("    <section class=\"$cls\">")
                    bodyBuilder.appendLine("      <h4>$safeText</h4>")
                    if (safeSub.isNotBlank()) {
                        bodyBuilder.appendLine("      <p style=\"font-size:13px;opacity:0.85;margin-top:4px;\">$safeSub</p>")
                    }
                    bodyBuilder.appendLine("    </section>")
                }
            }
        }

        val html = """
<!DOCTYPE html>
<html lang="en">
<head>
  <meta charset="UTF-8" />
  <meta name="viewport" content="width=device-width, initial-scale=1.0" />
  <title>$safeTitle</title>
</head>
<body>
  <main class="ng-canvas">
${bodyBuilder.toString().trimEnd()}
  </main>
</body>
</html>
        """.trimIndent()

        return GeneratedVisualCode(htmlCode = html, cssCode = cssBuilder.toString().trim())
    }

    private fun safeHex(value: String, fallback: String): String =
        value.trim().takeIf { HEX_REGEX.matches(it) }?.uppercase() ?: fallback

    private fun safeAlign(value: String): String =
        value.trim().lowercase().takeIf { it in ALLOWED_ALIGN } ?: "left"

    private fun sanitizeUrl(url: String): String {
        val clean = url.trim()
        return if (
            clean.startsWith("https://") ||
            clean.startsWith("assets/") ||
            clean.startsWith("./assets/") ||
            clean.startsWith("data:image/")
        ) {
            htmlEscape(clean)
        } else {
            "assets/banner.png"
        }
    }

    fun htmlEscape(raw: String): String =
        raw.replace("&", "&amp;")
            .replace("<", "&lt;")
            .replace(">", "&gt;")
            .replace("\"", "&quot;")
            .replace("'", "&#39;")
}
