import com.diffplug.spotless.LineEnding
import java.util.Properties

plugins {
    alias(libs.plugins.android.application)
    alias(libs.plugins.kotlin.android)
    alias(libs.plugins.kotlin.compose)
    alias(libs.plugins.kotlin.serialization)
    alias(libs.plugins.ksp)
    alias(libs.plugins.detekt)
    alias(libs.plugins.spotless)
}

val requestedTasks = gradle.startParameter.taskNames
val wantsPlayPlugins =
    requestedTasks.isEmpty() ||
        requestedTasks.any {
            it.contains("Play", ignoreCase = true) ||
                it.equals("check", ignoreCase = true) ||
                it.endsWith(":check", ignoreCase = true) ||
                it.equals("assemble", ignoreCase = true) ||
                it.equals("lint", ignoreCase = true)
        }
if (file("src/play/google-services.json").exists() && wantsPlayPlugins) {
    apply(plugin = "com.google.gms.google-services")
    tasks
        .matching { task ->
            task.name.contains("Foss", ignoreCase = true) &&
                task.name.contains("GoogleServices", ignoreCase = true)
        }.configureEach {
            enabled = false
        }
}

android {
    namespace = "io.appfactory.snapindex"
    compileSdk = 35

    defaultConfig {
        applicationId = "io.appfactory.snapindex"
        minSdk = 26
        targetSdk = 35
        versionCode = 10000
        versionName = "1.0.0"

        testInstrumentationRunner = "androidx.test.runner.AndroidJUnitRunner"
        buildConfigField("boolean", "BILLING_ENABLED", "false")
    }

    // Reproducible F-Droid builds: omit encrypted Google dependency block
    dependenciesInfo {
        includeInApk = false
        includeInBundle = false
    }

    androidResources {
        noCompress += listOf("traineddata")
    }

    flavorDimensions += "distribution"
    productFlavors {
        create("foss") {
            dimension = "distribution"
        }
        create("play") {
            dimension = "distribution"
            applicationId = "com.snapindex"
            val googleWebClientId = (project.findProperty("GOOGLE_WEB_CLIENT_ID") as String?) ?: ""
            buildConfigField("String", "GOOGLE_WEB_CLIENT_ID", "\"$googleWebClientId\"")
            buildConfigField(
                "String",
                "FIREBASE_TENANT_ID",
                "\"${project.findProperty("FIREBASE_TENANT_ID") ?: "snapindex-vault-9p9pv"}\"",
            )
            buildConfigField(
                "String",
                "FIRESTORE_DATABASE_ID",
                "\"${project.findProperty("FIRESTORE_DATABASE_ID") ?: "snapindex-screenshot-vault"}\"",
            )
        }
    }

    val keystorePropsFile = rootProject.file("keystore.properties")
    signingConfigs {
        if (keystorePropsFile.exists()) {
            val props = Properties().apply { keystorePropsFile.inputStream().use { load(it) } }
            create("release") {
                storeFile = file(props.getProperty("storeFile"))
                storePassword = props.getProperty("storePassword")
                keyAlias = props.getProperty("keyAlias")
                keyPassword = props.getProperty("keyPassword")
            }
        }
    }

    buildTypes {
        release {
            isMinifyEnabled = true
            isShrinkResources = true
            proguardFiles(
                getDefaultProguardFile("proguard-android-optimize.txt"),
                "proguard-rules.pro",
            )
            if (signingConfigs.findByName("release") != null) {
                signingConfig = signingConfigs.getByName("release")
            }
        }
        debug {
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

    testOptions {
        unitTests {
            isIncludeAndroidResources = true
            isReturnDefaultValues = true
            all { testTask ->
                val testTmpDir =
                    layout.buildDirectory
                        .dir("tmp/test-tmp")
                        .get()
                        .asFile
                testTask.doFirst { testTmpDir.mkdirs() }
                testTask.systemProperty("java.io.tmpdir", testTmpDir.absolutePath)
            }
        }
    }

    lint {
        abortOnError = true
        warningsAsErrors = false
        checkReleaseBuilds = false
    }
}

ksp {
    arg("room.schemaLocation", "$projectDir/schemas")
}

tasks.matching { it.name.startsWith("kspPlay") }.configureEach {
    mustRunAfter(tasks.matching { it.name.startsWith("kspFoss") })
}

detekt {
    buildUponDefaultConfig = true
    config.setFrom(rootProject.file("config/detekt/detekt.yml"))
}

spotless {
    lineEndings = LineEnding.UNIX
    kotlin {
        target("src/**/*.kt")
        ktlint("1.4.1").editorConfigOverride(
            mapOf(
                "ktlint_function_naming_ignore_when_annotated_with" to "Composable",
                "max_line_length" to "120",
            ),
        )
    }
    kotlinGradle {
        target("*.gradle.kts")
        ktlint("1.4.1")
    }
}

dependencies {
    implementation(libs.androidx.core.ktx)
    implementation(libs.androidx.lifecycle.runtime.ktx)
    implementation(libs.androidx.lifecycle.runtime.compose)
    implementation(libs.androidx.lifecycle.viewmodel.compose)
    implementation(libs.androidx.activity.compose)
    implementation(platform(libs.androidx.compose.bom))
    implementation(libs.androidx.compose.ui)
    implementation(libs.androidx.compose.ui.graphics)
    implementation(libs.androidx.compose.ui.tooling.preview)
    implementation(libs.androidx.compose.material3)
    implementation(libs.androidx.compose.material.icons.extended)
    implementation(libs.androidx.navigation.compose)
    implementation(libs.androidx.datastore.preferences)
    implementation(libs.kotlinx.coroutines.android)
    implementation(libs.kotlinx.serialization.json)
    implementation(libs.androidx.room.runtime)
    implementation(libs.androidx.room.ktx)
    ksp(libs.androidx.room.compiler)
    implementation(libs.androidx.glance.appwidget)
    implementation(libs.androidx.glance.material3)
    implementation(libs.androidx.work.runtime.ktx)
    implementation(libs.androidx.biometric)

    // FOSS: 100% open-source local OCR (Apache-2.0 Tesseract 5) + QR decoding (ZXing), zero GMS
    "fossImplementation"(libs.tesseract4android)
    "fossImplementation"(libs.zxing.core)

    // Play: bundled ML Kit Text Recognition v2 + Barcode Scanning + In-App Review
    "playImplementation"(libs.mlkit.text.recognition)
    "playImplementation"(libs.mlkit.barcode.scanning)
    "playImplementation"(libs.guava.android)
    "playImplementation"("com.google.android.play:review-ktx:2.0.2")

    // Strictly Play-flavor Google OAuth (Credential Manager) + Firebase Auth & Named Firestore DB
    "playImplementation"(libs.androidx.credentials)
    "playImplementation"(libs.androidx.credentials.play.services.auth)
    "playImplementation"(libs.google.identity.googleid)
    "playImplementation"(platform(libs.firebase.bom))
    "playImplementation"(libs.firebase.auth)
    "playImplementation"(libs.firebase.firestore)
    "playImplementation"(libs.kotlinx.coroutines.play.services)

    debugImplementation(libs.androidx.compose.ui.tooling)
    debugImplementation(libs.androidx.compose.ui.test.manifest)

    testImplementation(libs.junit)
    testImplementation(libs.kotlinx.coroutines.test)
    testImplementation(libs.turbine)
    testImplementation(libs.robolectric)
    testImplementation(libs.androidx.room.testing)
    testImplementation(platform(libs.androidx.compose.bom))
    testImplementation(libs.androidx.compose.ui.test.junit4)
}
