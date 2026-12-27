package com.mindpalace.app.presentation.components

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.mindpalace.app.core.markQuery
import com.mindpalace.app.domain.home.Entry
import java.time.LocalDate
import java.time.YearMonth
import java.time.format.DateTimeFormatter

/**
 * A fragment in a list. [showDay] is true for the first entry of each day, so that entries of
 * one day share its date. [monthShown] is true where a heading already names the month;
 * otherwise a day of another month shows its month in place of the weekday. [open] gives the entry
 * a larger title and more of its words, like the page a diary is open at.
 */
@Composable
fun EntryRow(
    entry: Entry,
    showDay: Boolean,
    today: LocalDate,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    query: String = "",
    monthShown: Boolean = false,
    open: Boolean = false
) {
    ListRow(
        entry.title, entry.words, onClick, modifier, query, open,
        beside = { entry.day?.takeIf { showDay }?.let { DayMark(it, today, monthShown) } }
    )
}

/** A card with [title] and [words], and something small [beside] it: a date or a face. */
@Composable
fun ListRow(
    title: String,
    words: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    query: String = "",
    open: Boolean = false,
    beside: @Composable () -> Unit
) {
    Row(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = 20.dp, vertical = 4.dp),
        horizontalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        Box(Modifier.width(44.dp)) { beside() }
        ListCard(title, words, onClick, Modifier.weight(1f), query, open)
    }
}

@Composable
fun ListCard(
    title: String,
    words: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    query: String = "",
    open: Boolean = false,
    titleLines: Int = if (words.isBlank()) 2 else 1
) {
    val mark = MaterialTheme.colorScheme.secondary.copy(alpha = 0.3f)
    Column(
        modifier
            .clip(cardShape)
            .background(MaterialTheme.colorScheme.surfaceContainerHigh)
            .clickable(role = Role.Button, onClickLabel = "Open", onClick = onClick)
            .heightIn(min = CARD_HEIGHT)
            .padding(horizontal = 16.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.Center
    ) {
        Text(
            markQuery(title, query, mark),
            style = if (open) MaterialTheme.typography.titleMedium
            else MaterialTheme.typography.titleSmall,
            fontWeight = FontWeight.Bold,
            color = MaterialTheme.colorScheme.onSurface,
            maxLines = titleLines,
            overflow = TextOverflow.Ellipsis
        )
        if (words.isNotBlank()) {
            Text(
                markQuery(words, query, mark),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = if (open) 2 else 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.padding(top = if (titleLines > 1) 3.dp else 0.dp)
            )
        }
    }
}

/** The name of a list, with a number or a few words about it at the other end. */
@Composable
fun ListHeading(text: String, modifier: Modifier = Modifier, detail: String? = null) {
    Row(
        modifier
            .fillMaxWidth()
            .padding(start = 20.dp, end = 20.dp, top = 2.dp, bottom = 4.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            text,
            style = MaterialTheme.typography.titleSmall,
            fontWeight = FontWeight.Bold,
            color = MaterialTheme.colorScheme.onBackground,
            modifier = Modifier
                .weight(1f)
                .semantics { heading() }
        )
        if (detail != null) {
            Text(
                detail,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}

private val cardShape = RoundedCornerShape(16.dp)
private val CARD_HEIGHT = 68.dp

/** The space between two days, on top of the space between their entries. */
val DaySpace = 12.dp

/** The shape of a few rows, while the entries are on their way. */
@Composable
fun EntryPlaceholders(
    modifier: Modifier = Modifier,
    rowModifier: (Int) -> Modifier = { Modifier }
) {
    Column(modifier.loading("Loading your fragments")) {
        repeat(PLACEHOLDERS) { index ->
            if (index > 0) Spacer(Modifier.height(DaySpace))
            Row(
                rowModifier(index).padding(horizontal = 20.dp, vertical = 4.dp),
                horizontalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                Column(
                    Modifier
                        .width(44.dp)
                        .padding(top = 10.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    PlaceholderBar(0.7f, 26.dp)
                    PlaceholderBar(0.55f, 10.dp)
                }
                Column(
                    Modifier
                        .weight(1f)
                        .height(CARD_HEIGHT)
                        .background(MaterialTheme.colorScheme.surfaceContainerHigh, cardShape)
                        .padding(horizontal = 16.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp, Alignment.CenterVertically)
                ) {
                    PlaceholderBar(if (index % 2 == 0) 0.5f else 0.38f, 14.dp)
                    PlaceholderBar(if (index % 2 == 0) 0.85f else 0.95f, 10.dp)
                }
            }
        }
    }
}

private const val PLACEHOLDERS = 3

/** Stands in for a line of text. [width] is a part of the space there is. */
@Composable
fun PlaceholderBar(
    width: Float,
    height: Dp,
    modifier: Modifier = Modifier,
    color: Color = MaterialTheme.colorScheme.outline.copy(alpha = 0.5f)
) = Box(
    modifier
        .fillMaxWidth(width)
        .height(height)
        .background(color, RoundedCornerShape(6.dp))
)

@Composable
private fun DayMark(day: LocalDate, today: LocalDate, monthShown: Boolean) {
    val isToday = day == today
    val label = when {
        isToday -> "Today"
        monthShown || YearMonth.from(day) == YearMonth.from(today) -> day.format(weekday)
        day.year == today.year -> day.format(month)
        else -> day.format(monthAndYear)
    }
    Column(
        Modifier
            .fillMaxWidth()
            .padding(top = if (isToday) 4.dp else 10.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        val number = day.dayOfMonth.toString()
        if (isToday) {
            Box(
                Modifier
                    .size(40.dp)
                    .clip(CircleShape)
                    .background(MaterialTheme.colorScheme.secondary),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    number,
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onSecondary
                )
            }
        } else {
            Text(
                number,
                style = MaterialTheme.typography.headlineLarge,
                color = MaterialTheme.colorScheme.secondary
            )
        }
        Text(
            label,
            style = MaterialTheme.typography.bodySmall,
            fontWeight = FontWeight.SemiBold,
            color = if (isToday) MaterialTheme.colorScheme.secondary
            else MaterialTheme.colorScheme.onSurfaceVariant,
            textAlign = TextAlign.Center,
            maxLines = 2,
            modifier = Modifier.padding(top = if (isToday) 4.dp else 0.dp)
        )
    }
}

private val weekday = DateTimeFormatter.ofPattern("EEE")
private val month = DateTimeFormatter.ofPattern("MMM")
private val monthAndYear = DateTimeFormatter.ofPattern("MMM ''yy")
