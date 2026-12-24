package com.kookyphantom.wedgearc.ui.stats

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.kookyphantom.wedgearc.data.local.AppPreferencesManager
import com.kookyphantom.wedgearc.data.local.FocusSessionEntity
import com.kookyphantom.wedgearc.data.local.WedgeArcDatabase
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId
import java.time.format.TextStyle
import java.util.Locale

data class DailyFocusMinutes(
    val dayLabel: String,
    val minutes: Int,
    val isToday: Boolean = false,
)

data class StatsUiState(
    val totalFocusMinutes: Int = 0,
    val sessionsCompleted: Int = 0,
    val last7Days: List<DailyFocusMinutes> = emptyList(),
    val recentSessions: List<FocusSessionEntity> = emptyList(),
)

class StatsViewModel(application: Application) : AndroidViewModel(application) {

    private val focusSessionDao = WedgeArcDatabase.getInstance(application).focusSessionDao()
    private val prefsManager = AppPreferencesManager.getInstance(application)

    val uiState: StateFlow<StatsUiState> = combine(
        focusSessionDao.observeCompletedSessions(),
        prefsManager.languageCode,
    ) { sessions, languageCode ->
        buildUiState(sessions, languageCode)
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000L),
        initialValue = buildUiState(emptyList(), prefsManager.languageCode.value),
    )

    private fun buildUiState(
        sessions: List<FocusSessionEntity>,
        languageCode: String,
    ): StatsUiState {
        val zoneId = ZoneId.systemDefault()
        val today = LocalDate.now(zoneId)
        val locale = Locale.forLanguageTag(languageCode)

        val minutesByDate = sessions.groupBy { session ->
            Instant.ofEpochMilli(session.completedAtMillis)
                .atZone(zoneId)
                .toLocalDate()
        }.mapValues { (_, daySessions) ->
            daySessions.sumOf { it.durationMinutes }
        }

        val last7Days = (6 downTo 0).map { daysAgo ->
            val date = today.minusDays(daysAgo.toLong())
            val isToday = date == today
            val label = if (isToday) {
                "Today"
            } else {
                date.dayOfWeek.getDisplayName(TextStyle.SHORT, locale)
            }
            DailyFocusMinutes(
                dayLabel = label,
                minutes = minutesByDate[date] ?: 0,
                isToday = isToday,
            )
        }

        return StatsUiState(
            totalFocusMinutes = sessions.sumOf { it.durationMinutes },
            sessionsCompleted = sessions.size,
            last7Days = last7Days,
            recentSessions = sessions.take(20),
        )
    }
}
