package com.platformforge.tiger.data.model.religion

data class ReligionOption(
    val id: String,
    val displayOrder: Int,
    val useYn: Boolean,
    val value: String,
)

data class ReligionOptionResponse(
    val religions: List<ReligionOption>
)