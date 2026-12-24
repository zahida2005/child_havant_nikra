import java.util.Properties

plugins {
    alias(libs.plugins.android.application)
    alias(libs.plugins.kotlin.android)
    alias(libs.plugins.compose.compiler)
    alias(libs.plugins.kotlin.serialization)
    alias(libs.plugins.ksp)
}

val versionPropsFile = rootProject.file("version.properties")
val versionProps = Properties().apply {
    if (versionPropsFile.exists()) {
        versionPropsFile.reader(Charsets.UTF_8).use { load(it) }
    }
}

val major = versionProps.getProperty("VERSION_MAJOR", "1").toInt()
val minor = versionProps.getProperty("VERSION_MINOR", "0").toInt()
val patch = versionProps.getProperty("VERSION_PATCH", "0").toInt()
val configuredVersionCode = versionProps.getProperty("VERSION_CODE", "1").toInt()
val appOwner = versionProps.getProperty("APP_OWNER", "Zahi David")
val fallbackVersionName = "$major.$minor.$patch"

// Configuration-cache compatible git tag detection (uses exact git tag only when working tree is clean)
val gitStatusProvider = providers.exec {
    workingDir = rootProject.projectDir
    isIgnoreExitValue = true
    commandLine("git", "status", "--porcelain")
}
val isWorkingTreeClean = (gitStatusProvider.result.orNull?.exitValue == 0) &&
    gitStatusProvider.standardOutput.asText.orNull?.trim().isNullOrEmpty()

val gitTagProvider = providers.exec {
    workingDir = rootProject.projectDir
    isIgnoreExitValue = true
    commandLine("git", "describe", "--tags", "--exact-match")
}
val gitTagExitCode = gitTagProvider.result.orNull?.exitValue ?: -1
val gitTagStdOut = gitTagProvider.standardOutput.asText.orNull?.trim().orEmpty()
val activeGitTag = if (isWorkingTreeClean && gitTagExitCode == 0 && gitTagStdOut.isNotBlank() && !gitTagStdOut.startsWith("fatal:")) {
    gitTagStdOut
} else {
    fallbackVersionName
}
val resolvedVersionName = activeGitTag.removePrefix("v").ifBlank { fallbackVersionName }

android {
    namespace = "com.kids.havantnikra"
    compileSdk = 35

    defaultConfig {
        applicationId = "com.kids.havantnikra"
        minSdk = 26
        targetSdk = 35
        versionCode = configuredVersionCode
        versionName = resolvedVersionName

        testInstrumentationRunner = "androidx.test.runner.AndroidJUnitRunner"

        buildConfigField("String", "GIT_TAG", "\"$activeGitTag\"")
        buildConfigField("String", "APP_OWNER", "\"$appOwner\"")
    }

    buildTypes {
        release {
            isMinifyEnabled = false
            // Sign with debug key when no custom release keystore is supplied so release APK is directly installable
            signingConfig = signingConfigs.getByName("debug")
            proguardFiles(
                getDefaultProguardFile("proguard-android-optimize.txt"),
                "proguard-rules.pro"
            )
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
    val composeBom = platform(libs.androidx.compose.bom)
    implementation(composeBom)
    androidTestImplementation(composeBom)

    implementation(libs.androidx.core.ktx)
    implementation(libs.androidx.lifecycle.runtime.ktx)
    implementation(libs.androidx.lifecycle.runtime.compose)
    implementation(libs.androidx.lifecycle.viewmodel.compose)
    implementation(libs.androidx.activity.compose)

    implementation(libs.androidx.compose.ui)
    implementation(libs.androidx.compose.ui.graphics)
    implementation(libs.androidx.compose.ui.tooling.preview)
    implementation(libs.androidx.compose.material3)
    implementation(libs.androidx.compose.material.icons.extended)
    debugImplementation(libs.androidx.compose.ui.tooling)
    debugImplementation(libs.androidx.compose.ui.test.manifest)

    implementation(libs.androidx.navigation.compose)

    implementation(libs.androidx.room.runtime)
    implementation(libs.androidx.room.ktx)
    ksp(libs.androidx.room.compiler)

    implementation(libs.androidx.datastore.preferences)
    implementation(libs.kotlinx.serialization.json)
    implementation(libs.kotlinx.coroutines.android)
    implementation(libs.okhttp)

    testImplementation(libs.junit)
    testImplementation(libs.kotlinx.coroutines.test)
    androidTestImplementation(libs.androidx.test.ext.junit)
    androidTestImplementation(libs.androidx.test.espresso.core)
    androidTestImplementation(libs.androidx.compose.ui.test.junit4)
}

val versionSummaryLine = "App Version: $resolvedVersionName (code=$configuredVersionCode, tag=$activeGitTag, owner=$appOwner)"
tasks.register("printVersion") {
    group = "versioning"
    description = "Prints resolved app versionName, versionCode, and active git tag."
    val msg = versionSummaryLine
    doLast {
        println(msg)
    }
}

fun registerBumpTask(taskName: String, bumpLevel: String, propsPath: File) {
    tasks.register(taskName) {
        group = "versioning"
        description = "Bumps $bumpLevel version and increments VERSION_CODE in version.properties"
        val targetFile = propsPath
        val targetLevel = bumpLevel
        doLast {
            val props = Properties().apply {
                targetFile.reader(Charsets.UTF_8).use { load(it) }
            }
            var maj = props.getProperty("VERSION_MAJOR", "1").toInt()
            var min = props.getProperty("VERSION_MINOR", "0").toInt()
            var pat = props.getProperty("VERSION_PATCH", "0").toInt()
            val code = props.getProperty("VERSION_CODE", "1").toInt() + 1
            when (targetLevel) {
                "major" -> { maj += 1; min = 0; pat = 0 }
                "minor" -> { min += 1; pat = 0 }
                else -> { pat += 1 }
            }
            targetFile.writeText(
                """
                VERSION_MAJOR=$maj
                VERSION_MINOR=$min
                VERSION_PATCH=$pat
                VERSION_CODE=$code
                APP_OWNER=${props.getProperty("APP_OWNER", "Zahi David")}
                """.trimIndent() + "\n"
            )
            println("Bumped version to $maj.$min.$pat (VERSION_CODE=$code)")
        }
    }
}

registerBumpTask("bumpPatch", "patch", versionPropsFile)
registerBumpTask("bumpMinor", "minor", versionPropsFile)
registerBumpTask("bumpMajor", "major", versionPropsFile)
