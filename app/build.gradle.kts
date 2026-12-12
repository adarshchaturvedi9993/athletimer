import com.google.gms.googleservices.GoogleServicesPlugin.MissingGoogleServicesStrategy
import java.util.Properties

plugins {
  alias(libs.plugins.android.application)
  alias(libs.plugins.kotlin.compose)
  alias(libs.plugins.google.devtools.ksp)
  alias(libs.plugins.secrets)
  alias(libs.plugins.google.services)
}

fun readPrivacyPolicyUrl(): String? {
  val localPropsFile = rootProject.layout.projectDirectory.file("local.properties").asFile
  if (localPropsFile.isFile) {
    val props = Properties()
    localPropsFile.inputStream().use { props.load(it) }
    props.getProperty("PRIVACY_POLICY_URL")
      ?.trim()
      ?.takeIf { it.isNotEmpty() }
      ?.let { return it }
  }
  val envValue = providers.environmentVariable("PRIVACY_POLICY_URL").orNull
    ?.trim()
    ?.takeIf { it.isNotEmpty() }
  if (envValue != null) {
    return envValue
  }
  val dotEnvFile = rootProject.layout.projectDirectory.file(".env").asFile
  if (dotEnvFile.isFile) {
    val props = Properties()
    dotEnvFile.inputStream().use { props.load(it) }
    props.getProperty("PRIVACY_POLICY_URL")
      ?.trim()
      ?.takeIf { it.isNotEmpty() }
      ?.let { return it }
  }
  return null
}

fun escapeBuildConfigString(value: String): String {
  return value.replace("\\", "\\\\").replace("\"", "\\\"")
}

val configuredPrivacyPolicyUrl = readPrivacyPolicyUrl()

android {
  namespace = "com.luckydev.athletimer"
  compileSdk { version = release(36) { minorApiLevel = 1 } }

  defaultConfig {
    applicationId = "com.luckydev.stopwatch"
    minSdk = 24
    targetSdk = 36
    versionCode = 6
    versionName = "2.1.0"

    testInstrumentationRunner = "androidx.test.runner.AndroidJUnitRunner"
  }

  // Do not remove or modify these signingConfigs. They are necessary for building, installing,
  // and updating Android apps in AI Studio.
  signingConfigs {
    create("release") {
      val keystorePath = System.getenv("KEYSTORE_PATH") ?: "${rootDir}/my-upload-key.jks"
      storeFile = file(keystorePath)
      storePassword = System.getenv("STORE_PASSWORD")
      keyAlias = "upload"
      keyPassword = System.getenv("KEY_PASSWORD")
    }
    create("debugConfig") {
      storeFile = file("${rootDir}/debug.keystore")
      storePassword = "android"
      keyAlias = "androiddebugkey"
      keyPassword = "android"
    }
  }

  buildTypes {
    release {
      isCrunchPngs = false
      isMinifyEnabled = true
      isShrinkResources = true
      proguardFiles(getDefaultProguardFile("proguard-android-optimize.txt"), "proguard-rules.pro")
      val releasePrivacyUrl = configuredPrivacyPolicyUrl ?: ""
      buildConfigField(
        "String",
        "PRIVACY_POLICY_URL",
        "\"${escapeBuildConfigString(releasePrivacyUrl)}\""
      )
      // Do not remove or modify this signingConfig assignment. It is necessary for Android apps in
      // AI Studio.
      signingConfig = signingConfigs.getByName("release")
    }
    debug {
      val debugPrivacyUrl =
        configuredPrivacyPolicyUrl ?: "https://example.com/athletimer/privacy-policy"
      buildConfigField(
        "String",
        "PRIVACY_POLICY_URL",
        "\"${escapeBuildConfigString(debugPrivacyUrl)}\""
      )
      // Do not remove or modify this signingConfig assignment. It is necessary for Android apps in
      // AI Studio.
      signingConfig = signingConfigs.getByName("debugConfig")
    }
  }
  compileOptions {
    sourceCompatibility = JavaVersion.VERSION_11
    targetCompatibility = JavaVersion.VERSION_11
  }
  buildFeatures {
    compose = true
    buildConfig = true
  }
  testOptions {
    unitTests {
      isIncludeAndroidResources = true
      all {
        it.systemProperty(
          "robolectric.dependency.repo.url",
          "https://maven-central.storage-download.googleapis.com/maven2"
        )
      }
    }
  }
  sourceSets {
    getByName("debug").assets.directories.add("$projectDir/schemas")
    getByName("androidTest").assets.directories.add("$projectDir/schemas")
  }
  dependenciesInfo {
    includeInApk = false
    includeInBundle = true
  }
}

