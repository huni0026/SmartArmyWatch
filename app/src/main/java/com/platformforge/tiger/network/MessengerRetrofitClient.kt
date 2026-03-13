package com.platformforge.tiger.network

import com.google.gson.Gson
import com.google.gson.GsonBuilder
import com.platformforge.tiger.network.encryption.EncryptionInterceptor
import okhttp3.Cookie
import okhttp3.CookieJar
import okhttp3.HttpUrl
import okhttp3.OkHttpClient
import okhttp3.logging.HttpLoggingInterceptor
import retrofit2.Retrofit
import retrofit2.converter.gson.GsonConverterFactory
import java.util.concurrent.TimeUnit

/**
 * 메신저 서비스 전용 Retrofit 클라이언트
 *
 * 메신저 API는 별도의 서버를 사용하므로 독립적인 Retrofit 인스턴스를 생성
 */
object MessengerRetrofitClient {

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

    private val okHttpClient: OkHttpClient by lazy {
        OkHttpClient.Builder()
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
    }

    private val retrofit: Retrofit by lazy {
        Retrofit.Builder()
            .baseUrl(ApiConstants.BaseUrl.MESSENGER_API)
            .client(okHttpClient)
            .addConverterFactory(GsonConverterFactory.create(gson))
            .build()
    }

    fun <T> createService(serviceClass: Class<T>): T {
        return retrofit.create(serviceClass)
    }
}