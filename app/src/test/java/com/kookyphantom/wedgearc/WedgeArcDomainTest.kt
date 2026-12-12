package com.kookyphantom.wedgearc

import com.android.billingclient.api.BillingClient
import com.kookyphantom.wedgearc.audio.AmbientSound
import com.kookyphantom.wedgearc.billing.ProPlan
import com.kookyphantom.wedgearc.data.local.RoutineEntity
import com.kookyphantom.wedgearc.data.local.RoutineStepEntity
import com.kookyphantom.wedgearc.data.local.RoutineWithSteps
import com.kookyphantom.wedgearc.ui.timer.ActiveRoutineStepInfo
import com.kookyphantom.wedgearc.ui.timer.TimerUiState
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test

class WedgeArcDomainTest {

    @Test
    fun timerUiState_calculatesProgressAndCompletionAccurately() {
        val initial = TimerUiState(totalSeconds = 1500, remainingSeconds = 1500, isRunning = false)
        assertEquals(1.0f, initial.progress, 0.001f)
        assertFalse(initial.isCompleted)

        val halfway = initial.copy(remainingSeconds = 750, isRunning = true)
        assertEquals(0.5f, halfway.progress, 0.001f)
        assertFalse(halfway.isCompleted)

        val finished = initial.copy(remainingSeconds = 0, isRunning = false)
        assertEquals(0.0f, finished.progress, 0.001f)
        assertTrue(finished.isCompleted)
    }

    @Test
    fun activeRoutineStepInfo_formatsBadgeText() {
        val stepInfo = ActiveRoutineStepInfo(
            routineName = "Morning Launch",
            stepIndex = 0,
            totalSteps = 3,
            stepTitle = "Hydrate & Clear Desk",
            stepDurationMinutes = 2,
        )
        assertEquals("Step 1 of 3: Hydrate & Clear Desk", stepInfo.badgeText)
    }

    @Test
    fun routineWithSteps_ordersByStepOrderAndSumsDuration() {
        val routine = RoutineEntity(id = 10L, name = "Deep Work Sprint", isTemplate = true)
        val unsortedSteps = listOf(
            RoutineStepEntity(id = 3L, routineId = 10L, stepOrder = 2, title = "Break", durationMinutes = 5),
            RoutineStepEntity(id = 1L, routineId = 10L, stepOrder = 0, title = "Brain Dump", durationMinutes = 5),
            RoutineStepEntity(id = 2L, routineId = 10L, stepOrder = 1, title = "Deep Focus", durationMinutes = 25),
        )
        val stacked = RoutineWithSteps(routine = routine, steps = unsortedSteps)

        assertEquals(listOf("Brain Dump", "Deep Focus", "Break"), stacked.orderedSteps.map { it.title })
        assertEquals(35, stacked.totalMinutes)
    }

    @Test
    fun proPlans_haveValidPlayConsoleSkusAndTypes() {
        val plans = ProPlan.entries
        assertEquals(3, plans.size)
        assertEquals(plans.size, plans.map { it.productId }.distinct().size)

        assertEquals(BillingClient.ProductType.SUBS, ProPlan.YEARLY.productType)
        assertEquals(BillingClient.ProductType.SUBS, ProPlan.MONTHLY.productType)
        assertEquals(BillingClient.ProductType.INAPP, ProPlan.LIFETIME.productType)
        assertNotNull(ProPlan.YEARLY.badge)
    }

    @Test
    fun ambientSounds_exposeAllThreeOfflineTracks() {
        val tracks = AmbientSound.entries
        assertEquals(3, tracks.size)
        assertTrue(tracks.all { it.displayName.isNotBlank() })
    }
}
