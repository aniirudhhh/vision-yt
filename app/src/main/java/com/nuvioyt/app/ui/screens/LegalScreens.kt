package com.nuvioyt.app.ui.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateContentSize
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.platform.LocalContext
import androidx.compose.foundation.BorderStroke
import com.mikepenz.aboutlibraries.ui.compose.m3.LibrariesContainer
import com.mikepenz.aboutlibraries.ui.compose.produceLibraries
import com.nuvioyt.app.R
import com.nuvioyt.app.ui.nuvio.theme.NuvioRadius
import com.nuvioyt.app.ui.nuvio.theme.nuvioPalette
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.IOException

private sealed interface LegalContentState {
    data object Loading : LegalContentState
    data class Loaded(val content: String) : LegalContentState
    data class Failed(val message: String) : LegalContentState
}

@Composable
fun MarkdownDocumentScreen(assetPath: String) {
    val context = LocalContext.current
    var retryToken by remember(assetPath) { mutableIntStateOf(0) }
    var state by remember(assetPath) { mutableStateOf<LegalContentState>(LegalContentState.Loading) }

    LaunchedEffect(assetPath, retryToken) {
        state = try {
            LegalContentState.Loaded(
                withContext(Dispatchers.IO) {
                    context.assets.open(assetPath).bufferedReader(Charsets.UTF_8).use { it.readText() }
                },
            )
        } catch (error: IOException) {
            LegalContentState.Failed(error.message ?: "The document could not be read.")
        }
    }

    when (val current = state) {
        LegalContentState.Loading -> LoadingContent()
        is LegalContentState.Failed -> LoadErrorContent(current.message) { retryToken++ }
        is LegalContentState.Loaded -> MarkdownDocumentContent(current.content)
    }
}

@Composable
fun FrequentlyAskedQuestionsScreen() {
    val context = LocalContext.current
    var retryToken by remember { mutableIntStateOf(0) }
    var state by remember { mutableStateOf<LegalContentState>(LegalContentState.Loading) }

    LaunchedEffect(retryToken) {
        state = try {
            LegalContentState.Loaded(
                withContext(Dispatchers.IO) {
                    context.assets.open("legal/FAQ.md").bufferedReader(Charsets.UTF_8).use { it.readText() }
                },
            )
        } catch (error: IOException) {
            LegalContentState.Failed(error.message ?: "The FAQ could not be read.")
        }
    }

    when (val current = state) {
        LegalContentState.Loading -> LoadingContent()
        is LegalContentState.Failed -> LoadErrorContent(current.message) { retryToken++ }
        is LegalContentState.Loaded -> FaqContent(current.content)
    }
}

@Composable
private fun LoadingContent() {
    val palette = MaterialTheme.nuvioPalette
    Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
        CircularProgressIndicator(color = palette.accent)
    }
}

@Composable
private fun LoadErrorContent(message: String, onRetry: () -> Unit) {
    val palette = MaterialTheme.nuvioPalette
    Column(
        modifier = Modifier.fillMaxSize().padding(24.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center,
    ) {
        Text("Unable to load this document.", color = palette.textPrimary, style = MaterialTheme.typography.titleMedium)
        Spacer(Modifier.height(8.dp))
        Text(message, color = palette.textMuted, style = MaterialTheme.typography.bodyMedium)
        TextButton(onClick = onRetry) {
            Text("Retry", color = palette.accent)
        }
    }
}

@Composable
private fun MarkdownDocumentContent(markdown: String) {
    val blocks = remember(markdown) {
        val parsedBlocks = LegalMarkdownParser.parseDocument(markdown)
        val titleIndex = parsedBlocks.indexOfFirst { it is MarkdownBlock.Heading && it.level == 1 }
        parsedBlocks.filterIndexed { index, _ -> index != titleIndex }
    }
    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 4.dp, bottom = 36.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        itemsIndexed(blocks, key = { index, _ -> "document-$index" }) { _, block ->
            when (block) {
                is MarkdownBlock.Heading -> {
                    Text(
                        text = block.text,
                        modifier = Modifier.padding(top = if (block.level == 1) 4.dp else 12.dp),
                        style = when (block.level) {
                            1 -> MaterialTheme.typography.headlineLarge
                            2 -> MaterialTheme.typography.titleLarge
                            else -> MaterialTheme.typography.titleMedium
                        },
                        color = MaterialTheme.nuvioPalette.textPrimary,
                    )
                }
                is MarkdownBlock.Paragraph -> Text(
                    text = inlineMarkdown(block.text),
                    style = MaterialTheme.typography.bodyLarge,
                    color = MaterialTheme.nuvioPalette.textSecondary,
                )
                is MarkdownBlock.ListItem -> Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    Text(
                        text = if (block.ordered) "${block.number}." else "•",
                        style = MaterialTheme.typography.bodyLarge,
                        color = MaterialTheme.nuvioPalette.textMuted,
                    )
                    Text(
                        text = inlineMarkdown(block.text),
                        modifier = Modifier.weight(1f),
                        style = MaterialTheme.typography.bodyLarge,
                        color = MaterialTheme.nuvioPalette.textSecondary,
                    )
                }
                MarkdownBlock.Rule -> HorizontalRule()
            }
        }
    }
}

