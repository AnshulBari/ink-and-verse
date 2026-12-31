package me.anshulbari.inkandverse.ui.archive

import me.anshulbari.inkandverse.ui.adaptive.adaptiveLayout

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowLeft
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import java.time.LocalDate
import me.anshulbari.inkandverse.data.local.WritingEntity
import me.anshulbari.inkandverse.ui.theme.LiteraryTheme
import me.anshulbari.inkandverse.ui.theme.Spacing

private val WEEKDAYS = listOf("Mon", "Tue", "Wed", "Thu", "Fri", "Sat", "Sun")

/**
 * Calendar browsing: a month grid where days with pieces carry a dot,
 * month stepping plus a jump-to-year picker, and the selected day's
 * pieces listed below the grid.
 */
@Composable
internal fun ArchiveCalendar(
    state: ArchiveUiState,
    appTheme: LiteraryTheme,
    onStepMonth: (Long) -> Unit,
    onJumpToYear: (Int) -> Unit,
    onSelectDay: (LocalDate?) -> Unit,
    onOpen: (WritingEntity) -> Unit,
    onClearFilters: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val month = state.calendarMonth
    val counts = remember(state.calendarPieces, month) {
        ArchiveLogic.countsByDay(state.calendarPieces, month)
    }
    var yearMenuOpen by remember { mutableStateOf(false) }

    LazyColumn(
        modifier = modifier
            .fillMaxSize()
            .padding(horizontal = adaptiveLayout.pageMargin),
    ) {
        item {
          // Cap and centre the month grid: square cells balloon on
          // wide windows, and in landscape the grid should not push
          // the selected day's pieces off the short screen.
          Box(
            modifier = Modifier.fillMaxWidth(),
            contentAlignment = Alignment.TopCenter,
          ) {
          Column(
            modifier = Modifier
                .widthIn(max = adaptiveLayout.calendarMaxWidth)
                .fillMaxWidth(),
          ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = Spacing.md),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                IconButton(
                    onClick = { onStepMonth(-1) },
                    modifier = Modifier.semantics {
                        contentDescription = "Previous month"
                    },
                ) {
                    Icon(
                        Icons.AutoMirrored.Filled.KeyboardArrowLeft,
                        contentDescription = null,
                    )
                }
                Box(modifier = Modifier.weight(1f)) {
                    TextButton(
                        onClick = { yearMenuOpen = true },
                        modifier = Modifier
                            .align(Alignment.Center)
                            .semantics {
                                contentDescription =
                                    "${ArchiveLogic.monthLabel(month)}. " +
                                        "Jump to year"
                            },
                    ) {
                        Text(
                            text = ArchiveLogic.monthLabel(month),
                            style = MaterialTheme.typography.titleLarge,
                            color = MaterialTheme.colorScheme.onSurface,
                        )
                    }
                    DropdownMenu(
                        expanded = yearMenuOpen,
                        onDismissRequest = { yearMenuOpen = false },
                    ) {
                        state.jumpYears.forEach { year ->
                            DropdownMenuItem(
                                text = { Text(year.toString()) },
                                onClick = {
                                    yearMenuOpen = false
                                    onJumpToYear(year)
                                },
                            )
                        }
                    }
                }
                IconButton(
                    onClick = { onStepMonth(1) },
                    modifier = Modifier.semantics {
                        contentDescription = "Next month"
                    },
                ) {
                    Icon(
                        Icons.AutoMirrored.Filled.KeyboardArrowRight,
                        contentDescription = null,
                    )
                }
            }
            Row(modifier = Modifier.fillMaxWidth()) {
                WEEKDAYS.forEach { weekday ->
                    Text(
                        text = weekday,
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        textAlign = TextAlign.Center,
                        modifier = Modifier.weight(1f),
                    )
                }
            }
            Spacer(Modifier.height(Spacing.sm))
            ArchiveLogic.calendarWeeks(month).forEach { week ->
                Row(modifier = Modifier.fillMaxWidth()) {
                    week.forEach { day ->
                        CalendarDay(
                            day = day,
                            count = day?.let { counts[it.dayOfMonth] } ?: 0,
                            isToday = day == state.today,
                            isSelected = day != null && day == state.selectedDay,
                            onClick = {
                                if (day != null) {
                                    onSelectDay(
                                        if (day == state.selectedDay) {
                                            null
                                        } else {
                                            day
                                        },
                                    )
                                }
                            },
                            modifier = Modifier.weight(1f),
                        )
                    }
                }
            }
            Spacer(Modifier.height(Spacing.lg))
          }
          }
        }

        val selected = state.selectedDay
        when {
            selected != null -> {
                item {
                    Text(
                        text = ArchiveLogic.dateLabel(
                            selected.atStartOfDay(
                                java.time.ZoneId.systemDefault(),
                            ).toInstant().toEpochMilli(),
                        ),
                        style = MaterialTheme.typography.titleMedium,
                    )
                }
                if (state.selectedDayPieces.isEmpty()) {
                    item {
                        Text(
                            text = "Nothing was begun on this day.",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme
                                .onSurfaceVariant,
                            modifier = Modifier.padding(
                                vertical = Spacing.md,
                            ),
                        )
                    }
                } else {
                    items(
                        state.selectedDayPieces,
                        key = { it.id },
                    ) { writing ->
                        ArchiveRow(
                            writing = writing,
                            appTheme = appTheme,
                            onClick = { onOpen(writing) },
                        )
                    }
                }
            }
            counts.isEmpty() -> item {
                ArchiveEmpty(
                    tab = ArchiveTab.CALENDAR,
                    state = state,
                    onClearFilters = onClearFilters,
                )
            }
            else -> item {
                Text(
                    text = "Tap a day to see what was begun then.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }
        item { Spacer(Modifier.height(Spacing.xxl)) }
    }
}

@Composable
private fun CalendarDay(
    day: LocalDate?,
    count: Int,
    isToday: Boolean,
    isSelected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Box(
        modifier = modifier
            .aspectRatio(1f)
            .clip(CircleShape)
            .background(
                when {
                    isSelected -> MaterialTheme.colorScheme.primaryContainer
                    else -> MaterialTheme.colorScheme.background
                },
            )
            .clickable(
                enabled = day != null,
                role = Role.Button,
                onClick = onClick,
            )
            .semantics {
                selected = isSelected
                if (day != null) {
                    contentDescription = buildString {
                        append(day.dayOfMonth)
                        if (isToday) append(", today")
                        when (count) {
                            0 -> append(", nothing begun")
                            1 -> append(", 1 piece begun")
                            else -> append(", $count pieces begun")
                        }
                    }
                }
            },
        contentAlignment = Alignment.Center,
    ) {
        if (day != null) {
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Text(
                    text = day.dayOfMonth.toString(),
                    style = MaterialTheme.typography.bodyMedium,
                    fontWeight = if (isToday || isSelected) {
                        FontWeight.SemiBold
                    } else {
                        FontWeight.Normal
                    },
                    color = when {
                        isSelected ->
                            MaterialTheme.colorScheme.onPrimaryContainer
                        isToday -> MaterialTheme.colorScheme.primary
                        count > 0 -> MaterialTheme.colorScheme.onSurface
                        else -> MaterialTheme.colorScheme.onSurfaceVariant
                    },
                )
                Box(
                    modifier = Modifier
                        .size(5.dp)
                        .clip(CircleShape)
                        .background(
                            if (count > 0) {
                                MaterialTheme.colorScheme.primary
                            } else {
                                MaterialTheme.colorScheme.background
                            },
                        ),
                )
            }
        }
    }
}

