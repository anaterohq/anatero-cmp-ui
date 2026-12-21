plugins {
    id("com.anatero.compose")
    id("com.anatero.library-publish")
}

kotlin {
    wasmJs { binaries.executable() }
    applyDefaultHierarchyTemplate()

    sourceSets {
        // The beam's shader runs on Skia everywhere but Android, which has its own (AGSL).
        val nonAndroidMain by creating { dependsOn(commonMain.get()) }
        iosMain.get().dependsOn(nonAndroidMain)
        jvmMain.get().dependsOn(nonAndroidMain)
        wasmJsMain.get().dependsOn(nonAndroidMain)

        commonMain.dependencies {
            api(anatero.compose.ui)
            // Foundation brings animation-core, which the beam, the loader and the shimmer animate with.
            implementation(anatero.compose.foundation)
        }
        jvmTest.dependencies {
            implementation(anatero.compose.ui.test)
            implementation(compose.desktop.currentOs)
        }
    }
}
