plugins {
    alias(libs.plugins.android.application) apply false
    alias(libs.plugins.kotlin.compose) apply false
    alias(libs.plugins.google.services) apply false
}

tasks.register("verifyLiveStreams") {
    group = "verification"
    description = "Runs live end-to-end provider stream resolution and ExoPlayer-parity verification."
    dependsOn(":app:testDebugUnitTest")
}
