package com.mindpalace.app.presentation.components

import android.text.format.DateFormat
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.mindpalace.app.R
import com.mindpalace.app.core.highlightQueryInTitle
import com.mindpalace.app.domain.home.Entry
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.YearMonth
import java.time.format.DateTimeFormatter

/**
 * A fragment in a list. [showDay] is true for the first entry of each day, so that entries of
 * one day share its date. [monthShown] is true where a heading already names the month;
 * otherwise a day of another month shows its month in place of the weekday.
 */
@Composable
fun EntryRow(
    entry: Entry,
    showDay: Boolean,
    today: LocalDate,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    query: String = "",
    monthShown: Boolean = false
) {
    Row(
        modifier = modifier
            .fillMaxWidth()
            .clickable(onClickLabel = "Open", onClick = onClick)
            .padding(horizontal = 20.dp, vertical = 12.dp),
        horizontalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        Box(Modifier.width(44.dp)) {
            entry.day?.takeIf { showDay }?.let { DayMark(it, today, monthShown) }
        }
        Column(Modifier.weight(1f)) {
            Text(
                highlightQueryInTitle(entry.title, query),
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.onBackground,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis
            )
            if (entry.words.isNotBlank()) {
                Text(
                    entry.words,
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.padding(top = 2.dp)
                )
            }
            entry.writtenAt?.let { WrittenTime(it, Modifier.padding(top = 6.dp)) }
        }
    }
}

/** The shape of a few rows, while the entries are on their way. */
@Composable
fun EntryPlaceholders(animated: Boolean, modifier: Modifier = Modifier) {
    val color = MaterialTheme.colorScheme.surfaceVariant
    val pulse = if (animated) {
        rememberInfiniteTransition(label = "placeholders").animateFloat(
            initialValue = 1f,
            targetValue = 0.45f,
            animationSpec = infiniteRepeatable(tween(900), RepeatMode.Reverse),
            label = "pulse"
        )
    } else null
    Column(
        modifier
            .graphicsLayer { alpha = pulse?.value ?: 1f }
            .clearAndSetSemantics { contentDescription = "Loading your fragments" }
    ) {
        @Composable
        fun Bar(width: Float, height: Dp) = Box(
            Modifier
                .fillMaxWidth(width)
                .height(height)
                .background(color, RoundedCornerShape(6.dp))
        )
        repeat(PLACEHOLDERS) { index ->
            if (index > 0) DayDivider()
            Row(
                Modifier.padding(horizontal = 20.dp, vertical = 14.dp),
                horizontalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                Column(
                    Modifier.width(44.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Bar(0.7f, 26.dp)
                    Bar(0.55f, 10.dp)
                }
                Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Bar(if (index % 2 == 0) 0.5f else 0.38f, 16.dp)
                    Bar(1f, 11.dp)
                    Bar(if (index % 2 == 0) 0.82f else 0.92f, 11.dp)
                    Bar(0.2f, 10.dp)
                }
            }
        }
    }
}

private const val PLACEHOLDERS = 3

/** The line between two days. */
@Composable
fun DayDivider(modifier: Modifier = Modifier) {
    HorizontalDivider(
        modifier.padding(horizontal = 20.dp),
        color = MaterialTheme.colorScheme.outline.copy(alpha = 0.6f)
    )
}

@Composable
private fun DayMark(day: LocalDate, today: LocalDate, monthShown: Boolean) {
    val isToday = day == today
    val label = when {
        isToday -> "Today"
        monthShown || YearMonth.from(day) == YearMonth.from(today) -> day.format(weekday)
        day.year == today.year -> day.format(month)
        else -> day.format(monthAndYear)
    }
    Column(Modifier.fillMaxWidth(), horizontalAlignment = Alignment.CenterHorizontally) {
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

@Composable
private fun WrittenTime(time: LocalDateTime, modifier: Modifier = Modifier) {
    val context = LocalContext.current
    val clock = remember(context) { if (DateFormat.is24HourFormat(context)) hours24 else hours12 }
    val icon = when (time.hour) {
        in 5..16 -> R.drawable.time_day
        in 17..19 -> R.drawable.time_evening
        else -> R.drawable.time_night
    }
    Row(
        modifier,
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(5.dp)
    ) {
        Icon(
            painterResource(icon),
            contentDescription = null,
            tint = MaterialTheme.colorScheme.secondary,
            modifier = Modifier.size(15.dp)
        )
        Text(
            time.format(clock).lowercase(),
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
    }
}

private val weekday = DateTimeFormatter.ofPattern("EEE")
private val month = DateTimeFormatter.ofPattern("MMM")
private val monthAndYear = DateTimeFormatter.ofPattern("MMM ''yy")
private val hours12 = DateTimeFormatter.ofPattern("h:mm a")
private val hours24 = DateTimeFormatter.ofPattern("HH:mm")
