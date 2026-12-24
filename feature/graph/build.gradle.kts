plugins {
    id("dinfinity.android-feature")
}

android {
    namespace = "de.drehtuer.dinfinity.feature.graph"
}

dependencies {
    api(project(":core:notation"))
    api(project(":core:probability"))

    // The formula field, shared with the tray so the two cannot disagree about
    // whether a formula is valid (`docs/architecture.adoc`, Modules).
    api(project(":ui:common"))

    // The graph is about the formula and nothing else: no simulator, no table.
    // `500d6` graphs perfectly well and is refused only when it reaches the tray
    // (`openspec/specs/outcome-graph/design.adoc`).
    testImplementation(project(":dicesets:builtin"))
}
