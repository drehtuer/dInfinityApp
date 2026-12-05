// The root project builds nothing itself. It carries the repository-wide
// verification tasks: invariants that are easy to break and cheap to check.

plugins {
  base
  // The release's fairness gate: `physicsFingerprint` and `verifyFairnessRecord`.
  id("dinfinity.fairness")
}

/**
 * Every directory holding a `build.gradle.kts` must be registered in
 * `settings.gradle.kts`, and every registered module must exist on disk.
 * Forgetting the `include(...)` line produces a module that silently never
 * builds and never runs its tests, which is worse than a broken build.
 */
val verifyModuleGraph = tasks.register("verifyModuleGraph") {
  group = "verification"
  description = "Checks that the modules on disk and the modules in settings.gradle.kts agree."

  val rootDir = layout.projectDirectory.asFile
  val declared = subprojects.filter { it.buildFile.exists() }.map { it.path }.sorted()
  val declaredDirs = subprojects.map { it.projectDir.relativeTo(rootDir).path }.sorted()

  inputs.property("declared", declared)
  outputs.upToDateWhen { false }

  doLast {
    val ignored = setOf("build-logic", "build", ".git", ".gradle", "design", "docs")
    val onDisk = rootDir.walkTopDown()
      .onEnter { it == rootDir || it.name !in ignored && !it.name.startsWith(".") }
      .filter { it.isFile && it.name == "build.gradle.kts" && it.parentFile != rootDir }
      .map { it.parentFile.relativeTo(rootDir).path }
      .toSortedSet()

    val missingFromSettings = onDisk - declaredDirs.toSet()
    val missingFromDisk = declaredDirs.filterNot { rootDir.resolve(it).isDirectory }

    val problems = buildList {
      missingFromSettings.forEach {
        add("$it has a build script but no include(\":${it.replace('/', ':')}\") in settings.gradle.kts")
      }
      missingFromDisk.forEach { add("settings.gradle.kts includes $it, which does not exist") }
    }
    if (problems.isNotEmpty()) {
      error("Module graph is inconsistent:\n" + problems.joinToString("\n") { "  - $it" })
    }
    logger.lifecycle("Module graph: ${declared.size} modules, settings and disk agree.")
  }
}

/**
 * `.claude/CLAUDE.md` requires every document in `docs/`, and every capability
 * of the specification in `openspec/specs/`, to be linked from `README.adoc`.
 * That rule is easier to enforce than to remember.
 */
val verifyDocsIndex = tasks.register("verifyDocsIndex") {
  group = "verification"
  description = "Checks that README.adoc links every document in docs/, every capability, SECURITY.md and LICENSE."

  val readme = layout.projectDirectory.file("README.adoc").asFile
  val docsDir = layout.projectDirectory.dir("docs").asFile
  val specsDir = layout.projectDirectory.dir("openspec/specs").asFile

  inputs.file(readme)
  inputs.dir(docsDir)
  outputs.upToDateWhen { false }

  doLast {
    val text = readme.readText()
    // An AsciiDoc link names its target right before the `[` of its text:
    // `xref:openspec/specs/tables/design.adoc[...]`, `link:SECURITY.md[...]`.
    val unlinked = docsDir.listFiles()
      .orEmpty()
      .filter { it.isFile && it.extension == "adoc" }
      .map { "docs/${it.name}" }
      .plus(
        specsDir.listFiles().orEmpty()
          .filter { it.resolve("spec.md").isFile }
          .map { "openspec/specs/${it.name}/spec.md" },
      )
      .plus(listOf("SECURITY.md", "LICENSE"))
      .filterNot { text.contains(":$it[") }
      .sorted()
    if (unlinked.isNotEmpty()) {
      error(
        "README.adoc does not link:\n" + unlinked.joinToString("\n") { "  - $it" } +
          "\nAdd them to the Documentation table (see .claude/CLAUDE.md)."
      )
    }
    logger.lifecycle(
      "Documentation index: README.adoc links every document in docs/, every capability, SECURITY.md and LICENSE.",
    )
  }
}

/**
 * Source that git ignores is source that never reaches a clone. That is how
 * `RenameApkTask.kt` went missing: the `build/` line in `.gitignore` matches
 * any directory of that name, and one Kotlin package happens to be called
 * `build`. The repository still built for everyone who already had the file,
 * which is exactly what makes the failure worth a check rather than care.
 */
