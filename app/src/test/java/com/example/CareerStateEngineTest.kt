package com.example

import com.example.data.CareerPresets
import com.example.data.CareerStateEngine
import com.example.data.CareerStateFirestoreMapper
import com.example.data.CustomSkillOutcome
import com.example.data.DailyStreakDoc
import com.example.data.RoadmapStatus
import com.example.util.ResumePdfExporter
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class CareerStateEngineTest {

    @Test
    fun freshStudentState_startsUndecidedWithClass10ToCollegeStarterPrompts() {
        val state = CareerPresets.freshStudentState()
        assertFalse(state.hasActivePlan)
        assertEquals("Undecided", state.targetRole)
        assertEquals(7, state.readinessPercent)
        assertEquals(4, state.roadmap.size)
        assertEquals(RoadmapStatus.ACTIVE, state.roadmap.first().status)
        assertTrue(CareerPresets.discoverStarterPrompts.any { it.contains("Class 10") })
    }

    @Test
    fun demoAarav_hasValidInitialReadinessAndMatches() {
        val state = CareerPresets.demoAaravState()
        assertTrue(state.hasActivePlan)
        assertTrue(state.readinessPercent in 25..75)
        assertEquals(3, state.skills.size)
        assertEquals(2, state.projects.size)
        assertEquals(3, state.internships.size)

        val firstRole = state.internships.first()
        val matched = state.matchedSkillsFor(firstRole)
        val missing = state.missingSkillsFor(firstRole)
        assertTrue(matched.isNotEmpty())
        assertTrue(missing.isNotEmpty())
        assertEquals(firstRole.requiredSkills.size, matched.size + missing.size)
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
    fun engineMarkSkillAndCustomSkill_handleAllBranchesDeterministically() {
        val initial = CareerPresets.demoAaravState()
        val unlearned = initial.skills.first { !it.learned }

        val learnedOutcome = CareerStateEngine.markSkillLearned(initial, unlearned.id)
        assertNotNull(learnedOutcome)
        assertTrue(learnedOutcome!!.nextState.identity.resumeSkills.contains(unlearned.name))
        assertNull(CareerStateEngine.markSkillLearned(learnedOutcome.nextState, unlearned.id))

        assertTrue(CareerStateEngine.addOrLearnCustomSkill(initial, "   ") is CustomSkillOutcome.EmptyInput)
        assertTrue(CareerStateEngine.addOrLearnCustomSkill(learnedOutcome.nextState, unlearned.name) is CustomSkillOutcome.AlreadyLearned)

        val nextUnlearned = learnedOutcome.nextState.skills.firstOrNull { !it.learned }
        if (nextUnlearned != null) {
            val matchedExisting = CareerStateEngine.addOrLearnCustomSkill(learnedOutcome.nextState, nextUnlearned.name)
            assertTrue(matchedExisting is CustomSkillOutcome.LearnedExisting)
        }

        val added = CareerStateEngine.addOrLearnCustomSkill(learnedOutcome.nextState, "Docker")
        assertTrue(added is CustomSkillOutcome.AddedAndLearned)
        val dockerState = (added as CustomSkillOutcome.AddedAndLearned).nextState
        assertTrue(dockerState.identity.resumeSkills.contains("Docker"))
    }

    @Test
    fun engineProjectAndRoadmapTransitions_syncAcrossModules() {
        val initial = CareerPresets.demoAaravState()
        val proj = initial.projects.first { !it.completed }

        val stepToggled = CareerStateEngine.toggleProjectStep(initial, proj.id, 0)
        assertEquals(!proj.completedSteps[0], stepToggled.projects.first { it.id == proj.id }.completedSteps[0])

        val withUrl = CareerStateEngine.updateProjectRepoUrl(stepToggled, proj.id, " https://github.com/aarav/cricpulse ")
        assertEquals("https://github.com/aarav/cricpulse", withUrl.projects.first { it.id == proj.id }.repoUrl)

        val completedOutcome = CareerStateEngine.markProjectCompleted(withUrl, proj.id, "Shipped CricPulse at 120ms latency")!!
        val completedProj = completedOutcome.nextState.projects.first { it.id == proj.id }
        assertTrue(completedProj.completed)
        assertTrue(completedProj.completedSteps.all { it })
        assertTrue(completedOutcome.nextState.identity.resumeBullets.contains("Shipped CricPulse at 120ms latency"))

        val activeNode = completedOutcome.nextState.roadmap.first { it.status == RoadmapStatus.ACTIVE }
        val rmOutcome = CareerStateEngine.completeRoadmapStep(completedOutcome.nextState, activeNode.id)!!
        assertEquals(RoadmapStatus.COMPLETED, rmOutcome.nextState.roadmap.first { it.id == activeNode.id }.status)
    }

    @Test
    fun computeNextDailyStreak_handlesConsecutiveSameDayAndReset() {
        val yesterdayDoc = DailyStreakDoc(streakCount = 3, lastCheckInDate = "2026-12-02", totalCheckIns = 5)
        val incremented = CareerStateEngine.computeNextDailyStreak(yesterdayDoc, "Build milestone", "2026-12-03", "2026-12-02")
        assertEquals(4, incremented.streakCount)
        assertEquals(6, incremented.totalCheckIns)

        val sameDayRepeat = CareerStateEngine.computeNextDailyStreak(incremented, "Build milestone", "2026-12-03", "2026-12-02")
        assertEquals(4, sameDayRepeat.streakCount)
        assertEquals(6, sameDayRepeat.totalCheckIns)

        val brokenStreak = DailyStreakDoc(streakCount = 7, lastCheckInDate = "2026-11-20", totalCheckIns = 10)
        val resetDoc = CareerStateEngine.computeNextDailyStreak(brokenStreak, "Fresh start", "2026-12-03", "2026-12-02")
        assertEquals(1, resetDoc.streakCount)
        assertEquals(11, resetDoc.totalCheckIns)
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

    @Test
    fun firestoreMapper_handlesEmptyOrPartialPayloadSafely() {
        val restored = CareerStateFirestoreMapper.fromMap(emptyMap())
        assertEquals("Student Explorer", restored.studentName)
        assertEquals("Undecided", restored.targetRole)
        assertTrue(restored.roadmap.isEmpty())
        assertTrue(restored.skills.isEmpty())
    }

    @Test
    fun pdfFileNameSanitizer_handlesSpacesSymbolsAndBlankInput() {
        assertEquals("Aarav_Verma_Resume.pdf", ResumePdfExporter.buildOutputFileName("Aarav Verma"))
        assertEquals("VeloCareer_Student_Resume.pdf", ResumePdfExporter.buildOutputFileName("   "))
        assertEquals("Riya_K__Resume.pdf", ResumePdfExporter.buildOutputFileName("Riya/K!"))
    }
}
