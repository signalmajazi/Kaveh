package ir.kaveh.browser

import ir.kaveh.browser.billing.Feature
import ir.kaveh.browser.billing.Plan
import ir.kaveh.browser.billing.PlanCatalog
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class PlanCatalogTest {

    @Test
    fun freePlanIncludesCorePrivacyThemesAndTor() {
        assertTrue(PlanCatalog.includes(Plan.FREE, Feature.CORE))
        assertTrue(PlanCatalog.includes(Plan.FREE, Feature.THEMES))
        assertTrue(PlanCatalog.includes(Plan.FREE, Feature.TOR_SPACE))
    }

    @Test
    fun freePlanExcludesServerCostFeatures() {
        assertFalse(PlanCatalog.includes(Plan.FREE, Feature.AI_SUMMARY))
        assertFalse(PlanCatalog.includes(Plan.FREE, Feature.AI_SEARCH))
        assertFalse(PlanCatalog.includes(Plan.FREE, Feature.SYNC))
        assertFalse(PlanCatalog.includes(Plan.FREE, Feature.CLOUD_BACKUP))
        assertFalse(PlanCatalog.includes(Plan.FREE, Feature.AUTOMATION))
        assertFalse(PlanCatalog.includes(Plan.FREE, Feature.PARENTAL))
    }

    @Test
    fun plusPlanCoversAiAndSyncOnly() {
        assertTrue(PlanCatalog.includes(Plan.PLUS, Feature.AI_SUMMARY))
        assertTrue(PlanCatalog.includes(Plan.PLUS, Feature.AI_SEARCH))
        assertTrue(PlanCatalog.includes(Plan.PLUS, Feature.SYNC))
        assertTrue(PlanCatalog.includes(Plan.PLUS, Feature.CLOUD_BACKUP))
        assertFalse(PlanCatalog.includes(Plan.PLUS, Feature.AUTOMATION))
        assertFalse(PlanCatalog.includes(Plan.PLUS, Feature.MULTI_PROFILE))
        assertFalse(PlanCatalog.includes(Plan.PLUS, Feature.PARENTAL))
    }

    @Test
    fun proPlanAddsAutomationAndProfiles() {
        assertTrue(PlanCatalog.includes(Plan.PRO, Feature.AUTOMATION))
        assertTrue(PlanCatalog.includes(Plan.PRO, Feature.MULTI_PROFILE))
        assertTrue(PlanCatalog.includes(Plan.PRO, Feature.DEVTOOLS))
        assertTrue(PlanCatalog.includes(Plan.PRO, Feature.AI_SUMMARY))
        assertFalse(PlanCatalog.includes(Plan.PRO, Feature.PARENTAL))
    }

    @Test
    fun familyPlanIncludesEverything() {
        Feature.entries.forEach { feature ->
            assertTrue("family should include ${feature.name}", PlanCatalog.includes(Plan.FAMILY, feature))
        }
    }

    @Test
    fun freeFeatureListOnlyHasFreeFeatures() {
        val free = PlanCatalog.featuresFor(Plan.FREE)
        assertTrue(free.isNotEmpty())
        assertTrue(free.all { it.requiredPlan == Plan.FREE })
    }
}
