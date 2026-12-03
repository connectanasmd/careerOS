package com.example

import com.example.data.CareerPresets
import com.example.data.CareerStateFirestoreMapper
import com.example.data.RoadmapStatus
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class CareerStateEngineTest {

    @Test
    fun demoAarav_hasValidInitialReadinessAndMatches() {
        val state = CareerPresets.demoAaravState()
        assertTrue(state.hasActivePlan)
        assertTrue(state.readinessPercent in 25..75)
        assertEquals(3, state.skills.size)
        assertEquals(2, state.projects.size)
        assertEquals(3, state.internships.size)
    }

    @Test
    fun learningSkillAndCompletingProject_increasesReadinessAndInternshipMatch() {
        val initial = CareerPresets.demoAaravState()
        val firstRole = initial.internships.first()
        val initialMatch = initial.matchScoreFor(firstRole)
        val initialReadiness = initial.readinessPercent

        val updated = initial.copy(
            skills = initial.skills.map { it.copy(learned = true) },
            projects = initial.projects.map { it.copy(completed = true) },
            roadmap = initial.roadmap.map { it.copy(status = RoadmapStatus.COMPLETED) }
        )

        assertTrue(updated.readinessPercent > initialReadiness)
        assertEquals(100, updated.readinessPercent)
        assertTrue(updated.matchScoreFor(firstRole) > initialMatch)
    }

    @Test
    fun firestoreMapRoundTrip_preservesCareerStateAndCoercesTypes() {
        val original = CareerPresets.demoAaravState()
        val map = CareerStateFirestoreMapper.toMutableMap(original)
        val restored = CareerStateFirestoreMapper.fromMap(map)

        assertEquals(original.targetRole, restored.targetRole)
        assertEquals(original.readinessPercent, restored.readinessPercent)
        assertEquals(original.skills.size, restored.skills.size)
        assertEquals(original.projects.size, restored.projects.size)
        assertEquals(original.internships.size, restored.internships.size)
        assertEquals(original.identity.linkedInHeadline, restored.identity.linkedInHeadline)
        assertEquals(original.roadmap.first().stepNumber, restored.roadmap.first().stepNumber)
    }
}
