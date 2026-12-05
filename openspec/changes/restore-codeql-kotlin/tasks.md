## 1. Probe the bundle

- [ ] 1.1 On a branch `fix/codeql-kotlin`, uncomment the `java-kotlin` / `build-mode: manual` matrix entry in `.github/workflows/codeql.yml` and give that entry the build container (`ghcr.io/drehtuer/android`, the digest `ci.yml` pins) and `GRADLE_USER_HOME=/home/builder/.gradle`, leaving the `actions` entry on the runner — verified by the pull request's *Analyse java-kotlin* job getting past *Build for analysis* with no `KotlinVersionTooRecentError` in its log, and *Analyse actions* still green
- [ ] 1.2 If the extractor still refuses, record the bundle version and date the job reported (2.27.0 of 2026-09-16 was the last refusal) in this task and in `docs/STATUS.adoc`, close the pull request unmerged, and repeat 1.1 on the next `github/codeql-action` bump — verified by the job log quoted in the closed pull request

## 2. Land the analysis

- [ ] 2.1 Triage the first `java-kotlin` results with the `security-and-quality` suite: fix real findings in the same pull request, dismiss false positives in code scanning with a written reason — verified by the code-scanning page showing no open `/language:java-kotlin` alert without a fix or a dismissal reason, and by `./gradlew build test coverageReport lint detekt ktlintCheck` staying clean with function and branch coverage not below `main` (any fix comes with its test)
- [ ] 2.2 Replace the "java-kotlin is NOT analysed yet" comment in `codeql.yml` with one saying what the entry needs (build container, uncached compile) and why — verified by reading the workflow and `prek run --all-files` passing
- [ ] 2.3 Update `docs/build-setup.adoc`, "Continuous integration": the `codeql.yml` row says CodeQL covers the workflows and the app's Kotlin, and the paragraph on jobs that stay on the runner names only the `actions` scan — verified by `./gradlew asciidocLint verifyDocsLinks`
- [ ] 2.4 Check the job's wall time against `timeout-minutes: 60` on the merged pull request and on the next weekly scheduled run — verified by the two runs' durations in the Actions log

## Workflow follow-up

- Update `docs/STATUS.adoc` (drop the CodeQL caveat if one is listed; refresh *Last updated*).
- Archive this change in the pull request that finishes it.
