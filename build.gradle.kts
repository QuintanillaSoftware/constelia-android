// Archivo de nivel superior. La configuración de la app está en app/build.gradle.kts.
plugins {
    alias(libs.plugins.android.application) apply false
    alias(libs.plugins.kotlin.compose) apply false
    // Firebase: solo se aplican en app/ cuando existe app/google-services.json.
    alias(libs.plugins.google.services) apply false
    alias(libs.plugins.firebase.crashlytics) apply false
}
