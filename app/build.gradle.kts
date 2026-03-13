plugins {
    alias(libs.plugins.android.application)
    alias(libs.plugins.kotlin.android)
    alias(libs.plugins.kotlin.compose)
}

android {
    namespace = "com.platformforge.tiger"
    compileSdk = 36

    defaultConfig {
        applicationId = "com.platformforge.tiger"
        minSdk = 30
        targetSdk = 36
        versionCode = 1
        versionName = "0.2.1-1223:01"

    }

    buildTypes {
        debug {
            // 개발 환경 (앤팅)
            buildConfigField("String", "MQTT_BROKER_URL", "\"tcp://106.241.31.17:21883\"")
            buildConfigField("String", "API_BASE_URL", "\"http://106.241.31.17:20081\"")
            buildConfigField("String", "MESSENGER_API_URL", "\"http://106.241.31.17:20082\"")
            buildConfigField("String", "WEBSOCKET_BASE_URL", "\"ws://106.241.31.17:20082\"")
        }
        release {

            buildConfigField("String", "MQTT_BROKER_URL", "\"tcp://106.241.31.17:21883\"")
            buildConfigField("String", "API_BASE_URL", "\"http://106.241.31.17:20081\"")
            buildConfigField("String", "MESSENGER_API_URL", "\"http://106.241.31.17:20082\"")
            buildConfigField("String", "WEBSOCKET_BASE_URL", "\"ws://106.241.31.17:20082\"")

//            buildConfigField("String", "MQTT_BROKER_URL", "\"tcp://106.241.31.17:21883\"")
//            buildConfigField("String", "API_BASE_URL", "\"http://106.241.31.17:20081\"")
//            buildConfigField("String", "MESSENGER_API_URL", "\"http://106.241.31.17:60082\"")
//            buildConfigField("String", "WEBSOCKET_BASE_URL", "\"ws://106.241.31.17:60082\"")
            // 프로덕션 환경 (논산)
//            buildConfigField("String", "MQTT_BROKER_URL", "\"tcp://172.16.1.47:1883\"")
//            buildConfigField("String", "API_BASE_URL", "\"http://172.16.1.47:8081\"")
//            buildConfigField("String", "MESSENGER_API_URL", "\"http://172.16.1.47:55000\"")
//            buildConfigField("String", "WEBSOCKET_BASE_URL", "\"ws://172.16.1.47:55000\"")
            isMinifyEnabled = false
            proguardFiles(
                getDefaultProguardFile("proguard-android-optimize.txt"),
                "proguard-rules.pro"
            )
        }
    }
    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_11
        targetCompatibility = JavaVersion.VERSION_11
    }
    kotlinOptions {
        jvmTarget = "11"
    }
    useLibrary("wear-sdk")
    buildFeatures {
        buildConfig = true
        compose = true
    }
}

dependencies {

    implementation(libs.play.services.wearable)
    implementation(platform(libs.compose.bom))
//    implementation(libs.ui)
    implementation(libs.ui.graphics)
//    implementation(libs.ui.tooling.preview)
    //implementation(libs.compose.material)
    //implementation(libs.compose.foundation)
    //implementation(libs.compose.navigation)
    //implementation(libs.tiles.tooling.preview)
    implementation(libs.wear.tooling.preview)
    implementation(libs.activity.compose)
    implementation(libs.core.splashscreen)
    implementation(libs.tiles)
    implementation(libs.tiles.material)

    implementation(libs.horologist.compose.tools)
    implementation(libs.horologist.tiles)
    implementation(libs.watchface.complications.data.source.ktx)
    implementation(libs.androidx.tiles.tooling.preview)
    implementation(libs.androidx.material3.android)
    androidTestImplementation(platform(libs.compose.bom))
    androidTestImplementation(libs.ui.test.junit4)
    debugImplementation(libs.ui.tooling)
    debugImplementation(libs.ui.test.manifest)
    debugImplementation(libs.tiles.tooling)

    implementation("androidx.wear:wear-input:1.2.0")
    implementation("androidx.wear.compose:compose-material3:1.5.0")
    implementation("androidx.wear.compose:compose-foundation:1.5.0")
    implementation("androidx.wear.compose:compose-navigation:1.5.0")
    implementation("androidx.wear.compose:compose-ui-tooling:1.5.0")
    implementation("androidx.compose.material:material-icons-core")
    implementation("androidx.compose.material:material-icons-extended")
    implementation("androidx.compose.ui:ui:1.9.0") // 최신 안정화 버전 사용을 권장
    implementation("androidx.compose.ui:ui-tooling-preview") // 미리보기 기능을 위해
    implementation("androidx.compose.runtime:runtime") // Compose 런타임
    implementation("androidx.wear.compose:compose-material-core:1.4.1")

    // Retrofit for API calls
    implementation("com.squareup.retrofit2:retrofit:2.9.0")
    implementation("com.squareup.retrofit2:converter-gson:2.9.0")

    // OkHttp for interceptors
    implementation("com.squareup.okhttp3:okhttp:4.11.0")
    implementation("com.squareup.okhttp3:logging-interceptor:4.11.0")

    // Security for encrypted preferences
    implementation("androidx.security:security-crypto:1.1.0-alpha06")

    // Coroutines for async operations
    implementation("org.jetbrains.kotlinx:kotlinx-coroutines-android:1.7.3")

    // Lifecycle components for app lifecycle tracking
    implementation("androidx.lifecycle:lifecycle-process:2.6.2")
    implementation("androidx.lifecycle:lifecycle-runtime-ktx:2.6.2")

    // MQTT 라이브러리
    implementation("org.eclipse.paho:org.eclipse.paho.client.mqttv3:1.2.5")
    implementation("org.eclipse.paho:org.eclipse.paho.android.service:1.1.1")

    // JSON 처리를 위한 Gson
    implementation("com.google.code.gson:gson:2.10.1")

    // DataStore
    implementation("androidx.datastore:datastore-preferences:1.0.0")
    implementation("androidx.datastore:datastore-preferences-core:1.0.0")

    // KCMVP 구간 암호화 라이브러리 (libs 폴더)
    implementation(fileTree(mapOf("dir" to "libs", "include" to listOf("*.jar", "*.aar"))))
}