@Composable
private fun HorizontalRule() {
    Surface(
        modifier = Modifier.fillMaxWidth().height(1.dp),
        color = MaterialTheme.nuvioPalette.borderDefault,
    ) {}
}

@Composable
private fun FaqContent(markdown: String) {
    val categories = remember(markdown) { LegalMarkdownParser.parseFaq(markdown) }
    var expandedQuestion by remember { mutableStateOf<String?>(null) }
    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 4.dp, bottom = 36.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        categories.forEachIndexed { categoryIndex, category ->
            item(key = "faq-category-$categoryIndex") {
                Text(
                    text = category.title,
                    modifier = Modifier.padding(top = if (categoryIndex == 0) 4.dp else 16.dp, bottom = 2.dp),
                    style = MaterialTheme.typography.titleLarge,
                    color = MaterialTheme.nuvioPalette.textPrimary,
                )
            }
            itemsIndexed(
                items = category.questions,
                key = { questionIndex, _ -> "faq-$categoryIndex-$questionIndex" },
            ) { _, question ->
                val isExpanded = expandedQuestion == question.question
                Surface(
                    modifier = Modifier.fillMaxWidth().animateContentSize(),
                    shape = RoundedCornerShape(NuvioRadius.xl),
                    color = MaterialTheme.nuvioPalette.surface,
                    border = BorderStroke(0.5.dp, MaterialTheme.nuvioPalette.borderSubtle),
                ) {
                    Column {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable {
                                    expandedQuestion = if (isExpanded) null else question.question
                                }
                                .padding(horizontal = 16.dp, vertical = 16.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Text(
                                text = question.question,
                                modifier = Modifier.weight(1f),
                                style = MaterialTheme.typography.titleMedium,
                                color = MaterialTheme.nuvioPalette.textPrimary,
                            )
                            Text(
                                text = if (isExpanded) "−" else "+",
                                modifier = Modifier.padding(start = 12.dp),
                                style = MaterialTheme.typography.titleLarge,
                                color = MaterialTheme.nuvioPalette.textMuted,
                            )
                        }
                        AnimatedVisibility(isExpanded) {
                            Text(
                                text = question.answer,
                                modifier = Modifier.padding(start = 16.dp, end = 16.dp, bottom = 16.dp),
                                style = MaterialTheme.typography.bodyLarge,
                                color = MaterialTheme.nuvioPalette.textSecondary,
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun OpenSourceLicensesScreen() {
    val context = LocalContext.current
    val libraries by produceLibraries {
        withContext(Dispatchers.IO) {
            context.resources.openRawResource(R.raw.aboutlibraries)
                .bufferedReader(Charsets.UTF_8)
                .use { it.readText() }
        }
    }
    Column(modifier = Modifier.fillMaxSize()) {
        Text(
            text = "VISION source code is licensed under GNU GPL-3.0. The dependency list below is separate from the app's Terms & Conditions and third-party content rights.",
            modifier = Modifier.padding(horizontal = 16.dp, vertical = 12.dp),
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.nuvioPalette.textMuted,
        )
        Text(
            text = "License metadata is missing for com.github.TeamNewPipe:nanojson (github.com/TeamNewPipe/nanojson) and com.github.rikkahub:hugeicons-compose (github.com/rikkahub/hugeicons-compose). Review their upstream license notices before redistribution.",
            modifier = Modifier.padding(start = 16.dp, end = 16.dp, bottom = 12.dp),
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.nuvioPalette.textMuted,
        )
        LibrariesContainer(libraries, Modifier.weight(1f).fillMaxWidth())
    }
}

@Composable
private fun inlineMarkdown(text: String) = buildAnnotatedString {
    val readableText = Regex("""\[([^\]]+)]\((https?://[^)]+)\)""")
        .replace(text) { match -> "${match.groupValues[1]} (${match.groupValues[2]})" }
        .replace("`", "")
    val boldPattern = Regex("""\*\*(.+?)\*\*""")
    var cursor = 0
    boldPattern.findAll(readableText).forEach { match ->
        append(readableText.substring(cursor, match.range.first))
        pushStyle(SpanStyle(fontWeight = FontWeight.SemiBold))
        append(match.groupValues[1])
        pop()
        cursor = match.range.last + 1
    }
    append(readableText.substring(cursor))
}

internal sealed interface MarkdownBlock {
    data class Heading(val level: Int, val text: String) : MarkdownBlock
    data class Paragraph(val text: String) : MarkdownBlock
    data class ListItem(val text: String, val ordered: Boolean, val number: Int = 0) : MarkdownBlock
    data object Rule : MarkdownBlock
}

internal data class FaqQuestion(val question: String, val answer: String)
internal data class FaqCategory(val title: String, val questions: List<FaqQuestion>)

internal object LegalMarkdownParser {
    fun parseDocument(markdown: String): List<MarkdownBlock> {
        val blocks = mutableListOf<MarkdownBlock>()
        val paragraph = mutableListOf<String>()

        fun flushParagraph() {
            if (paragraph.isNotEmpty()) {
                blocks += MarkdownBlock.Paragraph(paragraph.joinToString(" ").trim())
                paragraph.clear()
            }
        }

        markdown.lineSequence().forEach { rawLine ->
            val line = rawLine.trim()
            when {
                line.isEmpty() -> flushParagraph()
                line == "---" || line == "***" -> {
                    flushParagraph()
                    blocks += MarkdownBlock.Rule
                }
                line.startsWith("#") -> {
                    flushParagraph()
                    val level = line.takeWhile { it == '#' }.length.coerceAtMost(3)
                    blocks += MarkdownBlock.Heading(level, line.drop(level).trim())
                }
                line.startsWith("- ") || line.startsWith("* ") -> {
                    flushParagraph()
                    blocks += MarkdownBlock.ListItem(line.drop(2).trim(), ordered = false)
                }
                Regex("""^\d+\.\s+""").containsMatchIn(line) -> {
                    flushParagraph()
                    val number = line.substringBefore('.').toIntOrNull() ?: 0
                    blocks += MarkdownBlock.ListItem(
                        text = line.replaceFirst(Regex("""^\d+\.\s+"""), "").trim(),
                        ordered = true,
                        number = number,
                    )
                }
                else -> paragraph += line
            }
        }
        flushParagraph()
        return blocks
    }

    fun parseFaq(markdown: String): List<FaqCategory> {
        val categories = mutableListOf<FaqCategory>()
        var categoryTitle: String? = null
        var question: String? = null
        var answerLines = mutableListOf<String>()

        fun flushQuestion() {
            val currentQuestion = question ?: return
            val answer = answerLines.joinToString(" ").trim()
            val title = categoryTitle
            if (title != null && answer.isNotBlank()) {
                val existing = categories.lastOrNull()?.takeIf { it.title == title }
                val newQuestion = FaqQuestion(currentQuestion, answer)
                if (existing == null) {
                    categories += FaqCategory(title, listOf(newQuestion))
                } else {
                    categories[categories.lastIndex] = existing.copy(questions = existing.questions + newQuestion)
                }
            }
            question = null
            answerLines = mutableListOf()
        }

        markdown.lineSequence().forEach { rawLine ->
            val line = rawLine.trim()
            when {
                line.startsWith("### ") -> {
                    flushQuestion()
                    question = line.removePrefix("### ").trim()
                }
                line.startsWith("## ") -> {
                    flushQuestion()
                    categoryTitle = line.removePrefix("## ").trim()
                }
                line.startsWith("# ") || line.isBlank() -> Unit
                question != null -> answerLines += line.removePrefix("- ").trim()
            }
        }
        flushQuestion()
        return categories
    }
}
