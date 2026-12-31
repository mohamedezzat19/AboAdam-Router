plugins {
    id("com.android.application")
    id("org.jetbrains.kotlin.android")
    id("org.jetbrains.kotlin.plugin.compose")
}
android {
    namespace = "com.aboadam.router"
    compileSdk = 35
    defaultConfig {
        applicationId = "com.aboadam.router"
        minSdk = 26
        targetSdk = 35
        // Preserve the existing installed baseline (22) and keep every CI build monotonic.
        val ciRun = (System.getenv("GITHUB_RUN_NUMBER") ?: "0").toInt()
        versionCode = 23 + ciRun
        versionName = "1.0.25"
    }
    signingConfigs {
        create("release") {
            val keyPath = System.getenv("KEYSTORE_PATH")
            if (!keyPath.isNullOrBlank()) {
                storeFile = file(keyPath)
                storePassword = System.getenv("KEYSTORE_PASSWORD")
                keyAlias = System.getenv("KEY_ALIAS")
                keyPassword = System.getenv("KEY_PASSWORD")
            }
        }
    }
    buildTypes {
        getByName("release") {
            signingConfig = signingConfigs.getByName("release")
            isMinifyEnabled = false
        }
    }
    buildFeatures { compose = true }
    sourceSets["main"].res.srcDir(layout.buildDirectory.dir("generated/launcherIcon/res"))
    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_17
        targetCompatibility = JavaVersion.VERSION_17
    }
    kotlinOptions { jvmTarget = "17" }
}
val prepareLauncherIcon by tasks.registering(Copy::class) {
    from(rootProject.file("assets/app-icon/abo-adam-router-icon.png"))
    into(layout.buildDirectory.dir("generated/launcherIcon/res/mipmap-xxxhdpi"))
    rename { "ic_launcher.png" }
}
tasks.named("preBuild").configure { dependsOn(prepareLauncherIcon) }

dependencies {
    val composeBom = platform("androidx.compose:compose-bom:2024.12.01")
    implementation(composeBom)
    androidTestImplementation(composeBom)
    implementation("androidx.activity:activity-compose:1.10.0")
    implementation("androidx.core:core-ktx:1.15.0")
    implementation("androidx.compose.ui:ui")
    implementation("androidx.compose.ui:ui-tooling-preview")
    implementation("androidx.compose.material3:material3")
    implementation("androidx.compose.material:material-icons-extended")
    implementation("androidx.lifecycle:lifecycle-runtime-ktx:2.8.7")
    implementation("androidx.work:work-runtime-ktx:2.10.0")
    implementation("org.jetbrains.kotlinx:kotlinx-coroutines-android:1.9.0")
    debugImplementation("androidx.compose.ui:ui-tooling")\n    testImplementation("junit:junit:4.13.2")
}