// Configure the Secrets Gradle Plugin to use .env and .env.example files
// to match the convention used in Web projects.
secrets {
  propertiesFileName = ".env"
  defaultPropertiesFileName = ".env.example"
  ignoreList.add("FIREBASE_APPCHECK_DEBUG_TOKEN")
  ignoreList.add("PRIVACY_POLICY_URL")
}

tasks.matching {
  it.name == "preReleaseBuild" ||
    it.name == "generateReleaseBuildConfig" ||
    it.name == "assembleRelease" ||
    it.name == "bundleRelease"
}.configureEach {
  val urlToValidate = configuredPrivacyPolicyUrl
  doFirst {
    if (urlToValidate.isNullOrBlank()) {
      throw GradleException(
        "Release builds require PRIVACY_POLICY_URL to be set in local.properties or the PRIVACY_POLICY_URL environment variable."
      )
    }
    if (urlToValidate.contains("example.com", ignoreCase = true)) {
      throw GradleException(
        "Release builds cannot use a placeholder PRIVACY_POLICY_URL containing 'example.com': $urlToValidate"
      )
    }
  }
}

googleServices { missingGoogleServicesStrategy = MissingGoogleServicesStrategy.WARN }

dependencies {
  implementation(platform(libs.androidx.compose.bom))
  implementation(libs.androidx.activity.compose)
  implementation(libs.androidx.compose.material.icons.core)
  implementation(libs.androidx.compose.material.icons.extended)
  implementation(libs.androidx.compose.material3)
  implementation(libs.androidx.compose.ui)
  implementation(libs.androidx.compose.ui.graphics)
  implementation(libs.androidx.compose.ui.tooling.preview)
  implementation(libs.androidx.core.ktx)
  implementation(libs.androidx.core.splashscreen)
  implementation(libs.androidx.datastore.preferences)
  implementation(libs.androidx.lifecycle.process)
  implementation(libs.androidx.lifecycle.runtime.compose)
  implementation(libs.androidx.lifecycle.runtime.ktx)
  implementation(libs.androidx.lifecycle.viewmodel.compose)
  implementation(libs.androidx.navigation.compose)
  implementation(libs.androidx.room.ktx)
  implementation(libs.androidx.room.runtime)
  implementation(libs.kotlinx.coroutines.android)
  implementation(libs.kotlinx.coroutines.core)
  implementation(libs.play.services.location)
  implementation(libs.play.services.ads)
  implementation(libs.google.ump)
  implementation(libs.androidx.health.connect.client)
  implementation(libs.maplibre.android.sdk)
  testImplementation(libs.androidx.compose.ui.test.junit4)
  testImplementation(libs.androidx.core)
  testImplementation(libs.androidx.junit)
  testImplementation(libs.junit)
  testImplementation(libs.kotlinx.coroutines.test)
  testImplementation(libs.androidx.room.testing)
  testImplementation(libs.robolectric)
  androidTestImplementation(platform(libs.androidx.compose.bom))
  androidTestImplementation(libs.androidx.compose.ui.test.junit4)
  androidTestImplementation(libs.androidx.espresso.core)
  androidTestImplementation(libs.androidx.junit)
  androidTestImplementation(libs.androidx.runner)
  debugImplementation(libs.androidx.compose.ui.test.manifest)
  debugImplementation(libs.androidx.compose.ui.tooling)
  "ksp"(libs.androidx.room.compiler)
}

ksp {
  arg("room.schemaLocation", "$projectDir/schemas")
}
