package com.spiritualdisciplines.ui

import androidx.compose.foundation.clickable
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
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
import androidx.compose.foundation.layout.width
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.MenuBook
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Checkbox
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.spiritualdisciplines.data.BibleReadingProgress
import com.spiritualdisciplines.data.DailyRecord
import com.spiritualdisciplines.data.PreviousFiveDayAssignments
import com.spiritualdisciplines.data.ReadingPlanRepository
import com.spiritualdisciplines.viewmodel.MainViewModel
import java.time.LocalDate
import java.time.format.DateTimeFormatter
import java.time.temporal.ChronoUnit

private val readingDateFormatter = DateTimeFormatter.ofPattern("MMM d")

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun BibleScreen(viewModel: MainViewModel) {
    val haptics = rememberExpressiveHaptics()
    val todayRecord by viewModel.todayRecord.collectAsStateWithLifecycle()
    val readingPlanId by viewModel.readingPlanId.collectAsStateWithLifecycle()
    val startDateEpoch by viewModel.readingPlanStartDate.collectAsStateWithLifecycle()
    val preferredTranslation by viewModel.preferences.bibleTranslation.collectAsStateWithLifecycle(initialValue = "NIV")
    val preferredTextSize by viewModel.bibleTextSize.collectAsStateWithLifecycle()
    val allRecords by viewModel.allDailyRecords.collectAsStateWithLifecycle()
    
    var selectedTabIndex by remember { mutableIntStateOf(0) }
    var readerInitialBook by remember { mutableStateOf<String?>(null) }
    var readerInitialChapter by remember { mutableStateOf<Int?>(null) }

    val currentPlan = remember(readingPlanId) { ReadingPlanRepository.getPlan(readingPlanId) }
    
    val today = remember { LocalDate.now() }
    val planStartDate = remember(startDateEpoch) { LocalDate.ofEpochDay(startDateEpoch) }
    val dayOfYear = remember(startDateEpoch, today) {
        val daysBetween = ChronoUnit.DAYS.between(planStartDate, today).toInt()
        val day = daysBetween + 1
        if (day > 0) day else 1 
    }

    var selectedPlanDay by remember(readingPlanId, startDateEpoch) { mutableIntStateOf(dayOfYear) }
    val selectedDate = remember(planStartDate, selectedPlanDay) {
        planStartDate.plusDays((selectedPlanDay - 1).toLong())
    }
    val selectedDateString = remember(selectedDate) { selectedDate.format(DateTimeFormatter.ISO_LOCAL_DATE) }
    val selectedReading = remember(currentPlan, selectedPlanDay) {
        currentPlan.getReadingForDay(selectedPlanDay)
    }
    val selectedRecord = if (selectedDate == today) {
        todayRecord
    } else {
        allRecords.firstOrNull { it.date == selectedDateString } ?: DailyRecord(selectedDateString)
    }

    val progressScope = BibleReadingProgress.scope(currentPlan.id, startDateEpoch)
    val previousPassages = PreviousFiveDayAssignments.passages(currentPlan.id, selectedPlanDay)
    val progress = remember(selectedRecord.bibleProgress) {
        BibleReadingProgress.parse(selectedRecord.bibleProgress)
    }
    val needsReview = progress.needsReview(progressScope, previousPassages)
    val checked = progress.checked(progressScope, selectedReading.passages, previousPassages)
    var showReview by remember(progressScope, selectedDateString) { mutableStateOf(false) }

    val nextPlanDay = remember(allRecords, currentPlan, planStartDate, dayOfYear, progressScope) {
        val recordsByDate = allRecords.associateBy { it.date }
        (1 until dayOfYear).firstOrNull { planDay ->
            val reading = currentPlan.getReadingForDay(planDay)
            val date = planStartDate.plusDays((planDay - 1).toLong()).format(DateTimeFormatter.ISO_LOCAL_DATE)
            val record = recordsByDate[date]
            val previous = PreviousFiveDayAssignments.passages(currentPlan.id, planDay)
            val needsLegacyReview = previous != null && record != null &&
                BibleReadingProgress.parse(record.bibleProgress).needsReview(progressScope, previous)
            reading.passages.isNotEmpty() && (record?.readBible != true || needsLegacyReview)
        } ?: dayOfYear
    }
    val isBehind = nextPlanDay < dayOfYear

    fun resolveOldChecks(keepMatching: Boolean) {
        showReview = false
        viewModel.updateDailyRecord(selectedDateString) { record ->
            val stored = BibleReadingProgress.parse(record.bibleProgress)
            if (!stored.needsReview(progressScope, previousPassages) || previousPassages == null) {
                record
            } else {
                val carry = if (keepMatching) {
                    stored.carryConfirmed(previousPassages, selectedReading.passages)
                } else {
                    emptySet()
                }
                record.copy(
                    bibleProgress = stored.save(progressScope, carry),
                    readBible = selectedReading.passages.isNotEmpty() && selectedReading.passages.all { it in carry }
                )
            }
        }
    }

    if (showReview && needsReview && previousPassages != null) {
        val oldChecks = progress.passagesAtLegacyPositions(previousPassages)
        val retained = progress.carryConfirmed(previousPassages, selectedReading.passages)
        AlertDialog(
            onDismissRequest = { showReview = false },
            title = { Text("Review old checkmarks") },
            text = {
                Column(
                    modifier = Modifier.verticalScroll(rememberScrollState()),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Text("The app didn’t save which plan these checks came from. If this was your old Five Day list, the checked passages below are the ones it would have meant.")
                    Text(
                        if (oldChecks.isEmpty()) "None of the saved checks match positions in the old Five Day list."
                        else oldChecks.joinToString("\n")
                    )
                    if (retained.isNotEmpty()) {
                        Text("Only passages also on the corrected list will carry over.")
                    }
                }
            },
            confirmButton = {
                if (retained.isNotEmpty()) {
                    TextButton(onClick = { resolveOldChecks(true) }) { Text("Keep matching checks") }
                }
            },
            dismissButton = {
                TextButton(onClick = { resolveOldChecks(false) }) { Text("Start with no checks") }
            }
        )
    }

    val tabs = remember { listOf("Daily Plan", "Read Bible") }

    fun openReader(passage: String) {
        val parts = passage.split(" ")
        if (parts.size >= 2) {
            val book = parts.dropLast(1).joinToString(" ")
            val chapterPart = parts.last().split("-").first().split(":").first()
            val chapter = chapterPart.toIntOrNull()
            
            readerInitialBook = book
            readerInitialChapter = chapter
            selectedTabIndex = 1
        }
    }

    Scaffold(
        containerColor = MaterialTheme.colorScheme.background,
        topBar = {
            DisciplineTabRow(
                tabs = tabs,
                selectedTabIndex = selectedTabIndex,
                onTabSelected = { selectedTabIndex = it }
            )
        }
    ) { padding ->
        if (selectedTabIndex == 0) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(padding)
                    .verticalScroll(rememberScrollState())
                    .padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Text(currentPlan.name, style = MaterialTheme.typography.titleLarge)
                    if (isBehind && selectedPlanDay == dayOfYear) {
                        TextButton(
                            onClick = {
                                haptics.selected { selectedPlanDay = nextPlanDay }
                            },
                            contentPadding = PaddingValues(0.dp),
                            modifier = Modifier.height(32.dp)
                        ) {
                            Text("Catch up from day $nextPlanDay")
                        }
                    }
                }
                
                DisciplineCard(modifier = Modifier.fillMaxWidth()) {
                    Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                        DisciplineDateNavigator(
                            title = "Day $selectedPlanDay",
                            subtitle = if (selectedPlanDay == dayOfYear) {
                                "Today"
                            } else {
                                selectedDate.format(readingDateFormatter)
                            },
                            isToday = selectedPlanDay == dayOfYear,
                            canGoPrevious = selectedPlanDay > 1,
                            canGoNext = true,
                            previousContentDescription = "Previous reading day",
                            nextContentDescription = "Next reading day",
                            onPrevious = { selectedPlanDay-- },
                            onNext = { selectedPlanDay++ },
                            onToday = { selectedPlanDay = dayOfYear }
                        )
                        
                        if (selectedReading.passages.isEmpty()) {
                            Text(
                                "No scheduled readings for this day.",
                                style = MaterialTheme.typography.bodyLarge,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }

                        if (needsReview) {
                            Text("This day’s readings changed. Review your old checkmarks before updating them.")
                            TextButton(onClick = { showReview = true }) { Text("Review old checkmarks") }
                        }

                        selectedReading.passages.forEach { passage ->
                            val isChecked = passage in checked
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Row(
                                    modifier = Modifier
                                        .weight(1f)
                                        .clickable(enabled = !needsReview) {
                                            if (isChecked) haptics.toggle(false) else haptics.confirm()
                                            viewModel.updateDailyRecord(selectedDateString) { record ->
                                                val stored = BibleReadingProgress.parse(record.bibleProgress)
                                                if (stored.needsReview(progressScope, previousPassages)) {
                                                    record
                                                } else {
                                                    val current = stored.checked(
                                                        progressScope, selectedReading.passages, previousPassages
                                                    )
                                                    val updated = if (isChecked) current - passage else current + passage
                                                    record.copy(
                                                        bibleProgress = stored.save(progressScope, updated),
                                                        readBible = selectedReading.passages.all { it in updated }
                                                    )
                                                }
                                            }
                                        }
                                        .padding(vertical = 8.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Checkbox(
                                        checked = isChecked,
                                        onCheckedChange = null
                                    )
                                    Spacer(modifier = Modifier.width(12.dp))
                                    Text(
                                        passage,
                                        style = MaterialTheme.typography.bodyLarge,
                                        color = if (isChecked) MaterialTheme.colorScheme.onSurfaceVariant else MaterialTheme.colorScheme.onSurface
                                    )
                                }
                                IconButton(onClick = { haptics.pressed { openReader(passage) } }) {
                                    Icon(Icons.AutoMirrored.Filled.MenuBook, contentDescription = "Read $passage", tint = MaterialTheme.colorScheme.primary)
                                }
                            }
                        }
                    }
                }
            }
        } else {
            Box(modifier = Modifier.padding(padding).fillMaxSize()) {
                BibleReader(
                    translation = preferredTranslation,
                    initialFontSizeSp = preferredTextSize,
                    onFontSizeChange = viewModel.preferences::setBibleTextSize,
                    initialBook = readerInitialBook,
                    initialChapter = readerInitialChapter,
                    onClose = null,
                    getCachedChapter = { id -> viewModel.getCachedChapter(id) },
                    insertCachedChapter = { chapter -> viewModel.insertCachedChapter(chapter) }
                )
            }
        }
    }
}
