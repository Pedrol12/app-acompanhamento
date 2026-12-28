// Módulo do app. Endereço do servidor: -PservidorDebug=... (debug) e -Pservidor=https://... (release).
plugins {
    alias(libs.plugins.android.application)
    alias(libs.plugins.kotlin.compose)
    alias(libs.plugins.kotlin.serialization)
    alias(libs.plugins.ksp)
}

val servidorDebug = providers.gradleProperty("servidorDebug").getOrElse("http://10.0.2.2:8788")
val servidorRelease = providers.gradleProperty("servidor").getOrElse("")

android {
    namespace = "br.com.acompanhamento"
    compileSdk = 37

    defaultConfig {
        applicationId = "br.com.acompanhamento"
        minSdk = 26
        targetSdk = 36
        versionCode = 1
        versionName = "0.1.0"
        testInstrumentationRunner = "androidx.test.runner.AndroidJUnitRunner"
    }
    buildTypes {
        debug {
            buildConfigField("String", "SERVIDOR", "\"$servidorDebug\"")
        }
        release {
            isMinifyEnabled = false
            buildConfigField("String", "SERVIDOR", "\"$servidorRelease\"")
        }
    }
    buildFeatures {
        compose = true
        buildConfig = true
    }
    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_17
        targetCompatibility = JavaVersion.VERSION_17
    }
}

// Release só compila com endereço HTTPS.
val conferirServidor = tasks.register("conferirServidorRelease") {
    val endereco = servidorRelease
    doLast { require(endereco.startsWith("https://")) { "Release precisa de -Pservidor=https://..." } }
}
tasks.matching { it.name == "preReleaseBuild" }.configureEach { dependsOn(conferirServidor) }

dependencies {
    implementation(platform(libs.compose.bom))
    implementation(libs.compose.ui)
    implementation(libs.compose.material3)
    implementation(libs.androidx.activity.compose)
    implementation(libs.androidx.lifecycle.viewmodel.compose)
    implementation(libs.androidx.lifecycle.runtime.compose)
    implementation(libs.room.runtime)
    implementation(libs.room.ktx)
    ksp(libs.room.compiler)
    implementation(libs.work.runtime)
    implementation(libs.okhttp)
    implementation(libs.serialization.json)
    implementation(libs.coroutines.android)

    testImplementation(libs.junit)
    testImplementation(libs.coroutines.test)
    testImplementation(libs.mockwebserver)

    androidTestImplementation(platform(libs.compose.bom))
    androidTestImplementation(libs.compose.ui.test)
    androidTestImplementation(libs.androidx.test.runner)
    androidTestImplementation(libs.androidx.test.junit)
    androidTestImplementation(libs.work.testing)
    debugImplementation(libs.compose.ui.test.manifest)
}

// Estas tarefas agem em todo aparelho ligado ao adb e desinstalam o app no fim (apagaria os dados do celular).
val serie = providers.environmentVariable("ANDROID_SERIAL").getOrElse("")
tasks.matching { it.name.startsWith("connected") || it.name.startsWith("uninstall") || it.name.startsWith("install") }.configureEach {
    val permitida = serie.startsWith("emulator-")
    doFirst { require(permitida) { "Só no emulador: defina ANDROID_SERIAL=emulator-NNNN. No celular, instale o APK à mão." } }
}
