plugins {
    id("dinfinity.android-app")
}

android {
    namespace = "de.drehtuer.dinfinity"
}

// The app wires every screen and every engine implementation together; it is
// the only module allowed to know about all of them.
dependencies {
    implementation(project(":feature:roll"))
    implementation(project(":feature:graph"))
    implementation(project(":feature:saved"))
    implementation(project(":feature:sets"))
    implementation(project(":feature:tables"))
    implementation(project(":feature:designer"))
    implementation(project(":feature:stats"))
    implementation(project(":feature:settings"))

    implementation(project(":core:model"))
    implementation(project(":data"))

    // Where the design tokens live. `:app` is the module that turns them into
    // Material's roles, and it can only read them from a module the features can
    // read too — which is the whole reason they moved here
    // (`docs/design-handover.adoc`).
    implementation(project(":ui:common"))

    implementation(project(":dicesets:builtin"))
    implementation(project(":input:shake"))
    implementation(project(":feedback"))
    implementation(project(":render:filament"))
    implementation(project(":render:headless"))
    implementation(project(":simulation:jolt"))

    // FileProvider, for handing an exported collection to another app without
    // making anything world-readable. The provider is declared in this module's
    // manifest because its authority is the application's id.
    implementation(libs.androidx.core.ktx)

    // The one place the whole app is assembled is the one place a wiring mistake
    // between two feature modules can show up, so its test builds a real
    // database and gives every destination a real presenter.
    testImplementation(project(":dicesets:builtin"))

    // `CollectionDownload` is the app's one outward request, so its test serves
    // the bytes itself rather than trusting a fake.
    testImplementation(libs.okhttp.mockwebserver)
    testImplementation(libs.okhttp.tls)

    // And a repository arrives as a tarball, so its test writes real ones —
    // hostile ones included. Writing a tar by hand would be writing the archive
    // format the extractor is being tested against.
    testImplementation(libs.commons.compress)
    testImplementation(libs.androidx.room.runtime)
}

// `Theme.kt` is where the design tokens become Material's roles, so it is the
// one file in this module allowed to name a colour — every other file reads
// them from the theme (`docs/design-handover.adoc`).
tasks.named<de.drehtuer.dinfinity.build.VerifyDesignSystemTask>("verifyDesignSystem") {
    exempt.addAll("Theme.kt")
}
