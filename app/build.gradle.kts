import java.net.URI
import kotlinx.kover.gradle.plugin.dsl.CoverageUnit

plugins {
    alias(libs.plugins.android.application)
    alias(libs.plugins.kotlin.compose)
    id("org.jetbrains.kotlinx.kover") version "0.9.11"
}

val bitacoraUrl = providers.gradleProperty("vitairosBitacoraUrl").orElse("http://10.0.2.2:8081/")
val agendaUrl = providers.gradleProperty("vitairosAgendaUrl").orElse("http://10.0.2.2:8082/")
val releaseKeystore = providers.environmentVariable("VITAIROS_SIGNING_KEYSTORE").orNull
val releasePassword = providers.environmentVariable("VITAIROS_SIGNING_PASSWORD").orNull
require((releaseKeystore == null) == (releasePassword == null)) {
    "Para firmar release configura VITAIROS_SIGNING_KEYSTORE y VITAIROS_SIGNING_PASSWORD."
}

fun apiUrl(valor: String): String {
    val url = URI(valor.trim())
    require(url.scheme in listOf("http", "https") && url.host != null &&
        url.userInfo == null && url.query == null && url.fragment == null) {
        "La URL del microservicio debe ser una URL HTTP(S) sin credenciales, parámetros ni fragmentos."
    }
    return "\"${url.toASCIIString().trimEnd('/')}/\""
}

android {
    namespace = "cl.duoc.vitairosm"
    compileSdk {
        version = release(37)
    }

    defaultConfig {
        applicationId = "cl.duoc.vitairosm"
        minSdk = 26
        targetSdk = 37
        versionCode = 2
        versionName = "1.1"
        buildConfigField("String", "BITACORA_URL", apiUrl(bitacoraUrl.get()))
        buildConfigField("String", "AGENDA_URL", apiUrl(agendaUrl.get()))

        testInstrumentationRunner = "androidx.test.runner.AndroidJUnitRunner"
    }

    signingConfigs {
        if (releaseKeystore != null && releasePassword != null) {
            create("vitairosRelease") {
                storeFile = file(releaseKeystore)
                storePassword = releasePassword
                keyAlias = "vitairos-academico"
                keyPassword = releasePassword
                storeType = "JKS"
            }
        }
    }

    buildTypes {
        release {
            signingConfig = signingConfigs.findByName("vitairosRelease")
            optimization {
                enable = false
            }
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
}

dependencies {
    implementation(platform(libs.androidx.compose.bom))
    implementation(libs.androidx.activity.compose)
    implementation(libs.androidx.compose.material3)
    implementation(libs.androidx.compose.ui)
    implementation(libs.androidx.compose.ui.graphics)
    implementation(libs.androidx.compose.ui.tooling.preview)
    implementation(libs.androidx.core.ktx)
    implementation(libs.androidx.lifecycle.runtime.ktx)
    implementation(libs.androidx.lifecycle.viewmodel.compose)
    implementation(libs.androidx.navigation.compose)
    implementation(libs.androidx.datastore.preferences)
    implementation(libs.androidx.compose.material.icons.core)
    implementation(libs.retrofit)
    implementation(libs.retrofit.gson)
    testImplementation(libs.junit)
    testImplementation("org.jetbrains.kotlinx:kotlinx-coroutines-test:1.10.2")
    testImplementation("org.json:json:20250107")
    androidTestImplementation(platform(libs.androidx.compose.bom))
    androidTestImplementation(libs.androidx.compose.ui.test.junit4)
    androidTestImplementation(libs.androidx.espresso.core)
    androidTestImplementation(libs.androidx.junit)
    debugImplementation(libs.androidx.compose.ui.test.manifest)
    debugImplementation(libs.androidx.compose.ui.tooling)
}

kover {
    reports {
        filters {
            includes {
                packages(
                    "cl.duoc.vitairosm.data",
                    "cl.duoc.vitairosm.data.remote",
                    "cl.duoc.vitairosm.domain",
                    "cl.duoc.vitairosm.model",
                    "cl.duoc.vitairosm.validacion",
                    "cl.duoc.vitairosm.viewmodel"
                )
                classes("cl.duoc.vitairosm.util.Seguridad", "cl.duoc.vitairosm.util.Formato")
            }
        }
        variant("debug") {
            verify {
                rule("Cobertura de líneas de la lógica de Android") {
                    minBound(80, CoverageUnit.LINE)
                }
            }
        }
    }
}
