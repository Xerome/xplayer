import com.android.build.api.variant.FilterConfiguration
import dev.detekt.gradle.Detekt
import org.apache.commons.io.output.ByteArrayOutputStream
import org.gradle.kotlin.dsl.aboutLibraries
import org.gradle.process.ExecOperations
import java.util.Properties
import javax.inject.Inject

plugins {
  alias(libs.plugins.ksp)
  alias(libs.plugins.android.application)
  alias(libs.plugins.kotlin.compose.compiler)
  alias(libs.plugins.room)
  alias(libs.plugins.detekt)
  alias(libs.plugins.about.libraries)
  alias(libs.plugins.kotlinx.serialization)
  alias(libs.plugins.metro)
}

android {
  namespace = "xplayer.xerome.xr"
  compileSdk = 37

  defaultConfig {
    applicationId = "xplayer.xerome.xr"
    minSdk = 24
    targetSdk = 36
    versionCode = 12
    versionName = "0.1.6"

    vectorDrawables {
      useSupportLibrary = true
    }

    buildConfigField("String", "GIT_SHA", "\"${getCommitSha()}\"")
    buildConfigField("int", "GIT_COUNT", getCommitCount())
  }
  splits {
    abi {
      isEnable = true
      reset()
      include("armeabi-v7a", "arm64-v8a", "x86", "x86_64")
      isUniversalApk = true
    }
  }

  signingConfigs {
    // The release build reuses the debug keystore on purpose:
    //  - release and debug can then replace each other during development;
    //  - v1 (jar) signing is enabled, which some OEM package installers require
    //    before they accept an apk - without it they report a bogus
    //    "signature is not correct" error.
    // Drop a keystore.properties next to the project root to sign with your own key.
    val keyStoreProperties = Properties()
    val keyStorePropertiesFile = rootProject.file("keystore.properties")
    if (keyStorePropertiesFile.exists()) {
      keyStorePropertiesFile.inputStream().use { keyStoreProperties.load(it) }
      create("release") {
        storeFile = rootProject.file(keyStoreProperties.getProperty("storeFile"))
        storePassword = keyStoreProperties.getProperty("storePassword")
        keyAlias = keyStoreProperties.getProperty("keyAlias")
        keyPassword = keyStoreProperties.getProperty("keyPassword")
      }
    } else {
      create("release") {
        storeFile = signingConfigs.getByName("debug").storeFile
        storePassword = signingConfigs.getByName("debug").storePassword
        keyAlias = signingConfigs.getByName("debug").keyAlias
        keyPassword = signingConfigs.getByName("debug").keyPassword
      }
    }
    named("release") {
      // AGP skips v1 when minSdk >= 24, but a few OEM installers still look for the
      // jar signature and reject the apk with a misleading "signature is not correct".
      enableV1Signing = true
      enableV2Signing = true
      enableV3Signing = true
    }
    named("debug") {
      enableV1Signing = true
      enableV2Signing = true
      enableV3Signing = true
    }
  }

  buildTypes {
    named("release") {
      isMinifyEnabled = true
      isShrinkResources = false
      proguardFiles(
        getDefaultProguardFile("proguard-android-optimize.txt"),
        "proguard-rules.pro",
      )
      // Without a key the release build would produce an unsigned apk, which the
      // system refuses to install.
      signingConfig = signingConfigs.getByName("release")
    }
    create("preview") {
      initWith(getByName("release"))

      signingConfig = signingConfigs["debug"]
      applicationIdSuffix = ".preview"
      versionNameSuffix = "-${getCommitCount()}"
    }
    named("debug") {
      applicationIdSuffix = ".debug"
      versionNameSuffix = "-${getCommitCount()}"
    }
  }
  compileOptions {
    sourceCompatibility = JavaVersion.VERSION_17
    targetCompatibility = JavaVersion.VERSION_17
  }
  buildFeatures {
    compose = true
    viewBinding = false
    buildConfig = true
  }
  composeCompiler {
    includeSourceInformation = true
  }
  packaging {
    resources {
      excludes += "/META-INF/{AL2.0,LGPL2.1}"
    }
  }
  val abiCodes = mapOf(
    "armeabi-v7a" to 1,
    "arm64-v8a" to 2,
    "x86" to 3,
    "x86_64" to 4,
  )
  androidComponents {
    onVariants { variant ->
      variant.outputs.forEach { output ->
        val abi = output.filters.find { it.filterType == FilterConfiguration.FilterType.ABI }?.identifier
        output.versionCode.set((output.versionCode.orNull ?: 0) * 10 + (abiCodes[abi] ?: 0))
        // Ship as xplayer-<abi>-<buildType>.apk instead of app-<abi>-<buildType>.apk
        output.outputFileName.set("xplayer-${abi ?: "universal"}-${variant.buildType}.apk")
      }
    }
  }
  androidResources {
    // Languages are declared by hand in res/xml/locales_config.xml. The app ships
    // exactly two of them, so the generated list only adds indirection.
    generateLocaleConfig = false
  }
  // Compose Preview (AGP 9) renders from the unit-test resource APK
  testOptions {
    unitTests.isIncludeAndroidResources = true
  }
}

