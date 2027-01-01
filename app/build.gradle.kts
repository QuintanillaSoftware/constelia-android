import org.jetbrains.kotlin.gradle.dsl.JvmTarget

plugins {
    alias(libs.plugins.android.application)
    // AGP 9 compila Kotlin por sí mismo; solo hace falta el plugin del compilador de Compose.
    alias(libs.plugins.kotlin.compose)
}

// Firebase (Analytics + Crashlytics): se enciende solo cuando está app/google-services.json
// (se descarga de la consola de Firebase). Sin ese archivo el juego compila y funciona
// igual, solo que no manda estadísticas ni informes de cierres.
val firebaseConfigured = file("google-services.json").exists()
if (firebaseConfigured) {
    apply(plugin = "com.google.gms.google-services")
    apply(plugin = "com.google.firebase.crashlytics")
}

// IDs de AdMob. Los APK de prueba (debug) SIEMPRE usan los IDs de prueba de Google,
// para no tocar nunca los anuncios reales. La versión de Play (release, el AAB) usa
// los reales de gradle.properties (admob.*) cuando ya están puestos.
val testAdmob = mapOf(
    "appId" to "ca-app-pub-3940256099942544~3347511713",
    "interstitial" to "ca-app-pub-3940256099942544/1033173712",
    "rewarded" to "ca-app-pub-3940256099942544/5224354917",
    "banner" to "ca-app-pub-3940256099942544/9214589741",
)
fun realAdmob(key: String): String =
    (project.findProperty("admob.$key") as String?)?.trim()?.takeIf { it.isNotEmpty() } ?: testAdmob.getValue(key)
fun com.android.build.api.dsl.ApplicationBuildType.admobIds(pick: (String) -> String) {
    manifestPlaceholders["admobAppId"] = pick("appId")
    buildConfigField("String", "ADMOB_APP_ID", "\"${pick("appId")}\"")
    buildConfigField("String", "ADMOB_INTERSTITIAL_ID", "\"${pick("interstitial")}\"")
    buildConfigField("String", "ADMOB_REWARDED_ID", "\"${pick("rewarded")}\"")
    buildConfigField("String", "ADMOB_BANNER_ID", "\"${pick("banner")}\"")
}

android {
    namespace = "com.tuestudio.constelia"
    // Compose 1.13 exige compilar con la API 37.1 (Android Studio la descarga sola).
    compileSdk {
        version = release(37) {
            minorApiLevel = 1
        }
    }

    defaultConfig {
        // Identificador en Google Play. Una vez publicado no se puede cambiar nunca.
        // (El paquete del código, "namespace", sigue siendo com.tuestudio.constelia:
        // es interno y no lo ve nadie.)
        applicationId = "com.quintanillasoftware.constelia"
        minSdk = 24          // Android 7.0: teléfonos de gama baja
        targetSdk = 36       // exigido por Google Play
        // En GitHub cada compilación sube el número de versión solo, para que
        // el APK nuevo se instale ENCIMA del anterior sin desinstalar.
        // VERSION_CODE lo fija el flujo "Compilar AAB" (número de ese flujo + 1000) para Google Play.
        versionCode = System.getenv("VERSION_CODE")?.toIntOrNull()
            ?: System.getenv("GITHUB_RUN_NUMBER")?.toIntOrNull()?.plus(100) ?: 2
        versionName = "1.10.1"   // súbelo en cada entrega
    }

    // Llave de DEPURACIÓN fija (app/debug.keystore). Así todos los APK de prueba,
    // compilados en GitHub o en tu computadora, llevan la misma firma y se
    // actualizan sin desinstalar. NO es la llave para Google Play.
    signingConfigs {
        getByName("debug") {
            storeFile = file("debug.keystore")
            storePassword = "android"
            keyAlias = "androiddebugkey"
            keyPassword = "android"
        }
        // Llave de SUBIDA a Google Play. Nunca vive en el repositorio: el flujo
        // "Compilar AAB" la reconstruye desde los secretos de GitHub y pasa la
        // ruta y las claves por variables de entorno. Sin ellas no se firma.
        val uploadStore = System.getenv("UPLOAD_STORE_FILE")
        if (!uploadStore.isNullOrBlank()) {
            create("upload") {
                storeFile = file(uploadStore)
                storePassword = System.getenv("UPLOAD_STORE_PASSWORD")
                keyAlias = System.getenv("UPLOAD_KEY_ALIAS")
                keyPassword = System.getenv("UPLOAD_KEY_PASSWORD")
            }
        }
    }

    buildTypes {
        debug {
            signingConfig = signingConfigs.getByName("debug")
            admobIds { testAdmob.getValue(it) }
        }
        release {
            admobIds { realAdmob(it) }
            isMinifyEnabled = true
            isShrinkResources = true
            proguardFiles(getDefaultProguardFile("proguard-android-optimize.txt"), "proguard-rules.pro")
            signingConfigs.findByName("upload")?.let { signingConfig = it }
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
}

kotlin {
    compilerOptions {
        jvmTarget.set(JvmTarget.JVM_17)
    }
}

dependencies {
    implementation(platform(libs.androidx.compose.bom))
    implementation(libs.androidx.ui)
    implementation(libs.androidx.ui.graphics)
    implementation(libs.androidx.foundation)
    implementation(libs.androidx.material3)
    implementation(libs.androidx.ui.tooling.preview)
    implementation(libs.androidx.activity.compose)
    implementation(libs.androidx.lifecycle.viewmodel.ktx)
    implementation(libs.androidx.lifecycle.runtime.ktx)
    implementation(libs.ads.mobile.sdk)
    implementation(libs.ump)
    implementation(libs.androidx.core.splashscreen)
    implementation(libs.androidx.profileinstaller)
    implementation(libs.play.review.ktx)
    implementation(libs.play.app.update.ktx)
    implementation(libs.play.games)
    // Estadísticas de juego y cierres inesperados (ver Telemetry.kt).
    implementation(platform(libs.firebase.bom))
    implementation(libs.firebase.analytics)
    implementation(libs.firebase.crashlytics)
    constraints {
        // Los SDK de Google (play-services) piden fragment 1.1.0, que Play Console marca como
        // obsoleta. Nosotros no la usamos: solo se sube a la última estable.
        implementation(libs.androidx.fragment)
    }
    debugImplementation(libs.androidx.ui.tooling)

    testImplementation(libs.junit)
}
