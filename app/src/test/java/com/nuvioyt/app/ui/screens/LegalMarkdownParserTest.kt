package com.nuvioyt.app.ui.screens

import org.junit.Assert.assertEquals
import org.junit.Test

class LegalMarkdownParserTest {
    @Test
    fun parsesDocumentHeadingsListsAndParagraphs() {
        val blocks = LegalMarkdownParser.parseDocument(
            """
            # Terms

            **Version:** Draft

            ## Use
            - Follow applicable rules.
            """.trimIndent(),
        )

        assertEquals(
            listOf(
                MarkdownBlock.Heading(1, "Terms"),
                MarkdownBlock.Paragraph("**Version:** Draft"),
                MarkdownBlock.Heading(2, "Use"),
                MarkdownBlock.ListItem("Follow applicable rules.", ordered = false),
            ),
            blocks,
        )
    }

    @Test
    fun parsesFaqCategoriesAndKeepsAnswersWithinQuestions() {
        val categories = LegalMarkdownParser.parseFaq(
            """
            # FAQ
            ## General
            ### What is VISION?
            An open-source Android app.
            ## Downloads
            ### Where are downloads stored?
            Inside the app's private storage.
            """.trimIndent(),
        )

        assertEquals(
            listOf(
                FaqCategory("General", listOf(FaqQuestion("What is VISION?", "An open-source Android app."))),
                FaqCategory(
                    "Downloads",
                    listOf(FaqQuestion("Where are downloads stored?", "Inside the app's private storage.")),
                ),
            ),
            categories,
        )
    }
}
