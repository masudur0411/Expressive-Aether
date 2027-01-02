plugins {
    id("com.android.library")
    id("org.jetbrains.kotlin.multiplatform")
    id("org.jetbrains.kotlin.plugin.compose")
}

android {
    namespace = "ui.masud"
    compileSdk = 36

    defaultConfig {
        minSdk = 23
        consumerProguardFiles("consumer-rules.pro")
    }

    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_17
        targetCompatibility = JavaVersion.VERSION_17
    }
    buildFeatures {
        compose = true
    }
}

kotlin {
    androidTarget {
        compilerOptions.jvmTarget.set(org.jetbrains.kotlin.gradle.dsl.JvmTarget.JVM_17)
    }

    sourceSets {
        commonMain.dependencies {
            api(project.dependencies.platform("androidx.compose:compose-bom:2026.02.00"))
            api("androidx.compose.runtime:runtime")
            api("androidx.compose.ui:ui")
            api("androidx.compose.ui:ui-graphics")
            api("androidx.compose.foundation:foundation")
            api("androidx.compose.animation:animation")
            api("org.jetbrains.kotlinx:kotlinx-collections-immutable:0.5.2")
            api("io.github.kyant0:capsule:2.1.3")
            implementation("io.github.kyant0:backdrop:1.0.6")
            implementation("androidx.graphics:graphics-shapes:1.1.0")
            implementation("com.materialkolor:material-color-utilities:4.1.1")
            implementation("androidx.collection:collection:1.5.0")
            implementation("androidx.annotation:annotation:1.9.1")
        }
        androidMain.dependencies {
            implementation("androidx.activity:activity-compose:1.10.1")
            implementation("androidx.core:core-ktx:1.16.0")
            implementation("androidx.lifecycle:lifecycle-runtime-ktx:2.9.0")
        }
    }
}