/**
 * On This Day: pieces begun on today's month/day in earlier years,
 * framed by how long ago. The tab stays even when it is empty.
 */
@Composable
internal fun OnThisDayList(
    state: ArchiveUiState,
    appTheme: LiteraryTheme,
    onOpen: (WritingEntity) -> Unit,
    onClearFilters: () -> Unit,
    modifier: Modifier = Modifier,
) {
    if (state.onThisDay.isEmpty()) {
        ArchiveEmpty(
            tab = ArchiveTab.ON_THIS_DAY,
            state = state,
            onClearFilters = onClearFilters,
            modifier = modifier,
        )
        return
    }
    LazyColumn(
        modifier = modifier
            .fillMaxSize()
            .padding(horizontal = adaptiveLayout.pageMargin),
    ) {
        item {
            Text(
                text = "From this day, in earlier years",
                style = MaterialTheme.typography.titleLarge,
                modifier = Modifier.padding(top = Spacing.xl),
            )
            Spacer(Modifier.height(Spacing.sm))
        }
        items(state.onThisDay, key = { it.id }) { writing ->
            ArchiveRow(
                writing = writing,
                appTheme = appTheme,
                framing = ArchiveLogic.yearsAgoLabel(
                    writing.createdAt,
                    state.today,
                ),
                onClick = { onOpen(writing) },
            )
        }
        item { Spacer(Modifier.height(Spacing.xxl)) }
    }
}
