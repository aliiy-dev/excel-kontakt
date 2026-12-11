plugins {
    alias(libs.plugins.android.application)
    alias(libs.plugins.kotlin.android)
    alias(libs.plugins.kotlin.compose)
}

android {
    namespace = "uz.excelkontakt.app"
    compileSdk = 35

    defaultConfig {
        applicationId = "uz.excelkontakt.app"
        minSdk = 24
        targetSdk = 35
        versionCode = 3
        versionName = "1.2"
    }

    buildTypes {
        release {
            isMinifyEnabled = false
            proguardFiles(getDefaultProguardFile("proguard-android-optimize.txt"), "proguard-rules.pro")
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
        // Ilovada versiyani ko'rsatish uchun - qaysi APK o'rnatilganini bilish oson bo'lsin
        buildConfig = true
    }

    packaging {
        resources {
            excludes += "/META-INF/{AL2.0,LGPL2.1}"
        }
    }
}

/**
 * APK'ni loyiha ildiziga VERSIYALI nom bilan nusxalaydi:
 * `Excel-Kontakt-v1.2.apk`
 *
 * Nega kerak: Telegram va telefon fayl menejerlari faylni NOMI bo'yicha eslab qoladi.
 * Nomi bir xil bo'lsa, yangi APK yuborilganda ham eskisi ochilib, eski ilova
 * o'rnatilaveradi. Versiya nomga yozilsa - bunday adashish bo'lmaydi.
 *
 * Ishlatish: gradlew deliverApk
 */
tasks.register<Copy>("deliverApk") {
    dependsOn("assembleDebug")
    // Loyiha ildizida Gradle o'qiy olmaydigan fayllar bor (.gradle, band APK) -
    // bu vazifa uchun holat kuzatuvi kerak emas.
    doNotTrackState("faqat tayyor APK'ni nusxalaydi")
    from(layout.buildDirectory.file("outputs/apk/debug/app-debug.apk"))
    into(rootProject.layout.projectDirectory.dir("apk"))
    rename { "Excel-Kontakt-v${android.defaultConfig.versionName}.apk" }
}

dependencies {
    implementation(libs.androidx.core.ktx)
    implementation(libs.androidx.lifecycle.runtime.ktx)
    implementation(libs.androidx.lifecycle.viewmodel.compose)
    implementation(libs.androidx.lifecycle.viewmodel.ktx)
    implementation(libs.androidx.lifecycle.runtime.compose)
    implementation(libs.androidx.activity.compose)

    implementation(platform(libs.androidx.compose.bom))
    implementation(libs.androidx.ui)
    implementation(libs.androidx.ui.graphics)
    implementation(libs.androidx.ui.tooling.preview)
    implementation(libs.androidx.material3)
    implementation(libs.androidx.material.icons.extended)
    debugImplementation(libs.androidx.ui.tooling)

    testImplementation(libs.junit)
}
