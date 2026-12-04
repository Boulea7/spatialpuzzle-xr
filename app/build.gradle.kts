plugins {
    alias(libs.plugins.android.application)
    alias(libs.plugins.kotlin.android)
    alias(libs.plugins.compose.compiler)
}

android {
    namespace = "io.github.boulea7.spatialpuzzle"
    compileSdk = 35

    defaultConfig {
        applicationId = "io.github.boulea7.spatialpuzzle"
        // SPEC §8.2 / §7.4: 32 is the team-verified floor for PICO Spatial SDK
        // 6.3.x (same BOM as the cloud-proven sibling apps focusspace/wordspace).
        minSdk = 32
        targetSdk = 35
        versionCode = 1
        versionName = "0.1.0"

        ndk { abiFilters.add("arm64-v8a") }
        androidResources { noCompress += listOf(".ogg", ".wav") }
    }

    buildTypes {
        debug {
            isMinifyEnabled = false
        }
        release {
            isMinifyEnabled = false
            // Vibe Lab signs every release APK with the platform key in the cloud.
            // By default (CI / cloud / plain `./gradlew assembleRelease`) NO signing
            // config is attached, so AGP emits app-release-unsigned.apk and the build
            // never needs a keystore or any secret.
            //
            // Local headset testing only:
            //   ./gradlew assembleRelease -Pvibelab.localDebugSigning=true
            // This signs the release variant with the auto-generated Android debug
            // keystore (signingConfigs.debug), producing app-release.apk that can be
            // `adb install`-ed on a headset. The flag defaults OFF and is never set
            // by .github/workflows/ci.yml or the Vibe Lab cloud build.
            if ((project.findProperty("vibelab.localDebugSigning") as? String)?.toBoolean() == true) {
                signingConfig = signingConfigs.getByName("debug")
            }
        }
    }

    // Keep native arm64-v8a .so libraries uncompressed and 16 KB ELF page-aligned
    // (Android 16 / PICO Space Pro / Vibe Lab starter checker enforces p_align >= 0x4000).
    packaging {
        jniLibs {
            useLegacyPackaging = false
        }
        resources {
            excludes += "/META-INF/{AL2.0,LGPL2.1}"
        }
    }

    compileOptions {
        // Cloud builds run JDK 17; bytecode targets stay at 11, the team-verified
        // safe baseline for the PICO Spatial Compose stack.
        sourceCompatibility = JavaVersion.VERSION_11
        targetCompatibility = JavaVersion.VERSION_11
    }
    kotlinOptions {
        jvmTarget = "11"
    }
    buildFeatures {
        compose = true
    }

    lint {
        abortOnError = false
        checkReleaseBuilds = false
    }

    testOptions {
        unitTests {
            // Core domain tests run on the JVM; the real org.json artifact is
            // added as testImplementation so Android's stub org.json does not throw.
            isReturnDefaultValues = true
            // Robolectric screenshot tests need the merged manifest/resources and
            // the real Android asset pipeline on the unit-test classpath.
            isIncludeAndroidResources = true
        }
    }
}

dependencies {
    implementation(libs.androidx.core.ktx)
    implementation(libs.androidx.annotation)
    implementation(libs.androidx.appcompat)
    // WP8: Compose BackHandler (overlay-priority back in gallery/settings/onboarding).
    implementation(libs.androidx.activity.compose)
    // EXIF orientation for the Photo Picker / SAF image pipeline (WP4). 1.3.6 is
    // the version present in the offline Gradle cache; 1.3.7 is verified online
    // before the WP4 package if needed (SPEC §8.2).
    implementation(libs.androidx.exifinterface)
    implementation(platform(libs.spatial.bom))
    implementation(libs.spatial.core)
    implementation(libs.spatial.foundation)
    implementation(libs.spatial.ui.platform)
    implementation(libs.spatial.ui.foundation)
    implementation(libs.spatial.ui.design)
    implementation(libs.spatial.ui.sense)
    implementation(libs.spatial.ui.tracking)

    // Pure-Kotlin domain unit tests (junit + real org.json).
    testImplementation(libs.junit)
    testImplementation(libs.org.json)

    // JVM Compose screenshot pipeline for the real skeleton screens
    // (app/src/test/kotlin/.../screenshot/SkeletonScreenScreenshotTest.kt).
    // Roborazzi hosts the real Compose content in a Robolectric runner and
    // writes PNGs; nothing here is packaged into the APK.
    testImplementation(libs.roborazzi)
    testImplementation(libs.roborazzi.compose)
    testImplementation(libs.robolectric)
    testImplementation(libs.androidx.test.core)
}

