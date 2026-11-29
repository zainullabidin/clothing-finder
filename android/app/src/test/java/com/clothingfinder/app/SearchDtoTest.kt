package com.clothingfinder.app

import com.clothingfinder.app.data.search.api.SearchOptionsDto
import com.clothingfinder.app.data.search.api.SearchResponseDto
import com.google.gson.Gson
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class SearchDtoTest {
    @Test
    fun parsesSearchOptionsWithDisabledFr02Gate() {
        val json = """
            {
              "predefined_styles": ["Casual", "Formal"],
              "occasions": ["Everyday"],
              "clarification": {
                "enabled": false,
                "status": "provisional_disabled",
                "reason": "Pending client evidence"
              }
            }
        """.trimIndent()
        val options = Gson().fromJson(json, SearchOptionsDto::class.java)
        assertEquals(listOf("Casual", "Formal"), options.predefinedStyles)
        assertFalse(options.clarification.enabled)
    }

    @Test
    fun parsesClosestAlternativesConflictsAndMockSummary() {
        val json = """
            {
              "criteria": {
                "predefined_style": "Formal",
                "style_query": "linen kurta",
                "occasion": "Everyday",
                "budget_pkr": "1500.00",
                "city": "Lahore"
              },
              "match_status": "CLOSEST_ALTERNATIVES",
              "explanation": "No exact match was found.",
              "conflicts": [
                {
                  "code": "BUDGET_CONFLICT",
                  "conflicting_fields": ["budget_pkr", "style"],
                  "message": "Matching items start at PKR 2499.00.",
                  "suggested_actions": ["Increase or clear budget"]
                }
              ],
              "clarification": {
                "enabled": false,
                "status": "provisional_disabled",
                "reason": "Pending client evidence",
                "interpretations": []
              },
              "summary": {
                "text": "Showing 1 closest alternative.",
                "provider_mode": "deterministic_mock",
                "is_mocked": true,
                "clarification_active": false,
                "limitations": ["Deterministic development summary"]
              },
              "exact_matches": [],
              "closest_alternatives": [
                {
                  "id": "id-1",
                  "name": "Fixture Linen Kurta",
                  "image_url": "http://image",
                  "price": {"amount": "2499.00", "currency": "PKR"},
                  "source": {"name": "Fixture", "domain": "fixture.invalid"},
                  "stock": {"status": "IN_STOCK", "display": "In Stock"},
                  "purchase_routes": [],
                  "missing_fields": ["description"],
                  "has_conflicts": false,
                  "match_label": "Closest alternative",
                  "unmet_criteria": ["Exceeds budget PKR 1500.00"]
                }
              ],
              "total_exact_matches": 0,
              "total_closest_alternatives": 1,
              "elapsed_ms": 5
            }
        """.trimIndent()
        val response = Gson().fromJson(json, SearchResponseDto::class.java)
        assertEquals("CLOSEST_ALTERNATIVES", response.matchStatus)
        assertEquals("1500.00", response.criteria.budgetPkr)
        assertEquals("BUDGET_CONFLICT", response.conflicts.single().code)
        assertTrue(response.summary.isMocked)
        assertFalse(response.clarification.enabled)
        assertEquals("Closest alternative", response.closestAlternatives.single().matchLabel)
    }
}
