## 1. TalkBack on a real phone

- [ ] 1.1 Install a debug build on the Pixel 10a (`dinfinity-phone`, `./gradlew :app:installDebug`) and walk every screen in the menu, plus the editor, import screen, set details and the first-launch screen, with TalkBack: reading order matches the visual order, no announcement runs long or repeats, every control says what it does — verified by owner's verdict, with each fault listed in this task
- [ ] 1.2 Turn on TalkBack's screen curtain and use the tray blind: type a formula, hear the board, shake, hear the result and any earned throw, the shake prompt and a picked die — verified by owner's verdict that the roll can be followed by ear alone
- [ ] 1.3 Fix each fault found, with an `accessibility` delta where what a screen reader hears changes — verified by Robolectric semantics tests per fix and a second walk of the faulted screens on the phone
- [ ] 1.4 Update `docs/architecture.adoc` ("Accessibility") with what the walk established — verified by review

## 2. Targets and the sliders

- [ ] 2.1 Owner decides Open Question 3 (44 dp sliders) — verified by owner's verdict
- [ ] 2.2 If changed: replace `ColourPicker`'s sliders and remove the exception from `accessibility`' `Touch targets are at least 48 dp` through a delta — verified by a Robolectric test measuring 48 dp and the owner using the picker on the phone

## 3. Localisation (once a second language exists)

- [ ] 3.1 Owner decides Open Questions 1 and 2 (typed reasons; percent typography) — verified by owner's verdict
- [ ] 3.2 If typed reasons: give `ValidationMessage`, `core/collection`'s reader, `NotationReference` and the download and file helpers typed reasons, phrase them from string resources, and narrow the named exemptions in `TextIsAResource` — verified by JVM tests of each reason and Robolectric tests of the phrasing, `./gradlew check` clean, coverage not lower than `main`
- [ ] 3.3 Add the second language and relax `English only ships` through an `accessibility` delta — verified by a Robolectric test in that locale and an APK resource check

## 4. Store material

- [ ] 4.1 Write the Play Store metadata (title, short and full description, category, content rating) from `README.adoc`'s feature list — verified by owner's verdict
- [ ] 4.2 Take screenshots from the real app on the Pixel 10a, light and dark, roll screen mid-throw and with a result, outcome graph, saved rolls, statistics, face designer — verified by owner's verdict
- [ ] 4.3 Write the privacy statement (Open Question 4), link it from `README.adoc`'s documentation table — verified by owner's verdict and review that `README.adoc` lists it

## 5. Tag v1.0.0

- [ ] 5.1 Run the emulator and then the phone: `./gradlew connectedDebugAndroidTest` on `dinfinity-emulator` and on the Pixel 10a, every module's suite passing — verified by both runs' output
- [ ] 5.2 If the physics fingerprint differs from the last record's, run `tools/fairness.sh` on the Pixel 10a (100,000 throws a shape) and commit `fairness/record.txt` in the release PR — verified by a passing record whose fingerprint equals `./gradlew physicsFingerprint`
- [ ] 5.3 Set `version.txt` to `1.0.0` in the release PR (the workflow refuses a tag that disagrees with it), then build the release locally (`./gradlew assembleRelease`) and check it is R8-optimised, signed and named `dInfinityApp-1.0.0.apk` — verified by `apksigner verify` and the file name
- [ ] 5.4 Push the tag `v1.0.0` and watch the release workflow publish the APK, its SHA-256 and the documentation zip — verified by the workflow succeeding and the release page; never move or re-tag a published version

## Workflow follow-up

- Update `docs/STATUS.adoc` (phase, latest release `v1.0.0`, last device runs).
- Archive the change in the release pull request.
