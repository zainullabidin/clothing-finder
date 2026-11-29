package com.clothingfinder.app.data.sizeprofile.api

import com.google.gson.annotations.SerializedName

data class SizeProfileDto(
    @SerializedName("tops_size") val topsSize: String? = null,
    @SerializedName("bottoms_size") val bottomsSize: String? = null,
    @SerializedName("one_piece_size") val onePieceSize: String? = null,
    @SerializedName("updated_at") val updatedAt: String? = null,
)
