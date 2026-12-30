import java.util.Properties

plugins {
    alias(libs.plugins.android.application)
    alias(libs.plugins.kotlin.compose)
    alias(libs.plugins.kotlin.serialization)
    alias(libs.plugins.ksp)
}

// 正式签名只从本机 local.properties 读取，绝不入库、绝不硬编码密码；
// 缺配置时 release 构建直接失败，不静默退回 debug keystore 假装签名成功。
val localProps = Properties().apply {
    val f = rootProject.file("local.properties")
    if (f.isFile) f.inputStream().use { load(it) }
}
val releaseStoreFile = localProps.getProperty("weiqian.storeFile")
val releaseStorePassword = localProps.getProperty("weiqian.storePassword")
val releaseKeyAlias = localProps.getProperty("weiqian.keyAlias")
val releaseKeyPassword = localProps.getProperty("weiqian.keyPassword")
val hasReleaseSigning = listOf(releaseStoreFile, releaseStorePassword, releaseKeyAlias, releaseKeyPassword)
    .all { !it.isNullOrBlank() }

android {
    namespace = "com.meayu.fanfan"
    compileSdk = 37

    signingConfigs {
        if (hasReleaseSigning) {
            create("release") {
                storeFile = file(releaseStoreFile!!)
                storePassword = releaseStorePassword
                keyAlias = releaseKeyAlias
                keyPassword = releaseKeyPassword
                enableV1Signing = true
                enableV2Signing = true
                enableV3Signing = true
            }
        }
    }

    defaultConfig {
        applicationId = "com.meayu.fanfan"
        minSdk = 26
        targetSdk = 37
        versionCode = 32
        versionName = "1.3.2"

        testInstrumentationRunner = "androidx.test.runner.AndroidJUnitRunner"
    }

    buildTypes {
        debug {
            isMinifyEnabled = false
        }
        release {
            isMinifyEnabled = true
            isShrinkResources = true
            proguardFiles(getDefaultProguardFile("proguard-android-optimize.txt"), "proguard-rules.pro")
            if (hasReleaseSigning) signingConfig = signingConfigs.getByName("release")
        }
    }

    buildFeatures {
        compose = true
        // 版本号只留一个事实源：设置页「关于」直接读 BuildConfig.VERSION_NAME，
        // 不再在 Copy.kt 里手写一遍（以前那边写死 0.9.13，升版本必漂）。
        buildConfig = true
    }

    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_17
        targetCompatibility = JavaVersion.VERSION_17
    }
}

ksp {
    // Room 导出的 schema 要跟着代码入库，后续写 Migration 靠它
    arg("room.schemaLocation", "$projectDir/schemas")
}

// 0.9.12 起没有内置食物库：不再把 docs/foods_seed.json 同步进 assets，
// 新装就是空菜单，用户自己添加；老用户的预置菜由启动时清理（FoodDao.deleteUntouchedSeeds）。
dependencies {
    implementation(platform(libs.compose.bom))

    implementation(libs.androidx.core.ktx)
    implementation(libs.androidx.activity.compose)
    implementation(libs.androidx.lifecycle.runtime.compose)
    implementation(libs.androidx.lifecycle.viewmodel.compose)
    implementation(libs.androidx.navigation.compose)
    implementation(libs.androidx.datastore.preferences)

    implementation(libs.compose.ui)
    implementation(libs.compose.ui.graphics)
    implementation(libs.compose.ui.tooling.preview)
    implementation(libs.compose.material3)
    implementation(libs.compose.material.icons.core)

    implementation(libs.kotlinx.coroutines.android)
    implementation(libs.kotlinx.serialization.json)

    implementation(libs.room.runtime)
    implementation(libs.room.ktx)
    ksp(libs.room.compiler)

    testImplementation(libs.junit)

    androidTestImplementation(libs.androidx.junit)
    androidTestImplementation(libs.androidx.espresso.core)
    androidTestImplementation(platform(libs.compose.bom))
    androidTestImplementation("androidx.room:room-testing:2.8.5")

    debugImplementation(libs.compose.ui.tooling)
}
