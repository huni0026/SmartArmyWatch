package com.platformforge.tiger.data.model.common

data class InitialMessage(
    val configType: String,
    val configKey: String,
    val displayOrder: Int,
    val useYn: Boolean,
    val configValue: ConfigValue
)

data class ConfigValue(
    val title: String,
    val message: String
)