kotlin {
  compilerOptions {
    freeCompilerArgs.addAll(
      "-Xwhen-guards",
      "-Xcontext-parameters",
      "-XXLanguage:+PropertyParamAnnotationDefaultTargetMode",
    )
  }
}

room {
  schemaDirectory("$projectDir/schemas")
}

dependencies {
  implementation(libs.androidx.activity.compose)
  implementation(platform(libs.androidx.compose.bom))
  implementation(libs.androidx.ui)
  implementation(libs.androidx.ui.graphics)
  implementation(libs.androidx.material3.android)
  implementation(libs.androidx.ui.tooling.preview)
  debugImplementation(libs.androidx.ui.tooling)
  implementation(libs.bundles.compose.navigation3)
  implementation(libs.androidx.appcompat)
  implementation(libs.androidx.compose.constraintlayout)
  implementation(libs.androidx.material3.icons.extended)
  implementation(libs.androidx.compose.animation.graphics)
  implementation(libs.material)
  implementation(libs.androidx.preferences.ktx)
  implementation(libs.androidx.documentfile)
  implementation(libs.mediasession)
  implementation(libs.saveable)

  implementation(libs.mpv.lib)

  implementation(libs.metrox.viewmodel.compose)
  implementation(libs.seeker)
  implementation(libs.compose.prefs)
  implementation(libs.bundles.about.libs)
  implementation(libs.simple.icons)

  implementation(libs.room.runtime)
  ksp(libs.room.compiler)
  implementation(libs.room.ktx)

  implementation(libs.detekt.gradle.plugin)
  detektPlugins(libs.detekt.rules.compose)
  detektPlugins(libs.detekt.formatter)

  implementation(libs.kotlinx.immutable.collections)
  implementation(libs.kotlinx.serialization.json)
  implementation(libs.truetype.parser)
  implementation(libs.fsaf)
}

detekt {
  parallel = true
  allRules = false
  buildUponDefaultConfig = true
  config.setFrom("$rootDir/config/detekt/detekt.yml")
}

tasks.withType<Detekt>().configureEach {
  // detekt's bundled compiler rejects very new host JDKs as the default target
  jvmTarget = "17"
  setSource(files(project.projectDir))
  exclude("**/build/**")
  reports {
    html.required.set(true)
    markdown.required.set(true)
  }
}

interface InjectedExecOps {
  @get:Inject val execOps: ExecOperations
}

fun getCommitCount(): String = runCommand("git", "rev-list", "--count", "HEAD", fallback = "0")
fun getCommitSha(): String = runCommand("git", "rev-parse", "--short", "HEAD", fallback = "unknown")

/**
 * Runs [command] and returns its stdout. Without a checkout (no .git, or a source archive)
 * git exits non-zero; the fallback then keeps the build working instead of failing.
 */
fun runCommand(vararg command: String, fallback: String = "unknown"): String {
  val stdOut = ByteArrayOutputStream()
  val injected = project.objects.newInstance<InjectedExecOps>()

  injected.execOps.exec {
    commandLine(*command)
    standardOutput = stdOut
    errorOutput = ByteArrayOutputStream()
    isIgnoreExitValue = true
  }
  return String(stdOut.toByteArray()).trim().ifEmpty { fallback }
}

aboutLibraries {
  export.excludeFields.add("generated")
}
