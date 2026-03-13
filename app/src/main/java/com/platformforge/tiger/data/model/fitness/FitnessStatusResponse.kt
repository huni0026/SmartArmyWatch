package com.platformforge.tiger.data.model.fitness

import com.google.gson.annotations.SerializedName

data class FitnessStatusResponse(
    @SerializedName("courses")
    val courses: List<FitnessCourse>
)

data class FitnessCourse(
    @SerializedName("courseNum")
    val courseNum: Int,
    @SerializedName("physicalItems")
    val physicalItems: List<PhysicalItem>,
    @SerializedName("totalResult")
    val totalResult: TotalResult?
)

data class PhysicalItem(
    @SerializedName("physicalId")
    val physicalId: Int,
    @SerializedName("physicalName")
    val physicalName: String,
    @SerializedName("rawValue")
    val rawValue: Double?,
    @SerializedName("gradeNum")
    val gradeNum: Int?,
    @SerializedName("gradeName")
    val gradeName: String?,
    @SerializedName("score")
    val score: Double?,
    @SerializedName("pass")
    val pass: Boolean?,
    @SerializedName("status")
    val status: String
) {
    fun isExcluded() = status == "excluded"
    fun isRegistered() = status == "registered"
}

data class TotalResult(
    @SerializedName("totalScore")
    val totalScore: Double,
    @SerializedName("gradeNum")
    val gradeNum: Int,
    @SerializedName("gradeName")
    val gradeName: String,
    @SerializedName("isPass")
    val isPass: Boolean
)
