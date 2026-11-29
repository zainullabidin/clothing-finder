package com.clothingfinder.app

import com.clothingfinder.app.data.api.ListingPageDto
import com.google.gson.Gson
import org.junit.Assert.assertEquals
import org.junit.Test

class ListingDtoTest {
    @Test
    fun parsesMissingPriceUnknownStockAndRoutes() {
        val json = """{"count":1,"next":null,"previous":null,"results":[{"id":"id-1","name":"Kurta","image_url":"http://image","price":null,"source":{"name":"Fixture","domain":"fixture.invalid"},"stock":{"status":"UNKNOWN","display":"NA"},"purchase_routes":[],"missing_fields":["price_amount"],"has_conflicts":true}]}"""
        val page = Gson().fromJson(json, ListingPageDto::class.java)
        assertEquals(null, page.results.single().price)
        assertEquals("NA", page.results.single().stock.display)
        assertEquals(true, page.results.single().hasConflicts)
        assertEquals(null, page.results.single().matchLabel)
        assertEquals(null, page.results.single().unmetCriteria)
    }
}
