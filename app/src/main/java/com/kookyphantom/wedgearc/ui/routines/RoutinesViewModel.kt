package com.kookyphantom.wedgearc.ui.routines

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.kookyphantom.wedgearc.data.local.RoutineWithSteps
import com.kookyphantom.wedgearc.data.local.WedgeArcDatabase
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

class RoutinesViewModel(application: Application) : AndroidViewModel(application) {

    private val routineDao = WedgeArcDatabase.getInstance(application).routineDao()

    val routines: StateFlow<List<RoutineWithSteps>> = routineDao
        .observeRoutinesWithSteps()
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5_000L),
            initialValue = emptyList(),
        )

    fun createRoutine(name: String, steps: List<Pair<String, Int>>) {
        val trimmedName = name.trim()
        val sanitizedSteps = steps.mapNotNull { (title, minutes) ->
            val cleanTitle = title.trim()
            if (cleanTitle.isEmpty()) null else cleanTitle to minutes.coerceIn(1, 180)
        }
        if (trimmedName.isEmpty() || sanitizedSteps.isEmpty()) return

        viewModelScope.launch(Dispatchers.IO) {
            routineDao.insertRoutineWithSteps(
                name = trimmedName,
                isTemplate = false,
                steps = sanitizedSteps,
            )
        }
    }

    fun deleteRoutine(routineId: Long) {
        viewModelScope.launch(Dispatchers.IO) {
            routineDao.deleteRoutineById(routineId)
        }
    }
}
