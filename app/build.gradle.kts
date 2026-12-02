plugins {
    alias(libs.plugins.android.application)
    alias(libs.plugins.kotlin.android)
    alias(libs.plugins.kotlin.compose)
    alias(libs.plugins.kotlin.serialization)
}

android {
    namespace = "com.livemachine.academy"
    compileSdk = 35

    defaultConfig {
        applicationId = "com.livemachine.academy"
        minSdk = 26
        targetSdk = 35
        versionCode = 52
        versionName = "3.3.0"
        // Adresse publique du backend de l'assistant IA (jamais de clé API ici).
        val assistantUrl = System.getenv("LMA_ASSISTANT_URL") ?: (project.findProperty("lmaAssistantUrl") as String?) ?: ""
        buildConfigField("String", "ASSISTANT_URL", "\"$assistantUrl\"")
        // Clé PUBLIQUE de vérification des jetons de droits (la clé privée reste sur le serveur).
        val entitlementKey = System.getenv("LMA_ENTITLEMENT_PUBLIC_KEY") ?: (project.findProperty("lmaEntitlementPublicKey") as String?) ?: ""
        buildConfigField("String", "ENTITLEMENT_PUBLIC_KEY", "\"$entitlementKey\"")
        // Paiements réels désactivés par défaut : à n'activer qu'après les tests Google Play (licences de test).
        val billingEnabled = (System.getenv("LMA_BILLING_ENABLED") ?: (project.findProperty("lmaBillingEnabled") as String?) ?: "false").toBoolean()
        buildConfigField("boolean", "BILLING_ENABLED", billingEnabled.toString())
        // Abonnement vendu sur le site (Stripe) : applique les verrous Premium sans ouvrir Google Play Billing.
        val webBillingEnabled = (System.getenv("LMA_WEB_BILLING_ENABLED") ?: (project.findProperty("lmaWebBillingEnabled") as String?) ?: "false").toBoolean()
        buildConfigField("boolean", "WEB_BILLING_ENABLED", webBillingEnabled.toString())
        // Publicités AdMob (offre gratuite seulement, dans les lives). Identifiants publics, pas des secrets.
        // Par défaut : identifiants de TEST de Google (aucun revenu). Les vrais viennent des variables de dépôt.
        val adsEnabled = (System.getenv("LMA_ADS_ENABLED") ?: (project.findProperty("lmaAdsEnabled") as String?) ?: "false").toBoolean()
        buildConfigField("boolean", "ADS_ENABLED", adsEnabled.toString())
        val admobAppId = System.getenv("LMA_ADMOB_APP_ID")?.takeIf { it.isNotBlank() } ?: "ca-app-pub-3940256099942544~3347511713"
        val admobBannerId = System.getenv("LMA_ADMOB_BANNER_ID")?.takeIf { it.isNotBlank() } ?: "ca-app-pub-3940256099942544/9214589741"
        manifestPlaceholders["admobAppId"] = admobAppId
        buildConfigField("String", "ADMOB_BANNER_ID", "\"$admobBannerId\"")
    }

    // Clé release fournie par variables d'environnement (voir README). Sans elles,
    // la release est signée avec la clé debug : installable, mais pas publiable sur un store.
    val releaseKeystore = System.getenv("LMA_KEYSTORE_PATH")?.let { file(it) }?.takeIf { it.exists() }
    signingConfigs {
        // Clé partagée versionnée (non secrète, comme une clé debug) : toutes les compilations,
        // sur n'importe quel runner, ont la même signature, donc s'installent par-dessus.
        getByName("debug") {
            storeFile = file("debug.keystore")
            storePassword = "android"
            keyAlias = "androiddebugkey"
            keyPassword = "android"
        }
        if (releaseKeystore != null) {
            create("release") {
                storeFile = releaseKeystore
                storePassword = System.getenv("LMA_KEYSTORE_PASSWORD")
                keyAlias = System.getenv("LMA_KEY_ALIAS")
                keyPassword = System.getenv("LMA_KEY_PASSWORD")
            }
        }
    }

    buildTypes {
        release {
            isMinifyEnabled = true
            isShrinkResources = true
            proguardFiles(getDefaultProguardFile("proguard-android-optimize.txt"), "proguard-rules.pro")
            signingConfig = signingConfigs.findByName("release") ?: signingConfigs.getByName("debug")
        }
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
}

dependencies {
    implementation(libs.androidx.core.ktx)
    implementation(libs.androidx.activity.compose)
    implementation(libs.androidx.lifecycle.runtime.compose)
    implementation(libs.androidx.lifecycle.viewmodel.compose)
    implementation(platform(libs.androidx.compose.bom))
    implementation(libs.androidx.compose.ui)
    implementation(libs.androidx.compose.ui.tooling.preview)
    implementation(libs.androidx.compose.material3)
    implementation(libs.androidx.compose.material.icons.extended)
    implementation(libs.androidx.navigation.compose)
    implementation(libs.androidx.datastore.preferences)
    // Google Play Billing (abonnements Premium)
    implementation(libs.android.billing.ktx)
    implementation(libs.kotlinx.serialization.json)
    implementation(libs.androidx.exifinterface)
    implementation(libs.play.services.ads)
    implementation(libs.user.messaging.platform)
    debugImplementation(libs.androidx.compose.ui.tooling)

    testImplementation(libs.junit)
}
