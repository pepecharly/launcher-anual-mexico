import java.util.Properties

plugins {
    id("com.android.application")
    id("org.jetbrains.kotlin.android")
    id("org.jetbrains.kotlin.plugin.compose")
}

android {
    namespace = "io.github.granmasterjc.launcher"
    compileSdk = 34

    defaultConfig {
        applicationId = "io.github.granmasterjc.launcher"
        minSdk = 28          // Android 9 / Fire OS 7
        targetSdk = 34
        versionCode = (project.property("APP_VERSION_CODE") as String).toInt()
        versionName = project.property("APP_VERSION") as String
    }

    // Firma oficial: solo existe en la PC del autor (privado/firma/, nunca se sube).
    // Sin ella (cualquier otra persona que compile) se firma con la llave de depuración.
    val firma = rootProject.file("privado/firma/firma.properties").takeIf { it.exists() }?.let { f ->
        Properties().apply { f.inputStream().use { load(it) } }
    }
    signingConfigs {
        if (firma != null) create("oficial") {
            storeFile = rootProject.file("privado/firma/" + firma.getProperty("storeFile"))
            storePassword = firma.getProperty("storePassword")
            keyAlias = firma.getProperty("keyAlias")
            keyPassword = firma.getProperty("keyPassword")
        }
    }

    buildTypes {
        release {
            isMinifyEnabled = true
            isShrinkResources = true
            proguardFiles(getDefaultProguardFile("proguard-android-optimize.txt"), "proguard-rules.pro")
            signingConfig = signingConfigs.findByName("oficial") ?: signingConfigs.getByName("debug")
        }
    }
    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_17
        targetCompatibility = JavaVersion.VERSION_17
    }
    kotlinOptions { jvmTarget = "17" }
    buildFeatures { compose = true; buildConfig = true }
    lint { checkReleaseBuilds = false }
    packaging { resources.excludes += "/META-INF/{AL2.0,LGPL2.1}" }
}

// ---- Paquetes de tema: temas/ (públicos) se copian a assets/temas dentro del APK.
// Los privados (themes-private/, con derechos de autor) SOLO entran con -PincluirPrivados=true:
// ese APK es de uso personal y nunca se publica.
val incluirPrivados = (project.findProperty("incluirPrivados") as String?) == "true"
val temasAssets = layout.buildDirectory.dir("generated/temas-assets")
val copiarTemas by tasks.registering(Sync::class) {
    into(temasAssets)
    from(rootProject.file("temas")) {
        into("temas")
        exclude("practica/**")
        include("**/*.json", "**/*.jpg", "**/*.jpeg", "**/*.png", "**/*.webp")
    }
    if (incluirPrivados) {
        from(rootProject.file("themes-private")) {
            into("temas")
            include("**/*.json", "**/*.jpg", "**/*.jpeg", "**/*.png", "**/*.webp")
        }
        // Agenda personal (cumpleaños, pagos, enlace del calendario): privado/, nunca en el repositorio.
        from(rootProject.file("privado")) {
            into("privado")
            include("agenda.json")
        }
    }
}
android.sourceSets.getByName("main").assets.srcDir(temasAssets)
tasks.named("preBuild") { dependsOn(copiarTemas) }

dependencies {
    val bom = platform("androidx.compose:compose-bom:2024.09.03")
    implementation(bom)
    implementation("androidx.compose.ui:ui")
    implementation("androidx.compose.foundation:foundation")
    implementation("androidx.tv:tv-material:1.0.0")
    implementation("androidx.activity:activity-compose:1.9.2")
    implementation("androidx.core:core-ktx:1.13.1")
    implementation("androidx.lifecycle:lifecycle-runtime-ktx:2.8.6")
    implementation("org.jetbrains.kotlinx:kotlinx-coroutines-android:1.8.1")
}