val verifySourcesTracked = tasks.register("verifySourcesTracked") {
  group = "verification"
  description = "Checks that git does not ignore any Kotlin source file."

  val rootDir = layout.projectDirectory.asFile
  outputs.upToDateWhen { false }

  doLast {
    // A directory named `build` is Gradle output when it sits next to a build
    // script, and a Kotlin package otherwise — which is the whole point here.
    fun isGradleOutput(dir: File) = dir.name == "build" && dir.parentFile.resolve("build.gradle.kts").isFile
    val sources = rootDir.walkTopDown()
      .onEnter { it == rootDir || (!it.name.startsWith(".") && !isGradleOutput(it)) }
      .filter { it.isFile && it.extension in setOf("kt", "kts") }
      .map { it.relativeTo(rootDir).path }
      .toList()
    if (sources.isEmpty()) return@doLast

    val process = ProcessBuilder("git", "check-ignore", "--stdin")
      .directory(rootDir)
      .redirectErrorStream(true)
      .start()
    try {
      process.outputStream.bufferedWriter().use { writer ->
        sources.forEach { writer.appendLine(it) }
      }
    } catch (_: java.io.IOException) {
      // It gave up before it had read the list and closed the pipe under us,
      // which is what "there is no repository here" looks like from this
      // side — a linked worktree whose `.git` file names a path the
      // container cannot see, for one. What it meant is in the exit status
      // read just below; a broken pipe on the way in is not an answer, and
      // must not be a failure of its own.
    }
    val ignored = process.inputStream.bufferedReader().readLines().filter { it.isNotBlank() }
    val status = process.waitFor()
    // 0: some path is ignored. 1: none is. Anything else means git could not
    // answer (no repository, no git), which is not this check's business.
    if (status > 1) {
      logger.lifecycle("Tracked sources: skipped, git could not be asked.")
      return@doLast
    }
    if (ignored.isNotEmpty()) {
      error(
        "git ignores these source files, so they will not reach a clone:\n" +
          ignored.sorted().joinToString("\n") { "  - $it" } +
          "\nFix .gitignore rather than committing them with --force."
      )
    }
    logger.lifecycle("Tracked sources: git ignores none of the ${sources.size} Kotlin files.")
  }
}

/**
 * Runs markdown lint, the same one CI runs, against the same
 * `.markdownlint-cli2.jsonc`.
 *
 * The documentation is AsciiDoc (`asciidocLint`), but three files have to stay
 * Markdown because something other than a reader opens them by name:
 * `SECURITY.md` (GitHub's security policy), `.claude/CLAUDE.md` (Claude Code's
 * instructions) and `examples/README.md` (part of a dice set, whose format
 * admits `.md` and not `.adoc`). They are still linted.
 *
 * It is here because it used to be only on CI, and a pull request could be
 * green locally and fail on CI over a blank line. Three did.
 *
 * **It is skipped, loudly, when there is no `markdownlint-cli2` on PATH**
 * rather than failing. Not everything that builds this project is the
 * devcontainer — an older image will not have node in it — and a check that
 * broke every such build would be a worse trade than the gap it closes. CI has
 * its own copy of this check and does not depend on this task, so nothing can
 * reach `main` unlinted either way.
 */
val markdownLint = tasks.register("markdownLint") {
  group = "verification"
  description = "Lints the Markdown files that are not documentation pages, as CI does."

  val rootDir = layout.projectDirectory.asFile
  val path = providers.environmentVariable("PATH").orElse("")
  outputs.upToDateWhen { false }

  doLast {
    val runner =
      path
        .get()
        .split(File.pathSeparator)
        .map { File(it, "markdownlint-cli2") }
        .firstOrNull { it.canExecute() }
    if (runner == null) {
      logger.warn(
        "markdownLint: no markdownlint-cli2 on PATH, so the documents are unchecked here. " +
          "The devcontainer has one; CI checks them regardless.",
      )
      return@doLast
    }

    // No globs: `.markdownlint-cli2.jsonc` carries them, and naming them here
    // as well would be a second list to keep in step with CI's.
    val process =
      ProcessBuilder(runner.absolutePath)
        .directory(rootDir)
        .redirectErrorStream(true)
        .start()
    val said = process.inputStream.bufferedReader().readText()
    if (process.waitFor() != 0) {
      logger.lifecycle(said)
      throw GradleException("markdown lint found problems; the lines above say which")
    }
    logger.lifecycle(said.trim().ifEmpty { "Markdown: clean." })
  }
}

