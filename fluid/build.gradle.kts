plugins {
    id("com.anatero.compose")
    id("com.anatero.library-publish")
}

kotlin {
    wasmJs { binaries.executable() }

    sourceSets {
        commonMain.dependencies {
            // API: fluidSpec() returns animation-core's FiniteAnimationSpec, which foundation brings.
            api(anatero.compose.foundation)
        }
        jvmTest.dependencies {
            implementation(anatero.compose.ui.test)
            implementation(compose.desktop.currentOs)
            implementation(anatero.compose.material3)
        }
    }
}
