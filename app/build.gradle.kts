plugins {
    alias(libs.plugins.android.application)
}

android {
    namespace = "com.example.translationpractice"
    compileSdk {
        version = release(37)
    }

    defaultConfig {
        applicationId = "com.example.translationpractice"
        minSdk = 24
        targetSdk = 37
        versionCode = 10
        versionName = "1.2.5"

        testInstrumentationRunner = "androidx.test.runner.AndroidJUnitRunner"
    }

    buildTypes {
        release {
            // 使用本地调试密钥签名，方便直接安装和覆盖已有调试版本；
            // 如需上架应用商店，请改为独立的发布密钥。
            signingConfig = signingConfigs.getByName("debug")
            // 保持发布版不做 R8 优化：optimization 作用域包含 androidx/kotlin 时，
            // 存在类被移出包且父类变为包内可见的问题（启动时 ProcessLifecycleInitializer
            // 抛 IllegalAccessError），v1.0 的发布包因此无法启动。
        }
    }
    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_11
        targetCompatibility = JavaVersion.VERSION_11
    }
}

dependencies {
    implementation(libs.androidx.appcompat)
    implementation(libs.androidx.core.ktx)
    implementation(libs.material)
    implementation(libs.nanohttpd)
    testImplementation(libs.junit)
    androidTestImplementation(libs.androidx.espresso.core)
    androidTestImplementation(libs.androidx.junit)
}