/**
 * Parses every AsciiDoc document the way CI does, with Asciidoctor.js — the
 * same Asciidoctor the documentation site is rendered with, from
 * `package-lock.json` — and fails on a warning: a heading out of sequence, an
 * unterminated block, a duplicate anchor. A warning that does not fail is a
 * warning nobody reads, and GitHub renders a broken document without a word.
 *
 * Skipped, loudly, until `npm ci` has put Asciidoctor in `node_modules`, for
 * the same reason `markdownLint` is skipped without its linter: CI runs the
 * check regardless.
 */
val asciidocLint = tasks.register("asciidocLint") {
  group = "verification"
  description = "Parses every AsciiDoc document and fails on a warning, as CI does."

  val rootDir = layout.projectDirectory.asFile
  outputs.upToDateWhen { false }

  doLast {
    // A local function: one at the top of the script would drag the script
    // object into the task, which the configuration cache cannot store.
    fun documentationFiles(extension: String): List<File> {
      val ignored = setOf("build", ".git", ".gradle", "node_modules")
      return rootDir.walkTopDown()
        .onEnter { it == rootDir || (it.name !in ignored && !it.name.startsWith(".")) }
        .filter { it.isFile && it.extension == extension }
        .toList()
    }
    val asciidoctor = rootDir.resolve("node_modules/.bin/asciidoctor")
    if (!asciidoctor.canExecute()) {
      logger.warn(
        "asciidocLint: no Asciidoctor in node_modules, so the documents are unchecked here. " +
          "Run `npm ci`; CI checks them regardless.",
      )
      return@doLast
    }
    val documents = documentationFiles("adoc").map { it.relativeTo(rootDir).path }.sorted()
    val process =
      ProcessBuilder(
        listOf(asciidoctor.absolutePath, "--failure-level=WARN", "--out-file", "/dev/null") + documents,
      ).directory(rootDir)
        .redirectErrorStream(true)
        .start()
    val said = process.inputStream.bufferedReader().readText()
    if (process.waitFor() != 0) {
      logger.lifecycle(said)
      throw GradleException("AsciiDoc lint found problems; the lines above say which")
    }
    logger.lifecycle("AsciiDoc: ${documents.size} documents, clean.")
  }
}

/**
 * Validates the specification and every change to it with OpenSpec's own
 * checker, strictly: a requirement without a scenario, a scenario without WHEN
 * and THEN, a change that names a capability and has no delta for it. The
 * same command as CI's (`.github/workflows/ci.yml`), from `package-lock.json`.
 *
 * Skipped, loudly, until `npm ci` has run, like `asciidocLint`. OpenSpec's
 * anonymous usage reporting is switched off for the run: a build has no
 * business telling anyone it happened.
 */
val openspecValidate = tasks.register("openspecValidate") {
  group = "verification"
  description = "Validates every OpenSpec capability and change, strictly, as CI does."

  val rootDir = layout.projectDirectory.asFile
  outputs.upToDateWhen { false }

  doLast {
    val openspec = rootDir.resolve("node_modules/.bin/openspec")
    if (!openspec.canExecute()) {
      logger.warn(
        "openspecValidate: no OpenSpec in node_modules, so the specification is unchecked here. " +
          "Run `npm ci`; CI checks it regardless.",
      )
      return@doLast
    }
    val builder =
      ProcessBuilder(openspec.absolutePath, "validate", "--all", "--strict", "--no-interactive")
        .directory(rootDir)
        .redirectErrorStream(true)
    builder.environment()["OPENSPEC_TELEMETRY"] = "0"
    val process = builder.start()
    val said = process.inputStream.bufferedReader().readText()
    if (process.waitFor() != 0) {
      logger.lifecycle(said)
      throw GradleException("OpenSpec found problems; the lines above say which")
    }
    logger.lifecycle(said.trim().lines().lastOrNull { it.isNotBlank() } ?: "OpenSpec: valid.")
  }
}

/**
 * A relative link that points at nothing is a broken document, and the ones
 * that break are exactly the ones nobody clicks: a renamed file, a moved
 * heading, a `docs/` link written from the wrong directory. All three happened
 * while the design links were being repointed away from claude.ai.
 *
 * Only relative links are checked. External URLs need the network and would
 * turn an offline build into a failing one. Anchors are checked where the
 * site is built (`tools/build-docs.sh`), which is the one place the ids exist.
 */
