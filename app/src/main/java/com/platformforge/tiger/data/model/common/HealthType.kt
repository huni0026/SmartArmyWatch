package com.platformforge.tiger.data.model.common

enum class ExerciseType(val korean: String, val route: String) {
    RUNNING("뜀걸음", "health_timer?type=running"),
    SITUP("윗몸일으키기", "health_timer?type=situp"),
    PUSHUP("팔굽혀펴기", "health_timer?type=pushup")
}