// Directory the screenshot tests write real-*.png into. The recordStoreScreens
// task points it at store/screens (committed store assets); plain
// testDebugUnitTest runs keep the default under app/build/store-screens so the
// normal unit-test task never mutates tracked store images.
val storeScreensDir: String =
    (project.findProperty("storeScreensDir")?.toString()
        ?: layout.buildDirectory.dir("store-screens").get().asFile.absolutePath)

tasks.withType<Test>().configureEach {
    // Robolectric's interceptors reflect on JDK internals (FileDescriptor etc.)
    // when running on JDK 21; open the modules they touch.
    jvmArgs(
        "--add-opens=java.base/java.io=ALL-UNNAMED",
        "--add-opens=java.base/java.lang=ALL-UNNAMED",
        "--add-opens=java.base/java.util=ALL-UNNAMED",
    )
    // Roborazzi only rasterizes when the task type is Record/Verify; without
    // the Roborazzi Gradle plugin these properties are not set and
    // captureRoboImage() silently no-ops. The screenshot tests always capture
    // (their assertions fail if no PNG is produced).
    systemProperty("roborazzi.test.record", "true")
    if (name == "testDebugUnitTest") {
        systemProperty("store.screens.dir", storeScreensDir)
    }
}

// Convenience entry point: render only the Roborazzi skeleton-screen tests and
// write the PNGs straight into store/screens/. Usage:
//   JAVA_HOME=... ANDROID_HOME=... ./gradlew :app:recordStoreScreens
tasks.register<Test>("recordStoreScreens") {
    group = "store"
    description = "Render the real SpatialPuzzle W1/W2 skeleton Compose screens on the JVM into store/screens/real-*.png."
    val unitTest = tasks.named("testDebugUnitTest").get() as Test
    testClassesDirs = unitTest.testClassesDirs
    classpath = unitTest.classpath
    workingDir = project.projectDir
    useJUnit()
    filter {
        includeTestsMatching("io.github.boulea7.spatialpuzzle.screenshot.*")
    }
    systemProperty("store.screens.dir", rootProject.file("store/screens").absolutePath)
    jvmArgs("-Xmx2048m", "-Dfile.encoding=UTF-8")
    testLogging {
        events(org.gradle.api.tasks.testing.logging.TestLogEvent.PASSED,
            org.gradle.api.tasks.testing.logging.TestLogEvent.FAILED,
            org.gradle.api.tasks.testing.logging.TestLogEvent.SKIPPED)
        showStandardStreams = true
    }
}

// Required by PICO Spatial BOM so upstream Compose UI artifacts do not collide with Spatial UI.
configurations.all {
    resolutionStrategy {
        exclude("androidx.compose.ui", "ui")
        exclude("androidx.compose.ui", "ui-graphics")
        exclude("androidx.compose.ui", "ui-text")
        exclude("androidx.compose.foundation", "foundation")
    }
}

// WP7/WP8 真实对局台 / 图库 / 设置 / 引导截图：渲染 PuzzleDesk 等真实 Compose
// 树并把 real-*.png 直接写入 store/screens/（商店素材管线取帧源）。
// 用法：
//   JAVA_HOME=... ANDROID_HOME=... ./gradlew --offline :app:recordPuzzleScreens
tasks.register<Test>("recordPuzzleScreens") {
    group = "store"
    description = "Render the real Puzzle desk/crop/complete (and WP8 gallery/settings/onboarding/capsule) screens into store/screens/real-*.png."
    val unitTest = tasks.named("testDebugUnitTest").get() as Test
    testClassesDirs = unitTest.testClassesDirs
    classpath = unitTest.classpath
    workingDir = project.projectDir
    useJUnit()
    filter {
        includeTestsMatching("io.github.boulea7.spatialpuzzle.screenshot.*")
    }
    systemProperty("store.screens.dir", rootProject.file("store/screens").absolutePath)
    jvmArgs("-Xmx2048m", "-Dfile.encoding=UTF-8")
    testLogging {
        events(org.gradle.api.tasks.testing.logging.TestLogEvent.PASSED,
            org.gradle.api.tasks.testing.logging.TestLogEvent.FAILED,
            org.gradle.api.tasks.testing.logging.TestLogEvent.SKIPPED)
        showStandardStreams = true
    }
}