val verifyDocsLinks = tasks.register("verifyDocsLinks") {
  group = "verification"
  description = "Checks that every relative link in the documentation points at something that exists."

  val rootDir = layout.projectDirectory.asFile
  outputs.upToDateWhen { false }

  doLast {
    // A local function: one at the top of the script would drag the script
    // object into the task, which the configuration cache cannot store.
    fun documentationFiles(extension: String): List<File> {
      val ignored = setOf("build", ".git", ".gradle", "node_modules")
      return rootDir.walkTopDown()
        .onEnter { it == rootDir || (it.name !in ignored && !it.name.startsWith(".")) }
        .filter { it.isFile && it.extension == extension }
        .toList()
    }

    // AsciiDoc: `xref:`, `link:`, `image:`, `image::` and `include::` name
    // their target right before the `[`; `<<file.adoc#id,text>>` is the other
    // spelling of an xref. Markdown: [text](target), images included — a
    // missing image is a broken document too.
    val asciidoc = Regex("""\b(?:xref|link|image|include)::?([^\s\[\]]+)\[|<<([^>,#\s]+\.adoc)""")
    val markdown = Regex("""\[[^]]*]\(([^)\s]+)(?:\s+"[^"]*")?\)""")
    val documents = documentationFiles("adoc") + documentationFiles("md")
    // Absolute URLs, anchors, mailto: and attribute references are not ours.
    val notOurs = Regex("""^(?:[a-z][a-z0-9+.-]*:|#|\{)""")

    val problems = documents.flatMap { file ->
      val pattern = if (file.extension == "adoc") asciidoc else markdown
      pattern.findAll(file.readText())
        .map { match -> match.groupValues.drop(1).first { it.isNotEmpty() } }
        .filterNot { notOurs.containsMatchIn(it) }
        .map { it.substringBefore('#') }
        .filter { it.isNotEmpty() }
        .filterNot { file.parentFile.resolve(it).exists() }
        .map { "${file.relativeTo(rootDir).path} -> $it" }
        .toList()
    }
    if (problems.isNotEmpty()) {
      error(
        "Broken relative links:\n" + problems.sorted().joinToString("\n") { "  - $it" }
      )
    }
    logger.lifecycle("Documentation links: ${documents.size} files, every relative link resolves.")
  }
}

/**
 * The coverage floor, enforced here because SonarQube cannot enforce half of it.
 *
 * `.claude/CLAUDE.md` asks for **function and branch** coverage, and for
 * neither to sink in a pull request. SonarQube's coverage model has only line
 * and condition counters — there is no method counter to import — so the
 * function figure reaches JaCoCo's reports and stops there. This task reads
 * those reports and holds both numbers to a floor.
 *
 * A floor rather than a comparison against `main`: the numbers live in
 * `gradle.properties`, so raising them is a visible line in a diff and lowering
 * them is an argument someone has to make in a pull request. A job that
 * recomputes `main`'s coverage to compare against would be slower, would only
 * work on CI, and would still need someone to notice the drop.
 *
 * Device-only modules are left out for the same reason SonarQube leaves them
 * out of the coverage figure: their tests cannot run here, so their number
 * would measure the runner rather than the code.
 */
/**
 * Files that need a device, inside modules that mostly do not.
 *
 * Whole modules are left out below; these are the stragglers — a composable
 * that can only be exercised by a real `Surface`, the one file that names the
 * physics engine. `ShakeToRoll.kt` used to be one; Robolectric drives it with
 * real sensor events now (`ShakeInputTest`), so it is measured like the rest. Excluding them by
 * name rather than excluding their modules keeps everything around them
 * measured, which is the point: the gap should be visible and small, not hidden
 * behind a directory (`.claude/CLAUDE.md`).
 *
 * Kept in step with sonar.coverage.exclusions, which lists the same files.
 * Static analysis still covers every one of them.
 */
val deviceOnlyFiles: Set<String> =
  setOf(
    "DiceTray.kt",
    "RollWiring.kt",
  )

val coverageReportFiles: List<File> =
  run {
    // Kept in step with sonar.coverage.exclusions: device-only modules cannot
    // run their tests here, so their figure would measure the runner.
    val deviceOnly = setOf("simulation/jolt", "render/filament")
    val rootDirectory = layout.projectDirectory.asFile
    subprojects
      .filterNot { deviceOnly.contains(it.projectDir.relativeTo(rootDirectory).path) }
      .flatMap { project ->
        listOf(
          "reports/jacoco/test/jacocoTestReport.xml",
          "reports/coverage/test/debug/report.xml",
        ).map { project.layout.buildDirectory.file(it).get().asFile }
      }
  }

