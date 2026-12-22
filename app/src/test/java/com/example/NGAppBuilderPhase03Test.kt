package com.example

import com.example.data.assets.LocalAssetManager
import com.example.data.builder.AndroidProjectExporter
import com.example.data.builder.ProjectValidator
import com.example.data.builder.VisualBlockType
import com.example.data.builder.VisualBuilderEngine
import com.example.data.editor.CodeEditorEngine
import com.example.data.editor.CodeLanguage
import com.example.data.editor.UndoRedoStack
import com.example.data.model.AppProject
import com.example.data.model.LocalAsset
import com.example.data.templates.TemplateCatalog
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class NGAppBuilderPhase03Test {

    @Test
    fun codeEditor_syntaxHighlighting_appliesSpansForHtmlCssJs() {
        val html = CodeEditorEngine.highlightCode("<div class=\"card\">Hello</div>", CodeLanguage.HTML)
        assertTrue("HTML should have syntax spans", html.spanStyles.isNotEmpty())

        val css = CodeEditorEngine.highlightCode(".card { color: #1D4ED8; padding: 16px; }", CodeLanguage.CSS)
        assertTrue("CSS should have syntax spans", css.spanStyles.isNotEmpty())

        val js = CodeEditorEngine.highlightCode("const count = 42; console.log('hi');", CodeLanguage.JS)
        assertTrue("JS should have syntax spans", js.spanStyles.isNotEmpty())
    }

    @Test
    fun codeEditor_autoFormat_indentsHtmlAndBracedCode() {
        val uglyCss = ".box {\ncolor: red;\npadding: 8px;\n}"
        val formattedCss = CodeEditorEngine.formatCode(uglyCss, CodeLanguage.CSS)
        assertEquals(".box {\n  color: red;\n  padding: 8px;\n}", formattedCss)

        val uglyHtml = "<div>\n<section>\n<h1>Hi</h1>\n</section>\n</div>"
        val formattedHtml = CodeEditorEngine.formatCode(uglyHtml, CodeLanguage.HTML)
        assertTrue(formattedHtml.contains("  <section>\n    <h1>Hi</h1>\n  </section>"))
    }

    @Test
    fun codeEditor_autoClose_closesBracketsQuotesAndHtmlTags() {
        val brace = CodeEditorEngine.applyAutoClose("const a = ", "const a = {", 11, CodeLanguage.JS)
        assertEquals("const a = {}", brace.text)
        assertEquals(11, brace.cursor)

        val tag = CodeEditorEngine.applyAutoClose("<div", "<div>", 5, CodeLanguage.HTML)
        assertEquals("<div></div>", tag.text)
        assertEquals(5, tag.cursor)

        val voidTag = CodeEditorEngine.applyAutoClose("<br", "<br>", 4, CodeLanguage.HTML)
        assertEquals("<br>", voidTag.text)
    }

    @Test
    fun codeEditor_findReplaceAndSuggestions_workSafely() {
        val sample = "Hello world, hello Android!"
        val res = CodeEditorEngine.findAndReplace(sample, "hello", "$1_hi", replaceAll = true, matchCase = false)
        assertEquals(2, res.matchCount)
        assertEquals(2, res.replacedCount)
        assertEquals("$1_hi world, $1_hi Android!", res.updatedText)

        assertTrue(CodeEditorEngine.suggestionsFor("div", CodeLanguage.HTML).any { it.label == "div" })
        assertTrue(CodeEditorEngine.suggestionsFor("flex", CodeLanguage.CSS).any { it.label.contains("flex") })
        assertTrue(CodeEditorEngine.suggestionsFor("log", CodeLanguage.JS).any { it.label.contains("console") })
    }

    @Test
    fun codeEditor_undoRedoStack_tracksHistory() {
        val stack = UndoRedoStack(maxDepth = 10)
        stack.pushSnapshot("v1")
        stack.pushSnapshot("v2")
        assertTrue(stack.canUndo)
        assertEquals("v2", stack.undo("v3"))
        assertTrue(stack.canRedo)
        assertEquals("v3", stack.redo("v2"))
        assertEquals("v2", stack.undo("v3"))
        assertEquals("v1", stack.undo("v2"))
        assertFalse(stack.canUndo)
    }

    @Test
    fun visualBuilder_roundTripReorderAndGenerateSafeHtmlCss() {
        val b1 = VisualBuilderEngine.createDefaultBlock(VisualBlockType.NAVBAR, "#1D4ED8", "#0891B2")
        val b2 = VisualBuilderEngine.createDefaultBlock(VisualBlockType.CARD).copy(text = "Card <XSS>")
        val b3 = VisualBuilderEngine.createDefaultBlock(VisualBlockType.IMAGE).copy(imageUrl = "javascript:alert(1)")

        val json = VisualBuilderEngine.toJson(listOf(b1, b2, b3))
        val parsed = VisualBuilderEngine.fromJson(json)
        assertEquals(3, parsed.size)
        assertEquals(VisualBlockType.NAVBAR, parsed[0].type)

        val moved = VisualBuilderEngine.moveBlock(parsed, 0, 1)
        assertEquals(VisualBlockType.CARD, moved[0].type)

        val generated = VisualBuilderEngine.generateHtmlAndCss(moved, "My Visual App", "#1D4ED8", "#0891B2")
        assertTrue("Should escape raw HTML in block text", generated.htmlCode.contains("&lt;XSS&gt;"))
        assertFalse("Should block javascript: image URLs", generated.htmlCode.contains("javascript:"))
        assertTrue("Should include generated CSS classes", generated.cssCode.contains(".ng-b-1"))
    }

    @Test
    fun brokenReferenceDetector_findsMissingLocalFilesOnly() {
        val html = """
            <img src="assets/logo.png" />
            <img src="assets/missing.png" />
            <img src="https://example.com/ok.png" />
            <a href="#section">Jump</a>
        """.trimIndent()
        val css = "body { background: url('assets/bg_missing.webp'); }"
        val assets = listOf(
            LocalAsset("logo.png", "assets/logo.png", "image/png", 1024L, "/tmp/logo.png")
        )
        val missing = LocalAssetManager.detectBrokenReferences(html, css, assets)
        assertEquals(listOf("assets/bg_missing.webp", "assets/missing.png"), missing)
    }

    @Test
    fun templateCatalog_includesAllElevenRequiredTemplatesAndPassesValidation() {
        val requiredTitles = listOf(
            "Blank HTML Project",
            "Business Website",
            "Portfolio Website",
            "Educational App",
            "Islamic Learning App",
            "News & Blog App",
            "E-commerce UI Template",
            "Calculator App",
            "Notes App",
            "Quiz App",
            "Dashboard Template"
        )
        val actualTitles = TemplateCatalog.templates.map { it.title }.toSet()
        requiredTitles.forEach { title ->
            assertTrue("Missing required template: $title", title in actualTitles)
        }
        TemplateCatalog.templates.forEach { tpl ->
            val report = ProjectValidator.validate(TemplateCatalog.toProject(tpl))
            assertEquals("Template '${tpl.title}' failed validation: ${report.summary}", 0, report.errorCount)
        }
    }

    @Test
    fun exporter_includesPhase03CustomizationColorsAndJsonRoundTrip() {
        val project = AppProject(
            name = "Phase03 App",
            packageName = "com.ngappbuilder.phase03",
            versionName = "1.2.0",
            versionCode = 3L,
            themeColorHex = "#1D4ED8",
            secondaryColorHex = "#7C3AED",
            splashColorHex = "#0F287A",
            statusBarColorHex = "#091A52",
            navBarColorHex = "#F4F7FC",
            visualBlocksJson = VisualBuilderEngine.toJson(listOf(VisualBuilderEngine.createDefaultBlock(VisualBlockType.BUTTON))),
            htmlCode = "<!DOCTYPE html><html><head><meta name=\"viewport\" content=\"width=device-width\"></head><body><h1>Hi</h1></body></html>",
            cssCode = "body { margin: 0; }",
            jsCode = "console.log('ok');"
        )
        val files = AndroidProjectExporter.buildExportFiles(project)
        val colorsXml = files["app/src/main/res/values/colors.xml"]
        val themesXml = files["app/src/main/res/values/themes.xml"]
        assertNotNull(colorsXml)
        assertTrue(colorsXml!!.contains("#7C3AED"))
        assertTrue(colorsXml.contains("#091A52"))
        assertTrue(colorsXml.contains("#F4F7FC"))
        assertTrue(themesXml!!.contains("android:navigationBarColor"))

        val json = AndroidProjectExporter.serializeProjectJson(project)
        val restored = AndroidProjectExporter.parseProjectJson(json).getOrThrow()
        assertEquals("#7C3AED", restored.secondaryColorHex)
        assertEquals("#091A52", restored.statusBarColorHex)
        assertEquals("#F4F7FC", restored.navBarColorHex)
        assertTrue(restored.visualBlocksJson.contains("BUTTON"))
    }
}
