package com.example

import com.example.data.analysis.AppKnowledgeRegistry
import com.example.data.model.AssistantRateLimiter
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class AppAssistantLogicTest {

    @Test
    fun registry_containsCoreRoutesAndDistinguishesMissingFeatures() {
        val routes = AppKnowledgeRegistry.validNavigationRoutes
        assertTrue("dashboard" in routes)
        assertTrue("workout" in routes)
        assertTrue("my_programs" in routes)
        assertTrue("muscle_map" in routes)
        assertTrue("ai_assistant" in routes)
        assertTrue("profile" in routes)

        assertTrue(AppKnowledgeRegistry.missingOrLimitedFeatures.isNotEmpty())
        val prompt = AppKnowledgeRegistry.buildCompactKnowledgePrompt()
        assertTrue(prompt.contains("HENÜZ MEVCUT OLMAYAN"))
        assertTrue(prompt.contains("Huawei Health"))
    }

    @Test
    fun searchFeatures_findsRelevantScreensForTurkishAndEnglishQueries() {
        val muscleMatches = AppKnowledgeRegistry.searchFeatures("muscle map")
        assertTrue(muscleMatches.any { it.route == "muscle_map" })

        val programMatches = AppKnowledgeRegistry.searchFeatures("süperset program")
        assertTrue(programMatches.any { it.route == "my_programs" })

        val recoveryMatches = AppKnowledgeRegistry.searchFeatures("uyku toparlanma")
        assertTrue(recoveryMatches.any { it.route == "recovery" })
    }

    @Test
    fun rateLimiter_blocksAboveLimitAndRecoversAfterWindow() {
        var clock = 1_000L
        val limiter = AssistantRateLimiter(
            maxRequestsPerWindow = 2,
            windowMillis = 60_000L,
            nowProvider = { clock }
        )
        assertEquals(0, limiter.checkAndRecord())
        assertEquals(0, limiter.checkAndRecord())
        val wait = limiter.checkAndRecord()
        assertTrue(wait in 1..60)

        clock += 60_001L
        assertEquals(0, limiter.checkAndRecord())
    }
}
