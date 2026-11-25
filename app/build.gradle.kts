import java.util.Properties

plugins {
    id("com.android.application")
    id("org.jetbrains.kotlin.android")
    id("org.jetbrains.kotlin.plugin.compose")
    id("com.google.devtools.ksp")
    jacoco
}

// Datos de la firma del APK (archivo keystore.properties en la raíz del proyecto)
val propiedadesFirma = Properties().apply {
    val archivo = rootProject.file("keystore.properties")
    if (archivo.exists()) archivo.inputStream().use { load(it) }
}

android {
    namespace = "cl.costostock.app"
    compileSdk = 35

    defaultConfig {
        applicationId = "cl.costostock.app"
        minSdk = 26
        targetSdk = 35
        versionCode = 1
        versionName = "1.0"

        // URL base del backend (gateway nginx en AWS EC2). Se define en gradle.properties, propiedad API_URL.
        // Debe terminar en "/". En el emulador, 10.0.2.2 apunta al PC donde corre el backend local (puerto 80).
        val apiUrl = (project.findProperty("API_URL") as String?) ?: "http://10.0.2.2/"
        buildConfigField("String", "API_URL", "\"$apiUrl\"")
        // Android 9+ bloquea HTTP sin cifrar; se permite solo mientras el servidor no tenga HTTPS.
        manifestPlaceholders["permitirHttp"] = (project.findProperty("PERMITIR_HTTP") as String?) ?: "true"
    }

    signingConfigs {
        create("release") {
            storeFile = rootProject.file(propiedadesFirma.getProperty("storeFile", "keystore/costostock-release.jks"))
            storePassword = propiedadesFirma.getProperty("storePassword")
            keyAlias = propiedadesFirma.getProperty("keyAlias")
            keyPassword = propiedadesFirma.getProperty("keyPassword")
        }
    }

    buildTypes {
        release {
            isMinifyEnabled = false
            // El APK de release sale firmado con la llave de keystore/costostock-release.jks
            signingConfig = signingConfigs.getByName("release")
        }
    }

    lint {
        // Evita que una advertencia del análisis estático detenga la generación del APK de release
        checkReleaseBuilds = false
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
            // Los métodos de Android que no existen en el JVM (Log, etc.) devuelven valores por defecto en las pruebas.
            isReturnDefaultValues = true
        }
    }
}

jacoco {
    toolVersion = "0.8.12"
}

// Mide la cobertura SOLO de la lógica (ViewModels, Repositorios y utilidades); ver el README para el detalle.
tasks.withType<Test> {
    configure<JacocoTaskExtension> {
        isIncludeNoLocationClasses = true
        excludes = listOf("jdk.internal.*")
    }
}

tasks.register<JacocoReport>("jacocoReporteLogica") {
    group = "verification"
    description = "Informe de cobertura de la lógica (viewmodel, data y util) tras ejecutar las pruebas unitarias."
    dependsOn("testDebugUnitTest")
    reports {
        html.required.set(true)
        xml.required.set(true)
    }
    classDirectories.setFrom(
        fileTree(layout.buildDirectory.dir("tmp/kotlin-classes/debug")) {
            include("cl/costostock/app/viewmodel/**", "cl/costostock/app/data/**", "cl/costostock/app/util/**")
            exclude(
                "**/*_Impl*",                       // código que genera Room
                "**/data/remote/**",                // interfaz Retrofit, cuerpos JSON y fábricas de red (sin lógica)
                "**/data/AppDatabase*",             // arranque de Room (necesita Android)
                "**/data/FavoritoDao*",
                "**/viewmodel/AppViewModelProvider*", // cableado de ViewModels (necesita Android)
                "**/util/Ubicacion*",               // GPS de Google Play Services (necesita Android)
                "**/util/Imagenes*",                // Bitmap de Android
                // clases que solo guardan datos (sin lógica)
                "**/data/Usuario*", "**/data/Oferta*", "**/data/Compra*", "**/data/Metricas*",
                "**/data/Favorito.class", "**/data/FavoritoItem*", "**/data/Rol*", "**/data/Estado*"
            )
        }
    )
    sourceDirectories.setFrom(files("src/main/java"))
    executionData.setFrom(
        fileTree(layout.buildDirectory) {
            include("jacoco/testDebugUnitTest.exec", "outputs/unit_test_code_coverage/debugUnitTest/testDebugUnitTest.exec")
        }
    )
}

dependencies {
    val composeBom = platform("androidx.compose:compose-bom:2024.10.01")
    implementation(composeBom)
    implementation("androidx.compose.ui:ui")
    implementation("androidx.compose.ui:ui-tooling-preview")
    implementation("androidx.compose.material3:material3")
    implementation("androidx.compose.material:material-icons-extended")
    implementation("androidx.compose.animation:animation")
    debugImplementation("androidx.compose.ui:ui-tooling")

    implementation("androidx.core:core-ktx:1.13.1")
    implementation("androidx.activity:activity-compose:1.9.3")
    implementation("androidx.lifecycle:lifecycle-viewmodel-compose:2.8.7")
    implementation("androidx.lifecycle:lifecycle-runtime-compose:2.8.7")
    implementation("androidx.navigation:navigation-compose:2.8.3")

    // Room (persistencia local: solo los favoritos del comprador)
    implementation("androidx.room:room-runtime:2.6.1")
    implementation("androidx.room:room-ktx:2.6.1")
    ksp("androidx.room:room-compiler:2.6.1")

    // Conexión con el servidor (API REST en AWS EC2)
    implementation("com.squareup.retrofit2:retrofit:2.11.0")
    implementation("com.squareup.retrofit2:converter-gson:2.11.0")
    implementation("com.squareup.okhttp3:okhttp:4.12.0")

    // Recursos nativos: ubicación (GPS) y carga de imágenes
    implementation("com.google.android.gms:play-services-location:21.3.0")
    implementation("io.coil-kt:coil-compose:2.7.0")

    testImplementation("junit:junit:4.13.2")
    // Pruebas unitarias de ViewModels y Repositorio
    testImplementation("io.mockk:mockk:1.13.13")
    testImplementation("org.jetbrains.kotlinx:kotlinx-coroutines-test:1.9.0")
}
