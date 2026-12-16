import java.util.Properties

plugins {
    id("com.android.application")
    id("org.jetbrains.kotlin.android")
    id("org.jetbrains.kotlin.plugin.compose")
}

// Значения Supabase читаются из local.properties (файл в .gitignore),
// из gradle.properties или из -PSUPABASE_URL=... / -PSUPABASE_ANON_KEY=...
// Пустые значения = локальный режим: приложение собирается и работает без сервера.
val localProperties = Properties().apply {
    val file = rootProject.file("local.properties")
    if (file.exists()) {
        file.inputStream().use { load(it) }
    }
}

fun secret(name: String): String {
    val fromLocal = localProperties.getProperty(name)?.trim()?.takeIf { it.isNotEmpty() }
    val fromProject = project.findProperty(name)?.toString()?.trim()?.takeIf { it.isNotEmpty() }
    return (fromLocal ?: fromProject ?: "")
        .replace("\\", "\\\\")
        .replace("\"", "\\\"")
}

android {
    namespace = "com.ghastlystore.app"
    compileSdk = 35

    defaultConfig {
        applicationId = "com.ghastlystore.app"
        minSdk = 26
        targetSdk = 35
        versionCode = 17
        versionName = "1.0.0"

        buildConfigField("String", "SUPABASE_URL", "\"${secret("SUPABASE_URL")}\"")
        buildConfigField("String", "SUPABASE_ANON_KEY", "\"${secret("SUPABASE_ANON_KEY")}\"")
    }

    buildTypes {
        // Debug остаётся неминифицированным: сборка быстрее, стектрейсы читаемые.
        getByName("debug") {
            isMinifyEnabled = false
        }
        release {
            // R8 в release: меньше методов и ресурсов — ART дольше держит
            // JIT-прогрев и не роняет кадры на первом прокруте.
            isMinifyEnabled = true
            isShrinkResources = true
            proguardFiles(
                getDefaultProguardFile("proguard-android-optimize.txt"),
                "proguard-rules.pro"
            )
        }
    }

    // Стабильный debug-ключ в репозитории: иначе GitHub Actions каждый раз
    // подписывает APK новым случайным ключом, и Android отказывается
    // устанавливать обновление поверх старой версии («Приложение не установлено»).
    signingConfigs {
        create("ghastlyDebug") {
            storeFile = rootProject.file("keystore/ghastly-debug.p12")
            storePassword = "ghastlystore"
            keyAlias = "ghastlydebug"
            keyPassword = "ghastlystore"
            storeType = "PKCS12"
        }
    }

    buildTypes {
        getByName("debug") {
            signingConfig = signingConfigs.getByName("ghastlyDebug")
        }
    }

    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_17
        targetCompatibility = JavaVersion.VERSION_17
    }

    kotlinOptions {
        jvmTarget = "17"
    }

    buildFeatures {
        compose = true
        buildConfig = true
    }

    packaging {
        resources {
            excludes += "/META-INF/{AL2.0,LGPL2.1}"
        }
    }
}

dependencies {
    implementation("androidx.core:core-ktx:1.13.1")
    implementation("androidx.activity:activity-compose:1.9.2")

    implementation(platform("androidx.compose:compose-bom:2024.09.03"))
    implementation("androidx.compose.ui:ui")
    implementation("androidx.compose.ui:ui-graphics")
    implementation("androidx.compose.ui:ui-tooling-preview")
    implementation("androidx.compose.foundation:foundation")

    implementation("androidx.compose.material3:material3")
    implementation("androidx.compose.material:material-icons-extended")

    implementation("io.coil-kt:coil-compose:2.7.0")
    implementation("io.coil-kt:coil:2.7.0")

    // Встроенный видеоплеер для постов и новостей.
    implementation("androidx.media3:media3-exoplayer:1.4.1")
    implementation("androidx.media3:media3-ui:1.4.1")

    // Корутины для сетевых запросов на Dispatchers.IO (без тяжёлых SDK).
    implementation("org.jetbrains.kotlinx:kotlinx-coroutines-android:1.8.1")

    debugImplementation("androidx.compose.ui:ui-tooling")
}
