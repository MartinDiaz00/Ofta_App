import java.io.FileInputStream
import java.util.Properties
import org.gradle.testing.jacoco.tasks.JacocoReport

plugins {
    alias(libs.plugins.android.application)
    alias(libs.plugins.kotlin.compose)
    alias(libs.plugins.ksp)
    jacoco
}

android {
    namespace = "com.equipo7.oftaapp"
    compileSdk {
        version = release(37)
    }

    val localProperties = Properties().apply {
        val archivo = rootProject.file("local.properties")
        if (archivo.isFile) {
            FileInputStream(archivo).use { load(it) }
        }
    }
    val googleWebClientId = providers.gradleProperty("GOOGLE_WEB_CLIENT_ID")
        .orElse(providers.environmentVariable("GOOGLE_WEB_CLIENT_ID"))
        .orElse(providers.provider { localProperties.getProperty("GOOGLE_WEB_CLIENT_ID", "").trim() })

    defaultConfig {
        applicationId = "com.equipo7.oftaapp"
        minSdk = 26
        targetSdk = 37
        versionCode = 3
        versionName = "2.0.0"

        testInstrumentationRunner = "androidx.test.runner.AndroidJUnitRunner"
        buildConfigField("String", "GOOGLE_WEB_CLIENT_ID", "\"${googleWebClientId.get()}\"")
        buildConfigField("String", "FHIR_BASE_URL", "\"${localProperties.getProperty("FHIR_BASE_URL", providers.gradleProperty("FHIR_BASE_URL").orElse(providers.environmentVariable("FHIR_BASE_URL")).orElse("").get())}\"")
        buildConfigField("String", "FHIR_LAN_BASE_URL", "\"${localProperties.getProperty("FHIR_LAN_BASE_URL", providers.gradleProperty("FHIR_LAN_BASE_URL").orElse(providers.environmentVariable("FHIR_LAN_BASE_URL")).orElse("").get())}\"")
    }

    buildTypes {
        debug {
            enableUnitTestCoverage = true
            buildConfigField("boolean", "DEMO_ACCESO_DIRECTO", "true")
        }
        release {
            optimization {
                enable = true
            }
            proguardFiles(
                getDefaultProguardFile("proguard-android-optimize.txt"),
                "proguard-rules.pro"
            )
            buildConfigField("boolean", "DEMO_ACCESO_DIRECTO", "false")
            // La variante se entrega sin firma de producción; la firma es un paso manual posterior.
        }
    }
    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_17
        targetCompatibility = JavaVersion.VERSION_17
    }
    buildFeatures {
        compose = true
        buildConfig = true
    }
    testOptions {
        unitTests.isReturnDefaultValues = true
    }
}

dependencies {
    implementation(platform(libs.androidx.compose.bom))
    implementation(libs.androidx.activity.compose)
    implementation(libs.androidx.compose.material3)
    implementation(libs.androidx.compose.ui)
    implementation(libs.androidx.compose.ui.graphics)
    implementation(libs.androidx.compose.ui.tooling.preview)
    implementation(libs.androidx.core.ktx)
    implementation(libs.kotlinx.coroutines.android)
    implementation(libs.kotlinx.coroutines.play.services)
    implementation(libs.play.services.auth)
    implementation(libs.androidx.credentials)
    implementation(libs.androidx.credentials.play.services.auth)
    implementation(libs.googleid)
    implementation(libs.androidx.work.runtime.ktx)
    implementation(libs.androidx.lifecycle.runtime.ktx)
    implementation(libs.androidx.lifecycle.runtime.compose)
    implementation(libs.androidx.lifecycle.viewmodel.compose)
    implementation(libs.androidx.navigation.compose)
    implementation(libs.androidx.compose.material.icons.core)
    implementation(libs.androidx.compose.material.icons.extended)
    implementation(libs.androidx.room.runtime)
    implementation(libs.androidx.room.ktx)
    ksp(libs.androidx.room.compiler)
    implementation(libs.okhttp)
    implementation(libs.gson)
    implementation(libs.androidx.security.crypto)
    testImplementation(libs.junit)
    testImplementation(libs.mockwebserver)
    testImplementation(libs.mockk)
    testImplementation(libs.kotlinx.coroutines.test)
    androidTestImplementation(platform(libs.androidx.compose.bom))
    androidTestImplementation(libs.androidx.compose.ui.test.junit4)
    androidTestImplementation(libs.androidx.espresso.core)
    androidTestImplementation(libs.androidx.junit)
    debugImplementation(libs.androidx.compose.ui.test.manifest)
    debugImplementation(libs.androidx.compose.ui.tooling)
}

ksp {
    arg("room.schemaLocation", "$projectDir/schemas")
}

tasks.register<JacocoReport>("jacocoTargetedReport") {
    group = "verification"
    description = "Cobertura de ViewModels, repositorios, red, modelos y utilidades."
    dependsOn("testDebugUnitTest")

    val directorioClases = layout.buildDirectory
        .dir("intermediates/built_in_kotlinc/debug/compileDebugKotlin/classes")
        .get().asFile
    executionData.setFrom(
        layout.buildDirectory.file("outputs/unit_test_code_coverage/debugUnitTest/testDebugUnitTest.exec")
    )
    classDirectories.setFrom(
        files(
            fileTree(directorioClases) {
                include("com/equipo7/oftaapp/viewmodel/**")
                exclude("com/equipo7/oftaapp/viewmodel/FabricasViewModel**")
                include("com/equipo7/oftaapp/repository/**")
                exclude("com/equipo7/oftaapp/repository/DatosDemo**")
                include("com/equipo7/oftaapp/network/**")
                include("com/equipo7/oftaapp/model/**")
                include("com/equipo7/oftaapp/util/**")
                exclude("com/equipo7/oftaapp/util/Archivos**")
                exclude("com/equipo7/oftaapp/util/PdfReport**")
                include("com/equipo7/oftaapp/data/local/Mapeadores*")
                exclude("**/*_Impl*")
            }
        )
    )
    sourceDirectories.setFrom(files("src/main/java"))
    reports {
        xml.required.set(true)
        xml.outputLocation.set(layout.buildDirectory.file("reports/jacoco/targeted/report.xml"))
        html.required.set(true)
        html.outputLocation.set(layout.buildDirectory.dir("reports/jacoco/targeted/html"))
        csv.required.set(true)
        csv.outputLocation.set(layout.buildDirectory.file("reports/jacoco/targeted/report.csv"))
    }
}
