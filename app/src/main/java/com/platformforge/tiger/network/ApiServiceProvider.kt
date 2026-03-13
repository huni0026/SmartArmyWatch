package com.platformforge.tiger.network

import com.platformforge.tiger.service.*

/**
 * API 서비스들을 중앙에서 관리하는 Provider
 * 모든 API 서비스는 RetrofitClient를 통해 생성되며
 * AuthInterceptor를 통해 자동으로 accessToken이 헤더에 추가됨
 */
object ApiServiceProvider {

    val authService: AuthApiService by lazy {
        RetrofitClient.createService(AuthApiService::class.java)
    }

    val healthService: HealthApiService by lazy {
        RetrofitClient.createService(HealthApiService::class.java)
    }

    // Retrofit 기반 인터페이스들 (낮은 수준 - 직접 사용하지 않는 것을 권장)
    val loginRetrofitService: LoginRetrofitService by lazy {
        RetrofitClient.createService(LoginRetrofitService::class.java)
    }

    val interviewRetrofitService: InterviewRetrofitService by lazy {
        RetrofitClient.createService(InterviewRetrofitService::class.java)
    }

    val religionRetrofitService: ReligionRetrofitService by lazy {
        RetrofitClient.createService(ReligionRetrofitService::class.java)
    }

    val clinicRetrofitService: ClinicRetrofitService by lazy {
        RetrofitClient.createService(ClinicRetrofitService::class.java)
    }

    val workRetrofitService: WorkRetrofitService by lazy {
        RetrofitClient.createService(WorkRetrofitService::class.java)
    }

    // 새로운 Retrofit 기반 서비스들 (권장 - 자동으로 토큰 추가됨)
    val loginService: LoginService by lazy {
        LoginService()
    }

    val interviewService: InterviewService by lazy {
        InterviewService()
    }

    val religionService: ReligionService by lazy {
        ReligionService()
    }

    val clinicService: ClinicService by lazy {
        ClinicService()
    }

    val workService: WorkService by lazy {
        WorkService()
    }

    // 메신저 서비스 (별도 서버 사용)
    val messengerService: MessengerService by lazy {
        MessengerService()
    }

    // 교육 훈련 서비스
    val trainingEvaluationService: TrainingEvaluationApiService by lazy {
        TrainingEvaluationApiService()
    }
}