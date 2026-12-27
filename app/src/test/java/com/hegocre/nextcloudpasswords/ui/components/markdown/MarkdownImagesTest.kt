package com.hegocre.nextcloudpasswords.ui.components.markdown

import androidx.compose.material3.lightColorScheme
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.LinkAnnotation
import androidx.compose.ui.text.buildAnnotatedString
import org.commonmark.parser.Parser
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

/** Pictures in notes are shown as links, because loading them would tell the website about it. */
class MarkdownImagesTest {
    private fun render(markdown: String): AnnotatedString = buildAnnotatedString {
        appendMarkdownChildren(Parser.builder().build().parse(markdown), lightColorScheme())
    }

    private fun AnnotatedString.urls() =
        getLinkAnnotations(0, length).map { (it.item as LinkAnnotation.Url).url }

    @Test
    fun `a picture becomes a link with its description`() {
        val text = render("See ![the card](https://tracker.example/a.png) here")
        assertEquals("See the card here", text.text)
        assertEquals(listOf("https://tracker.example/a.png"), text.urls())
        assertTrue(text.getStringAnnotations(0, text.length).isEmpty())
    }

    @Test
    fun `a picture without a description shows its address`() {
        assertEquals("https://tracker.example/a.png", render("![](https://tracker.example/a.png)").text)
    }

    @Test
    fun `links keep working`() {
        val text = render("[site](https://example.com)")
        assertEquals("site", text.text)
        assertEquals(listOf("https://example.com"), text.urls())
    }
}
