plugins {
    id("dinfinity.android-feature")
}

android {
    namespace = "de.drehtuer.dinfinity.feature.tables"
}

dependencies {
    // The Modernist tokens and the controls drawn from them, which every screen
    // shares rather than transcribing (`docs/design-handover.adoc`).
    implementation(project(":ui:common"))

    api(project(":dicesets:format"))
    api(project(":data"))

    // The personal package, which is where a photo table is written and what
    // decides how big a photo may be (`openspec/specs/tables/design.adoc`, "Your own photo"). The
    // same dependency `feature/sets` takes, and for the same reason: "My dice"
    // is an ordinary installed package built by that module, and a screen that
    // adds to it needs its rules rather than a second copy of them.
    api(project(":designer"))

    // The bundled package ships the five looks `openspec/specs/tables/design.adoc` describes, so
    // the tests pick from the real ones rather than from invented tables that
    // could drift from what a player actually sees.
    testImplementation(project(":dicesets:builtin"))
}
