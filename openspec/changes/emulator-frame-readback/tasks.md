## 1. Re-check on today's emulator

- [ ] 1.1 Boot `dinfinity-emulator` (API 37 `google_atd`, decision 113) and run `./gradlew :render:filament:connectedDebugAndroidTest`; record whether the process aborts with `blitLow` / `cannot convert from 'float' to 'out mediump 4-component vector'` in logcat — verified by the run's output and `adb logcat`
- [ ] 1.2 If every test passes or skips cleanly: go to group 3 — verified by the run's output, 0 failed and no aborted process

## 2. If it still aborts: find the cause, then fix or skip

- [ ] 2.1 Bisect one variable at a time: Filament 1.76.1 against its predecessor, the room light (decision 89's cube) off, 4× MSAA off — verified by the emulator run with each, noting which removes the abort
- [ ] 2.2 If a change of ours removes it without changing the picture on the phone, make it — verified by the emulator suite passing and the `render/filament` device suite still passing on the Pixel 10a (`./gradlew :render:filament:connectedDebugAndroidTest`, 0 failed)
- [ ] 2.3 Otherwise add one shared software-backend assumption and apply it by name to each frame-reading test (`AtlasTextureTest`, `PrintedNumbersDeviceTest`, `FilamentStageTest`, `StudioLightDeviceTest`, `TableTextureDeviceTest`, `TableThumbnailDeviceTest`, `DieGlintDeviceTest`, `RenderGalleryTest`), with the reason in the message — verified by the emulator run finishing with those tests skipped and the rest passing, and the phone run with none skipped beyond the two opt-in ones
- [ ] 2.4 If the cause is upstream, file it with Filament or note the upgrade that fixes it in `docs/build-setup.adoc` — verified by the issue or release note linked there

## 3. Documents

- [ ] 3.1 Update `docs/build-setup.adoc` ("Drawn frames": the 2026-10-10 sentence) to what is true now — verified by `tools/build-docs.sh`
- [ ] 3.2 Remove "The emulator can no longer read a frame back" from `docs/STATUS.adoc`'s Known risks, or reword it as the documented skip — verified by reading the file in the PR

## Workflow follow-up

- Update `docs/STATUS.adoc` (Last device runs: the emulator's result).
- Archive the change in the pull request that finishes it.
