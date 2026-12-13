import org.jetbrains.kotlin.gradle.dsl.JvmTarget
import java.util.Properties
import java.net.URL

val localProperties = Properties()
val localPropertiesFile = rootProject.file("local.properties")
if (localPropertiesFile.exists()) {
    localProperties.load(localPropertiesFile.inputStream())
}
plugins {
    id("com.android.application")
    alias(libs.plugins.hilt)
    alias(libs.plugins.kotlin.ksp)
    alias(libs.plugins.compose.compiler)
    alias(libs.plugins.kotlin.serialization)
    alias(libs.plugins.protobufPlugin)
}

val hasGoogleServicesConfig = file("google-services.json").exists()

if (hasGoogleServicesConfig) {
    apply(plugin = "com.google.gms.google-services")
    apply(plugin = "com.google.firebase.crashlytics")
}

android {
    namespace = "com.cglabs.lifemusic"
    compileSdk = 36
    ndkVersion = "27.0.12077973"


    defaultConfig {
        applicationId = "com.cglabs.lifemusic"
        minSdk = 26
        targetSdk = 36
        // Life Music empieza su propia numeracion. Heredaba 152 / 1.2.3 de Echo,
        // y arrastrar ese codigo habria roto las actualizaciones desde el primer
        // dia: Android no permite instalar un versionCode menor que el ya
        // instalado, asi que un 152 publicado como primera version dejaria sin
        // camino a cualquier version posterior que empezara a contar desde 1.
        versionCode = 42
        versionName = "2.2.0"

        testInstrumentationRunner = "androidx.test.runner.AndroidJUnitRunner"
        vectorDrawables.useSupportLibrary = true

        // LastFM API keys from GitHub Secrets
        val lastFmKey = localProperties.getProperty("LASTFM_API_KEY") ?: System.getenv("LASTFM_API_KEY") ?: ""
        val lastFmSecret = localProperties.getProperty("LASTFM_SECRET") ?: System.getenv("LASTFM_SECRET") ?: ""

        buildConfigField("String", "LASTFM_API_KEY", "\"$lastFmKey\"")
        buildConfigField("String", "LASTFM_SECRET", "\"$lastFmSecret\"")

        // GitHub OAuth keys
        val githubClientId = localProperties.getProperty("GH_CLIENT_ID") ?: System.getenv("GH_CLIENT_ID") ?: ""
        val githubClientSecret = localProperties.getProperty("GH_CLIENT_SECRET") ?: System.getenv("GH_CLIENT_SECRET") ?: ""
        buildConfigField("String", "GH_CLIENT_ID", "\"$githubClientId\"")
        buildConfigField("String", "GH_CLIENT_SECRET", "\"$githubClientSecret\"")

        // Reto de la semana (Supabase). La clave anon esta pensada para ir en el
        // APK; sin URL y clave el modulo del concurso no existe en la app.
        val concursoUrl = localProperties.getProperty("CONCURSO_URL") ?: System.getenv("CONCURSO_URL") ?: ""
        val concursoAnonKey = localProperties.getProperty("CONCURSO_ANON_KEY") ?: System.getenv("CONCURSO_ANON_KEY") ?: ""
        buildConfigField("String", "CONCURSO_URL", "\"$concursoUrl\"")
        buildConfigField("String", "CONCURSO_ANON_KEY", "\"$concursoAnonKey\"")

        buildConfigField("String", "FLOW_NEURO_BASE_URL", project.findProperty("FLOW_NEURO_BASE_URL")?.toString()?.let { "\"$it\"" } ?: "\"https://api.flowneuroengine.com\"")
        buildConfigField("String", "FLOW_NEURO_API_KEY", project.findProperty("FLOW_NEURO_API_KEY")?.toString()?.let { "\"$it\"" } ?: "\"\"")

//add nightly build label support
        val isNightly = project.hasProperty("nightly") && project.property("nightly") == "true"
        buildConfigField("Boolean", "IS_NIGHTLY", isNightly.toString())

        val discordApplicationId = "1518210534070292541"
        val discordApplicationIdLong = 1518210534070292541L
        val discordRedirectScheme = "discord-$discordApplicationId"

        buildConfigField("String", "DISCORD_APPLICATION_ID", "\"$discordApplicationId\"")
        buildConfigField("long", "DISCORD_APPLICATION_ID_LONG", "${discordApplicationIdLong}L")
        buildConfigField("String", "DISCORD_REDIRECT_SCHEME", "\"$discordRedirectScheme\"")
        manifestPlaceholders["discordRedirectScheme"] = discordRedirectScheme

        // Life Music for Car (variante «car») lo pone a true.
        buildConfigField("Boolean", "ES_CARRO", "false")

        // 2.2.0 · Canal de avisos: el paquete publico (cache de 5 min en el borde). Solo una compilacion debug puede
        // apuntar a otro lado (-PAVISOS_URL=http://10.0.2.2:8787/equipo/api/app/avisos, el servidor local).
        buildConfigField("String", "AVISOS_URL", "\"https://lifemusic.app/equipo/api/app/avisos\"")
    }


    flavorDimensions += listOf("abi", "variant")
    productFlavors {
        // Life Music for Car: la app para radios Android de carro. Otra app hacia
        // fuera (su paquete, su nombre, su interfaz en src/car y su numeracion),
        // el mismo motor por dentro: los arreglos de reproduccion y de YouTube
        // llegan a las dos con un solo cambio. Es foss (sin servicios de Google)
        // y comparte su codigo (src/foss, ver sourceSets). Los radios corren de
        // verdad Android 8.0/8.1 (API 26-27) de 32 bits con 1-2 GB: se publica
        // solo en armeabi-v7a, mas x86 para el emulador.
        create("car") {
            dimension = "variant"
            applicationId = "com.cglabs.lifemusic.car"
            versionCode = 3
            versionName = "0.3.0-prueba.1"
            buildConfigField("Boolean", "CAST_AVAILABLE", "false")
            buildConfigField("Boolean", "ES_CARRO", "true")
            // Los modulos con variantes (como :playback) le dan su version foss.
            matchingFallbacks += listOf("foss")
        }

        // Variante FOSS (por defecto): sin Google Play Services.
        //
        // NO es una compilacion apta para F-Droid, aunque el comentario heredado
        // lo decia: conserva REQUEST_INSTALL_PACKAGES porque Life Music se
        // actualiza sola desde GitHub, y F-Droid no admite eso. Aqui «FOSS»
        // significa «sin servicios de Google», nada mas.
        create("foss") {
            dimension = "variant"
            isDefault = true
            buildConfigField("Boolean", "CAST_AVAILABLE", "false")
        }

        // GMS variant - with Google Cast support (requires Google Play Services)
        create("gms") {
            dimension = "variant"
            buildConfigField("Boolean", "CAST_AVAILABLE", "true")
        }

        // 2.2.0 (13-12): se publican solo dos APK, :app:assembleArm64FossRelease
        // y :app:assembleUniversalFossRelease. No se arman armeabi, x86 ni x86_64.
        // Esos sabores se quedan porque el carro usa armeabi y x86.
        create("universal") {
            dimension = "abi"
            buildConfigField("String", "ARCHITECTURE", "\"universal\"")
            // 2.0.2: solo los teléfonos (ARM). Las librerías x86 eran ~46 MB que solo usan los
            // emuladores; los x86 tienen su propio sabor abajo. El universal sigue
            // llevando arm64-v8a y armeabi-v7a en un solo archivo.
            ndk { abiFilters.addAll(listOf("arm64-v8a", "armeabi-v7a")) }
        }
        create("arm64") {
            dimension = "abi"
            buildConfigField("String", "ARCHITECTURE", "\"arm64\"")
            ndk { abiFilters.add("arm64-v8a") }
        }
        create("armeabi") {
            dimension = "abi"
            buildConfigField("String", "ARCHITECTURE", "\"armeabi\"")
            ndk { abiFilters.add("armeabi-v7a") }
        }
        create("x86") {
            dimension = "abi"
            buildConfigField("String", "ARCHITECTURE", "\"x86\"")
            ndk { abiFilters.add("x86") }
        }
        create("x86_64") {
            dimension = "abi"
            buildConfigField("String", "ARCHITECTURE", "\"x86_64\"")
            ndk { abiFilters.add("x86_64") }
        }
    }

    // La app del carro comparte el codigo foss (Cast/DLNA por protocolo abierto,
    // sin SDK de Google), que el codigo comun necesita para compilar, y suma el
    // suyo (src/car: su actividad y su interfaz).
    sourceSets {
        getByName("car") {
            kotlin.srcDir("src/foss/kotlin")
        }
    }

    signingConfigs {
        create("persistentDebug") {
            storeFile = file("persistent-debug.keystore")
            storePassword = "android"
            keyAlias = "androiddebugkey"
            keyPassword = "android"
        }
        create("release") {
            // El keystore vive FUERA del repositorio, a proposito. Que este en
            // .gitignore protege de un commit accidental, pero no de comprimir la
            // carpeta, sincronizarla a la nube o copiarla a otro equipo. Quien
            // tenga ese fichero y sus contrasenas puede firmar actualizaciones
            // que Android aceptara como legitimas sobre la app instalada.
            //
            // Se busca por orden:
            //   1. la variable de entorno LIFEMUSIC_KEYSTORE
            //   2. la propiedad releaseKeystore de local.properties (ignorado)
            //   3. app/keystore/release.keystore, por si alguien lo deja ahi
            val rutaKeystore = System.getenv("LIFEMUSIC_KEYSTORE")
                ?: localProperties.getProperty("releaseKeystore")
                ?: "keystore/release.keystore"
            storeFile = file(rutaKeystore)
            storePassword = System.getenv("STORE_PASSWORD")
                ?: localProperties.getProperty("storePassword")
            keyAlias = System.getenv("KEY_ALIAS")
                ?: localProperties.getProperty("keyAlias")
            keyPassword = System.getenv("KEY_PASSWORD")
                ?: localProperties.getProperty("keyPassword")
        }
        getByName("debug") {
            keyAlias = "androiddebugkey"
            keyPassword = "android"
            storePassword = "android"
            storeFile = file("${System.getProperty("user.home")}/.android/debug.keystore")
        }
    }

    buildTypes {
        release {
            isMinifyEnabled = true
            isShrinkResources = true
            isCrunchPngs = false
            isDebuggable = false
            signingConfig = signingConfigs.getByName("release")
            proguardFiles(
                getDefaultProguardFile("proguard-android-optimize.txt"),
                "proguard-rules.pro"
            )
            buildConfigField("String", "ARCHITECTURE", "\"release\"")
        }
        debug {
            applicationIdSuffix = ".debug"
            isDebuggable = true
            signingConfig = signingConfigs.getByName("debug")
            buildConfigField("String", "ARCHITECTURE", "\"debug\"")
            project.findProperty("AVISOS_URL")?.toString()?.let { buildConfigField("String", "AVISOS_URL", "\"$it\"") }
        }
    }

    compileOptions {
        isCoreLibraryDesugaringEnabled = true
        sourceCompatibility = JavaVersion.VERSION_21
        targetCompatibility = JavaVersion.VERSION_21
    }

    kotlin {
        jvmToolchain(21)
        compilerOptions {
            freeCompilerArgs.add("-Xannotation-default-target=param-property")
            jvmTarget.set(JvmTarget.JVM_21)
        }
    }

    buildFeatures {
        compose = true
        buildConfig = true
    }

    dependenciesInfo {
        includeInApk = false
        includeInBundle = false
    }

    lint {
        lintConfig = file("lint.xml")
        warningsAsErrors = false
        abortOnError = false
        checkDependencies = false
    }

    androidResources {
        generateLocaleConfig = true
    }

    packaging {
        jniLibs {
            useLegacyPackaging = true
            // sherpa-onnx (voz HD de Nova) trae su propio libonnxruntime.so para x86, y en
            // depuracion tambien llega el de onnxruntime-android (spike de MDX-Net). Mismo
            // archivo, misma funcion: basta uno. En arm64 (el S25) no hay choque.
            pickFirsts += "lib/x86/libonnxruntime.so"
            keepDebugSymbols += listOf(
                "**/libandroidx.graphics.path.so",
                "**/libdatastore_shared_counter.so"
            )
        }
        resources {
            excludes += "/META-INF/{AL2.0,LGPL2.1}"
            excludes += "META-INF/NOTICE.md"
            excludes += "META-INF/CONTRIBUTORS.md"
            excludes += "META-INF/LICENSE.md"
            excludes += "META-INF/INDEX.LIST"
            excludes += "META-INF/io.netty.versions.properties"
            excludes += "META-INF/DEPENDENCIES"
        }
    }
}