val verifyCoverage = tasks.register("verifyCoverage") {
  group = "verification"
  description = "Checks that function and branch coverage stay at or above the floor."

  val minFunction = providers.gradleProperty("dinfinity.coverage.minFunction").get().toDouble()
  val minBranch = providers.gradleProperty("dinfinity.coverage.minBranch").get().toDouble()
  val candidates = coverageReportFiles

  // Captured into the task rather than read from the script inside `doLast`:
  // the configuration cache cannot serialise a reference back to the script.
  val excludedFiles = deviceOnlyFiles

  outputs.upToDateWhen { false }

  doLast {
    val reports = candidates.filter { it.isFile }
    if (reports.isEmpty()) {
      error("No JaCoCo report found. Run `./gradlew coverageReport` first.")
    }

    // A validating parser would fetch the report's DTD over the network, which
    // would make an offline build fail on a document it does not need.
    val factory =
      javax.xml.parsers.DocumentBuilderFactory.newInstance().apply {
        setFeature("http://apache.org/xml/features/nonvalidating/load-external-dtd", false)
        isValidating = false
      }
    val covered = mutableMapOf("METHOD" to 0, "BRANCH" to 0)
    val missed = mutableMapOf("METHOD" to 0, "BRANCH" to 0)
    reports.forEach { report ->
      // Summed class by class rather than read off the report's own totals,
      // because that is the only level at which a single device-only *file*
      // can be left out. JaCoCo gives every class its `sourcefilename`, which
      // is what `deviceOnlyFiles` matches on — the same names, for the same
      // reason, as sonar.coverage.exclusions.
      val classes = factory.newDocumentBuilder().parse(report).getElementsByTagName("class")
      for (index in 0 until classes.length) {
        val element = classes.item(index)
        val sourceFile = element.attributes.getNamedItem("sourcefilename")?.nodeValue
        if (sourceFile != null && excludedFiles.contains(sourceFile)) continue
        val counters = element.childNodes
        for (counter in 0 until counters.length) {
          val node = counters.item(counter)
          if (node.nodeName != "counter") continue
          val type = node.attributes.getNamedItem("type").nodeValue
          if (!covered.containsKey(type)) continue
          covered[type] = covered.getValue(type) + node.attributes.getNamedItem("covered").nodeValue.toInt()
          missed[type] = missed.getValue(type) + node.attributes.getNamedItem("missed").nodeValue.toInt()
        }
      }
    }

    val percentage = { type: String ->
      val total = covered.getValue(type) + missed.getValue(type)
      if (total == 0) 100.0 else 100.0 * covered.getValue(type) / total
    }
    val function = percentage("METHOD")
    val branch = percentage("BRANCH")
    val shortfall =
      buildList {
        if (function < minFunction) add("function %.1f%% is below the %.1f%% floor".format(function, minFunction))
        if (branch < minBranch) add("branch %.1f%% is below the %.1f%% floor".format(branch, minBranch))
      }
    if (shortfall.isNotEmpty()) {
      error(
        "Coverage has sunk:\n" + shortfall.joinToString("\n") { "  - $it" } +
          "\nWrite the tests in this pull request. Lowering the floor in " +
          "gradle.properties is an argument to make in the description, not a fix."
      )
    }
    logger.lifecycle(
      "Coverage: functions %.1f%% (floor %.1f), branches %.1f%% (floor %.1f), over %d reports."
        .format(function, minFunction, branch, minBranch, reports.size)
    )
  }
}

// Coverage can only be judged once every module has written its report.
subprojects {
  plugins.withId("jacoco") {
    verifyCoverage.configure { dependsOn(tasks.named("coverageReport")) }
  }
}

tasks.named("check") {
  dependsOn(
    verifyModuleGraph,
    verifyDocsIndex,
    verifyDocsLinks,
    markdownLint,
    asciidocLint,
    openspecValidate,
    verifySourcesTracked,
    verifyCoverage,
  )
  // build-logic is a separate, included build: nothing here reaches its tasks
  // unless it is asked for by name, so its linter and its own unit tests would
  // never run. `verifyTextIsAResource`'s scan lives there, and a check nobody
  // tested is a check that passes everything.
  dependsOn(gradle.includedBuild("build-logic").task(":ktlintCheckConventions"))
  dependsOn(gradle.includedBuild("build-logic").task(":test"))
}
