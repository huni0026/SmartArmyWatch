package com.platformforge.tiger.network

import com.google.gson.Gson
import com.google.gson.GsonBuilder
import com.platformforge.tiger.network.encryption.EncryptionInterceptor
import com.platformforge.tiger.service.AuthApiService
import com.platformforge.tiger.utils.MqttConstants
import okhttp3.Cookie
import okhttp3.CookieJar
import okhttp3.HttpUrl
import okhttp3.OkHttpClient
import okhttp3.logging.HttpLoggingInterceptor
import retrofit2.Retrofit
import retrofit2.converter.gson.GsonConverterFactory
import java.util.concurrent.TimeUnit

object RetrofitClient {
    private val gson: Gson = GsonBuilder()
        .setDateFormat("yyyy-MM-dd'T'HH:mm:ss")
        .create()

    private val loggingInterceptor = HttpLoggingInterceptor().apply {
        level = HttpLoggingInterceptor.Level.BODY
    }

    // 세션 유지를 위한 CookieJar (sid 유효성 유지)
    private val cookieJar = object : CookieJar {
        private val cookieStore = mutableMapOf<String, List<Cookie>>()

        override fun saveFromResponse(url: HttpUrl, cookies: List<Cookie>) {
            cookieStore[url.host] = cookies
        }

        override fun loadForRequest(url: HttpUrl): List<Cookie> {
            return cookieStore[url.host] ?: emptyList()
        }
    }

    private val okHttpClient: OkHttpClient = OkHttpClient.Builder()
        // 인터셉터 순서: 암호화 → 인증 → 로깅
        .addInterceptor(EncryptionInterceptor())  // 1. 구간 암호화/복호화
        .addInterceptor(AuthInterceptor())         // 2. 인증 토큰 추가
        .addInterceptor(loggingInterceptor)        // 3. 로깅 (디버그용)
        .authenticator(TokenAuthenticator())       // 401 응답 시 자동 토큰 갱신
        .cookieJar(cookieJar)                      // 세션 쿠키 유지
        .connectTimeout(ApiConstants.Timeout.CONNECT, TimeUnit.MILLISECONDS)
        .readTimeout(ApiConstants.Timeout.READ, TimeUnit.MILLISECONDS)
        .writeTimeout(ApiConstants.Timeout.WRITE, TimeUnit.MILLISECONDS)
        .build()

    private val retrofit: Retrofit = Retrofit.Builder()
        .baseUrl(ApiConstants.BaseUrl.MAIN_API_BASE)
        .client(okHttpClient)
        .addConverterFactory(GsonConverterFactory.create(gson))
        .build()

    // 암호화 없는 OkHttpClient (암호화 파라미터 획득용)
    private val plainOkHttpClient: OkHttpClient = OkHttpClient.Builder()
        .addInterceptor(loggingInterceptor)
        .cookieJar(cookieJar)
        .connectTimeout(ApiConstants.Timeout.CONNECT, TimeUnit.MILLISECONDS)
        .readTimeout(ApiConstants.Timeout.READ, TimeUnit.MILLISECONDS)
        .build()

    private val plainRetrofit: Retrofit = Retrofit.Builder()
        .baseUrl(ApiConstants.BaseUrl.MAIN_API_BASE)
        .client(plainOkHttpClient)
        .addConverterFactory(GsonConverterFactory.create(gson))
        .build()

    fun <T> createService(serviceClass: Class<T>): T {
        return retrofit.create(serviceClass)
    }

    /**
     * 암호화 없는 서비스 생성 (암호화 파라미터 획득용)
     */
    fun <T> createPlainService(serviceClass: Class<T>): T {
        return plainRetrofit.create(serviceClass)
    }

    /**
     * Interceptor가 없는 AuthApiService 생성
     * TokenAuthenticator와 AuthInterceptor에서 토큰 갱신 시 사용
     * (무한 루프 방지를 위해 Interceptor를 거치지 않음)
     */
    fun createAuthServiceWithoutInterceptor(): AuthApiService {
        val retrofit = Retrofit.Builder()
            .baseUrl(MqttConstants.Server.API_BASE_URL)
            .addConverterFactory(GsonConverterFactory.create())
            .build()
        return retrofit.create(AuthApiService::class.java)
    }
}