protobuf {
    protoc {
        artifact = "com.google.protobuf:protoc:${libs.versions.protobuf.get()}"
    }
    generateProtoTasks {
        all().forEach { task ->
            task.builtins {
                create("java") {
                    option("lite")
                }
                create("kotlin") {
                    option("lite")
                }
            }
        }
    }
}

ksp {
}

tasks.withType<org.jetbrains.kotlin.gradle.tasks.KotlinCompile>().configureEach {
    compilerOptions {
        freeCompilerArgs.addAll(
            "-opt-in=kotlin.RequiresOptIn"
        )
        suppressWarnings.set(false)
    }
}

// Life Music for Car solo existe en 32 bits (lo que son los radios de verdad) y
// en x86 para el emulador de pruebas: el resto de combinaciones ni se crean.
androidComponents {
    beforeVariants { v ->
        val variante = v.productFlavors.firstOrNull { it.first == "variant" }?.second
        val abi = v.productFlavors.firstOrNull { it.first == "abi" }?.second
        if (variante == "car" && abi !in setOf("armeabi", "x86")) v.enable = false
    }
}

dependencies {
    implementation(project(":core"))
    implementation(project(":playback"))

    // Pruebas de la JVM (actualizador: novedades y eleccion del APK).
    testImplementation(libs.junit)
    testImplementation(libs.json.org)



    // Firebase - GMS flavor only (excluded from F-Droid / FOSS builds)
    "gmsImplementation"(platform("com.google.firebase:firebase-bom:33.1.0"))
    "gmsImplementation"("com.google.firebase:firebase-analytics")
    "gmsImplementation"("com.google.firebase:firebase-crashlytics")

    // Google Drive Sync - GMS flavor only
    "gmsImplementation"(libs.play.services.auth)
    "gmsImplementation"(libs.google.api.client.android)
    "gmsImplementation"(libs.google.api.services.drive) {
        exclude(group = "org.apache.httpcomponents")
    }


    implementation(libs.haze)
    implementation(libs.guava)
    implementation(libs.coroutines.guava)
    implementation(libs.concurrent.futures)

    implementation(libs.activity)
    implementation(libs.webkit)
    // 2.0 · Bandas: el QR de la banda (Apache 2.0).
    implementation("com.google.zxing:core:3.5.3")
    implementation(libs.hilt.navigation)
    implementation(libs.datastore)

    implementation(libs.compose.runtime)
    implementation(libs.compose.foundation)
    implementation(libs.compose.ui)
    implementation(libs.compose.ui.util)
    implementation(libs.compose.ui.tooling)
    implementation(libs.compose.animation)
    implementation(libs.compose.reorderable)

    implementation(libs.viewmodel)
    implementation(libs.viewmodel.compose)
    implementation(libs.lifecycle.process)

    implementation(libs.material3)
    implementation(libs.androidx.adaptive)
    implementation(libs.androidx.adaptive.layout)
    implementation(libs.androidx.adaptive.navigation)
    implementation(libs.palette)
    implementation(libs.materialKolor)
    implementation(libs.androidx.browser)

    implementation(libs.appcompat)

    implementation(libs.coil)
    implementation(libs.coil.network.okhttp)

    implementation(libs.ucrop)

    implementation(libs.shimmer)

    implementation(libs.media3)
    implementation(libs.media3.session)
    implementation(libs.media3.hls)
    implementation(libs.media3.ui)
    implementation(libs.media3.okhttp)

    // Google Cast - only included in GMS flavor (not available in F-Droid/FOSS builds)
    "gmsImplementation"(libs.mediarouter)
    "gmsImplementation"(libs.cast.framework)

    implementation(libs.room.runtime)
    implementation(libs.kuromoji.ipadic)
    implementation(libs.tinypinyin)

    implementation(libs.room.ktx)

    implementation(libs.apache.lang3)

    implementation(libs.hilt)
    implementation(libs.jsoup)
    ksp(libs.hilt.compiler)

    implementation(project(":innertube"))
    implementation(project(":lyrics"))
    implementation(project(":kugou"))
    implementation(project(":lrclib"))
    implementation(project(":betterlyrics"))
    implementation(project(":simpmusic"))
    implementation(project(":youlyplus"))
    implementation(project(":canvas"))
    implementation(project(":shazamkit"))
    implementation(project(":artistvideo"))
    implementation(project(":applecanvas"))
    implementation(project(":echomusiccanvas"))
    implementation(project(":paxsenixlyrics"))
    implementation(project(":unison"))


    implementation(libs.ktor.client.core)
    implementation(libs.retrofit)
    implementation(libs.retrofit.gson)
    implementation(libs.ktor.client.okhttp)
    implementation(libs.ktor.client.content.negotiation)
    implementation(libs.ktor.serialization.json)

    // Protobuf for message serialization (lite version for Android)
    implementation(libs.protobuf.javalite)
    implementation(libs.protobuf.kotlin.lite)

    coreLibraryDesugaring(libs.desugaring)
    implementation(libs.timber)
    implementation(libs.smoothCorner)
    implementation(libs.lottie.compose)
    implementation("androidx.compose.material:material-icons-extended:1.7.8")
    implementation(libs.work.runtime.ktx)
    implementation(libs.androidx.core.splashscreen)
    implementation(libs.ffmpeg.kit.audio)

    // Spike de separacion de stems: mide si el telefono puede con MDX-Net.
    // debugImplementation y no implementation: son ~18 MB en el APK universal, y
    // mientras la funcion este en pausa nada de produccion los usa. El spike vive
    // en src/debug/kotlin justamente para que esto se pueda hacer.
    // Ahora tambien en release: el karaoke propio separa la voz con UVR MDX-Net (2.x, beta).
    implementation(libs.onnxruntime.android)

    // 2.0 · Nova, la voz HD: sherpa-onnx (Apache-2.0) con onnxruntime enlazado adentro,
    // bajado de github.com/k2-fsa/sherpa-onnx/releases v1.13.8 (sha256 b22c3fc1...5471).
    // Las voces (Piper) no van en el APK: cada persona baja la que elige.
    implementation(files("libs/sherpa-onnx-static-link-onnxruntime-1.13.8.aar"))
    // Para abrir los paquetes de voz (.tar.bz2) en el telefono.
    implementation("org.apache.commons:commons-compress:1.27.1")

}
