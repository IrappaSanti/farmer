package com.example.farmer.model

data class CropDetailsModel(
    val id: String,
    val name: String?,
    val category: String?,
    val sowingDate: String,
    val harvestingDate: String,
    val sitePercentage: String,
    val locationCount: Int,
    val imageCount: Int
)


