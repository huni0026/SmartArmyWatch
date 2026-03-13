package com.platformforge.tiger.utils

import android.util.Log
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.time.format.DateTimeParseException
import java.util.Date
import java.util.Locale

/**
 * 날짜 및 시간 관련 유틸리티 헬퍼 클래스
 */
object DateTimeHelper {
    private const val TAG = "DateTimeHelper"

    // 공통으로 사용되는 날짜 시간 포맷
    private const val DEFAULT_DATETIME_FORMAT = "yyyy-MM-dd HH:mm:ss"
    private const val DEFAULT_DATE_FORMAT = "yyyy-MM-dd"

    private val defaultDateTimeFormatter = DateTimeFormatter.ofPattern(DEFAULT_DATETIME_FORMAT)
    private val defaultDateFormatter = DateTimeFormatter.ofPattern(DEFAULT_DATE_FORMAT)

    // ===== UI 표시용 포맷터 (한국어) =====

    /** 시간만 표시: "14:30" */
    val timeFormatter: DateTimeFormatter = DateTimeFormatter.ofPattern("HH:mm")

    /** 월일 요일: "12월 14일 (토)" */
    val dateWithDayFormatter: DateTimeFormatter = DateTimeFormatter.ofPattern("MM월 dd일 (E)", Locale.KOREAN)

    /** 월/일 시:분: "12/14 14:30" */
    val shortDateTimeFormatter: DateTimeFormatter = DateTimeFormatter.ofPattern("MM/dd HH:mm")

    /** 월일 (0 패딩 없음): "12월 14일" */
    val monthDayFormatter: DateTimeFormatter = DateTimeFormatter.ofPattern("M월 d일", Locale.KOREAN)

    /** 월/일 간단: "12/14" */
    val shortDateFormatter: DateTimeFormatter = DateTimeFormatter.ofPattern("M/d")

    /** 월일 요일 시분: "12월 14일 (토) 14:30" */
    val fullDisplayFormatter: DateTimeFormatter = DateTimeFormatter.ofPattern("M월 d일 (E) HH:mm", Locale.KOREAN)

    /** 요일만: "토" */
    val dayOfWeekFormatter: DateTimeFormatter = DateTimeFormatter.ofPattern("E", Locale.KOREAN)

    /** 시간 범위용: "14:30 - 16:00" */
    fun formatTimeRange(start: LocalDateTime, end: LocalDateTime): String {
        return "${start.format(timeFormatter)} - ${end.format(timeFormatter)}"
    }

    /**
     * 문자열을 LocalDateTime으로 변환
     *
     * @param dateTimeString 변환할 날짜시간 문자열 ("yyyy-MM-dd HH:mm:ss" 형식)
     */
    fun parseDateTime(dateTimeString: String): LocalDateTime {
        return LocalDateTime.parse(dateTimeString, defaultDateTimeFormatter)
    }

    /**
     * 문자열을 LocalDate로 변환
     *
     * @param dateString 변환할 날짜 문자열 ("yyyy-MM-dd" 형식)
     */
    fun parseDate(dateString: String): LocalDate {
        return LocalDate.parse(dateString, defaultDateFormatter)
    }

    /**
     * 문자열을 Date 객체로 변환
     *
     * @param dateTimeString 변환할 날짜시간 문자열
     * @return Date 객체, 파싱 실패시 null
     */
    fun parseToDate(dateTimeString: String): Date? {
        val localDateTime = parseDateTime(dateTimeString) ?: return null
        return try {
            Date.from(localDateTime.atZone(ZoneId.systemDefault()).toInstant())
        } catch (e: Exception) {
            Log.e(TAG, "Failed to convert LocalDateTime to Date", e)
            null
        }
    }

    /**
     * LocalDateTime을 문자열로 변환
     *
     * @param dateTime 변환할 LocalDateTime
     * @return 형식화된 날짜시간 문자열
     */
    fun formatDateTime(dateTime: LocalDateTime): String {
        return dateTime.format(defaultDateTimeFormatter)
    }

    /**
     * LocalDate를 문자열로 변환
     *
     * @param date 변환할 LocalDate
     * @return 형식화된 날짜 문자열
     */
    fun formatDate(date: LocalDate): String {
        return date.format(defaultDateFormatter)
    }

    /**
     * 날짜가 오늘 이전인지 확인
     *
     * @param dateTimeString 확인할 날짜시간 문자열
     * @return 오늘 이전이면 true, 아니면 false
     */
    fun isDateBeforeToday(dateTimeString: String): Boolean {
        val dateTime = parseDateTime(dateTimeString)
        val today = LocalDate.now(ZoneId.systemDefault())
        val scheduleDate = dateTime.toLocalDate()
        return scheduleDate.isBefore(today)
    }

    /**
     * 날짜가 오늘인지 확인
     *
     * @param dateTimeString 확인할 날짜시간 문자열
     * @return 오늘이면 true, 아니면 false
     */
    fun isToday(dateTimeString: String): Boolean {
        val dateTime = parseDateTime(dateTimeString)
        val today = LocalDate.now(ZoneId.systemDefault())
        val scheduleDate = dateTime.toLocalDate()
        return scheduleDate.isEqual(today)
    }

    /**
     * 날짜가 미래인지 확인
     *
     * @param dateTimeString 확인할 날짜시간 문자열
     * @return 미래이면 true, 아니면 false
     */
    fun isDateAfterToday(dateTimeString: String): Boolean {
        val dateTime = parseDateTime(dateTimeString)
        val today = LocalDate.now(ZoneId.systemDefault())
        val scheduleDate = dateTime.toLocalDate()
        return scheduleDate.isAfter(today)
    }
}

// ===== LocalDateTime 확장 함수 =====

/** 시간만: "14:30" */
fun LocalDateTime.toTimeString(): String = format(DateTimeHelper.timeFormatter)

/** 월일 요일: "12월 14일 (토)" */
fun LocalDateTime.toDateWithDayString(): String = format(DateTimeHelper.dateWithDayFormatter)

/** 월/일 시:분: "12/14 14:30" */
fun LocalDateTime.toShortDateTimeString(): String = format(DateTimeHelper.shortDateTimeFormatter)

/** 월일: "12월 14일" */
fun LocalDateTime.toMonthDayString(): String = format(DateTimeHelper.monthDayFormatter)

/** 월/일 간단: "12/14" */
fun LocalDateTime.toShortDateString(): String = format(DateTimeHelper.shortDateFormatter)

/** 월일 요일 시분: "12월 14일 (토) 14:30" */
fun LocalDateTime.toFullDisplayString(): String = format(DateTimeHelper.fullDisplayFormatter)

// ===== LocalDate 확장 함수 =====

/** 월일: "12월 14일" */
fun LocalDate.toMonthDayString(): String = format(DateTimeHelper.monthDayFormatter)

/** 월/일 간단: "12/14" */
fun LocalDate.toShortDateString(): String = format(DateTimeHelper.shortDateFormatter)

/** 요일만: "토" */
fun LocalDate.toDayOfWeekString(): String = format(DateTimeHelper.dayOfWeekFormatter)