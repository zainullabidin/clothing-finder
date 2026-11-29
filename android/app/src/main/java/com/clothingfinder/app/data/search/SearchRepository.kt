package com.clothingfinder.app.data.search

import com.clothingfinder.app.data.search.api.ColourGuidanceResponseDto
import com.clothingfinder.app.data.search.api.SearchApi
import com.clothingfinder.app.data.search.api.SearchOptionsDto
import com.clothingfinder.app.data.search.api.SearchRequestDto
import com.clothingfinder.app.data.search.api.SearchResponseDto

interface SearchDataSource {
    suspend fun options(): SearchOptionsDto
    suspend fun search(request: SearchRequestDto): SearchResponseDto
    suspend fun colourGuidance(
        colour: String? = null,
        skinTone: String? = null,
    ): ColourGuidanceResponseDto = ColourGuidanceResponseDto(colour = colour, skinTone = skinTone)
}

class SearchRepository(private val api: SearchApi) : SearchDataSource {
    override suspend fun options(): SearchOptionsDto = api.options()
    override suspend fun search(request: SearchRequestDto): SearchResponseDto = api.search(request)
    override suspend fun colourGuidance(
        colour: String?,
        skinTone: String?,
    ): ColourGuidanceResponseDto = api.colourGuidance(colour = colour, skinTone = skinTone)
}
