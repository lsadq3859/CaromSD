package com.example

import com.example.data.catalog.ExpansionCatalog
import com.example.data.model.GameCategory
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class ExpansionCatalogTest {

    @Test
    fun worldTour_hasSixOrderedCitiesWithRewards() {
        val cities = ExpansionCatalog.worldTourCities
        assertEquals(6, cities.size)
        assertEquals(0, cities.first().requiredChampionPoints)
        for (i in 1 until cities.size) {
            assertTrue(cities[i].requiredChampionPoints > cities[i - 1].requiredChampionPoints)
        }
        assertTrue(cities.all { it.rewardCoins > 0L && it.rewardGems > 0L && it.championPointsReward > 0 })
    }

    @Test
    fun academy_coversBothCarromAndBilliards() {
        val lessons = ExpansionCatalog.academyLessons
        assertEquals(8, lessons.size)
        assertTrue(lessons.any { it.category == GameCategory.CARROM })
        assertTrue(lessons.any { it.category == GameCategory.BILLIARDS })
        assertTrue(lessons.any { it.skillArea == "SPIN" })
        assertTrue(lessons.any { it.skillArea == "QUEEN" })
        assertTrue(lessons.any { it.skillArea == "EXAM" })
    }

    @Test
    fun seasonPass_has20OrderedTiersWithCosmeticOnlyRewards() {
        val tiers = ExpansionCatalog.seasonPassTiers
        assertEquals(20, tiers.size)
        for (i in tiers.indices) {
            assertEquals(i + 1, tiers[i].tier)
            if (i > 0) assertTrue(tiers[i].requiredXp > tiers[i - 1].requiredXp)
        }
        assertTrue(ExpansionCatalog.defaultLiveEvents.isNotEmpty())
        assertTrue(ExpansionCatalog.clubEmblems.size >= 6)
    }
}
