#!/usr/bin/env bash
#
# Runs the Step 5 physics harness on a device and prints its pass/fail table.
#
# Build, install, roll N times headlessly, pull the numbers back and score them
# against the targets in `openspec/changes/` (Steps 5.3 to 5.7). It works the same
# against the emulator that ships in this container and against the phone over
# wireless debugging — which is the point of it: a regression should be caught
# on the emulator, a minute away, before anybody reaches for a phone
# (docs/build-setup.adoc).
#
# `--rendered` runs the other half of a frame: the same throws drawn through the
# tray and Filament onto a real surface, from `render/filament`'s test APK, and
# scored on the frame rows only (openspec/changes/, Step 5.7).
#
# Nothing here decides anything. The comparison and the table are Kotlin, in
# `:simulation:harness`, and are tested on the JVM; the device renders the
# table into a file and this script prints it unchanged. A second copy of the
# comparison written in awk is exactly the thing that would eventually disagree
# with the one in the tests.
set -euo pipefail

root="$(cd "$(dirname "${BASH_SOURCE[0]}")/.." && pwd)"

# The test APK is self-instrumenting: `simulation/jolt` is a library, so its
# androidTest APK is the only APK in the run and its application id is the
# module's namespace with `.test` on the end.
package="de.drehtuer.dinfinity.simulation.jolt.test"
runner="androidx.test.runner.AndroidJUnitRunner"
harness_class="de.drehtuer.dinfinity.simulation.jolt.HarnessTest"
test_module="simulation/jolt"

# The rendered harness is the same idea one module up: `render/filament` owns
# the surface and Filament, so its androidTest APK is the one that can draw.
# One method of the class, because the other is the one-roll check the
# ordinary device suite runs, and it scores nothing.
rendered_package="de.drehtuer.dinfinity.render.filament.test"
rendered_class="de.drehtuer.dinfinity.render.filament.RenderedHarnessTest#aRunOfDrawnRollsMeetsTheFrameBudget"
rendered_module="render/filament"

# A rendered run draws every frame at the watched pace, so a roll takes as long
# as it takes to watch — about two seconds of 20d20. Twenty rolls is a few
# thousand frames, which is a p99 worth reading; a longer run is asked for.
rendered_rolls=20

rolls=1000
rolls_given=0
soak=""
frames=0
rendered=0
dice=20
shape="d20"
seed=1
label=""
table=""
rounding=""
release=""
friction=""
restitution=""
out="${root}/build/harness"
device="${ANDROID_SERIAL:-}"
build=1
capture=""

# What a capture records: the app itself, because the harness is headless and
# a video of a headless run is a video of the home screen. The application id
# is the namespace in app/build.gradle.kts, with no suffix.
app_package="de.drehtuer.dinfinity"
app_activity="de.drehtuer.dinfinity.MainActivity"

# screenrecord's own ceiling on --time-limit, and the reason a longer capture
# has to be asked for as several.
capture_max=180

usage() {
  cat >&2 <<'USAGE'
tools/harness.sh — run the physics harness on a device and score it.

  -d, --device <serial>  which device; default $ANDROID_SERIAL, or the only
                         one attached
  -n, --rolls <n>        how many throws (default 1000)
      --soak <duration>  roll for this long instead of a fixed number of
                         throws: 90, 90s, 5m or 1h. The throw under way when
                         the time runs out is finished, not cut short
      --frames           step each roll the way the screen does — one advance
                         per 60 Hz frame — and report what the frames cost.
                         A paced run takes as long as the dice really take
      --rendered         draw each roll onto a real surface the size of the
                         screen, through the tray and Filament, and score
                         what a frame costs: simulation and draw, and the
                         GPU's time where the driver reports it. Only the
                         frame rows are scored. Default 20 rolls; real time
  -c, --dice <n>         dice per throw (default 20)
  -s, --shape <name>     d20, icosahedron or 20 (default d20)
      --seed <n>         the run's base seed (default 1); one number replays
                         the whole run
      --table <id>       with --rendered: throw onto this built-in table look
                         (felt-green, felt-black, oak, dark-glass, plain)
                         instead of the plain physics-only one. A look
                         drawn from pictures has a material of its own
      --release <mm/s>    throw each roll from a hand at this speed once the
                         shake is over (decision 105), every way across the
                         tray, instead of the grid throw: 600 to 1600
      --rounding <share>  round every die's edges by this share of its size,
                         as a set file's edge_rounding would: 0.015 to 0.12
                         (default: the built-in 0.03)
      --friction <n>     the dice's friction: 0.1 to 1.0 (default 0.5)
      --restitution <n>  the dice's bounce: 0.0 to 0.8 (default 0.55)
  -l, --label <name>     what to call the run and its files (default 20d20)
  -o, --out <dir>        where to leave the pulled files
                         (default build/harness)
      --no-build         skip assembling and installing, and run what is
                         already on the device
      --capture <secs>   record the screen instead of scoring a run: install
                         and launch the app, record for this many seconds
                         (at most 180) while you roll, and pull the video
                         back. Nothing is scored — a video is for your eyes

Examples:

  dinfinity-emulator &                     # the middle tier, in this container
  dinfinity-await-device
  tools/harness.sh -n 200                  # a quick look before the phone

  dinfinity-phone                          # the reference device
  tools/harness.sh -n 10000                # the run Step 5.5 asks for
  tools/harness.sh -n 200 -c 100 -s d4     # the worst case there is
  tools/harness.sh --soak 5m               # soak mode: roll for five minutes
  tools/harness.sh --frames -n 50          # what a frame's simulation costs
  tools/harness.sh --rendered              # what a drawn frame costs (Step 5.7)
  tools/harness.sh --rendered -n 10 -c 100 -s d6 --table felt-green
                                           # the same on felt, drawn from pictures
  tools/harness.sh --capture 20            # twenty seconds of video to watch

The exit code is the verdict: zero when every target was met.
USAGE
}

fail() {
  echo "harness: $*" >&2
  exit 1
}

while [ "$#" -gt 0 ]; do
  case "$1" in
    -h | --help) usage; exit 0 ;;
    -d | --device) device="${2:?--device needs a serial}"; shift 2 ;;
    -n | --rolls) rolls="${2:?--rolls needs a number}"; rolls_given=1; shift 2 ;;
    --soak) soak="${2:?--soak needs a duration, such as 5m}"; shift 2 ;;
    --frames) frames=1; shift ;;
    --rendered) rendered=1; shift ;;
    --capture) capture="${2:?--capture needs a number of seconds}"; shift 2 ;;
    -c | --dice) dice="${2:?--dice needs a number}"; shift 2 ;;
    -s | --shape) shape="${2:?--shape needs a die}"; shift 2 ;;
    --seed) seed="${2:?--seed needs a number}"; shift 2 ;;
    -l | --label) label="${2:?--label needs a name}"; shift 2 ;;
    --table) table="${2:?--table needs a table look id, such as dark-glass}"; shift 2 ;;
    --release) release="${2:?--release needs a speed in mm/s, such as 1200}"; shift 2 ;;
    --rounding) rounding="${2:?--rounding needs a share of the size of a die, such as 0.12}"; shift 2 ;;
    --friction) friction="${2:?--friction needs a number, such as 0.6}"; shift 2 ;;
    --restitution) restitution="${2:?--restitution needs a number, such as 0.6}"; shift 2 ;;
    -o | --out) out="${2:?--out needs a directory}"; shift 2 ;;
    --no-build) build=0; shift ;;
    *) usage; fail "unknown argument: $1" ;;
  esac
done

# A rendered run is a different test in a different APK. It is always paced —
# the tray's own frame callback is what steps it — so --frames would say
# nothing, and a capture records the app rather than any run at all.
if [ "${rendered}" -eq 1 ]; then
  [ "${frames}" -eq 0 ] || fail "--rendered is already paced by the display; leave out --frames"
  [ -z "${capture}" ] || fail "--rendered scores a run and --capture records the app; ask for one at a time"
  package="${rendered_package}"
  harness_class="${rendered_class}"
  test_module="${rendered_module}"
  [ "${rolls_given}" -eq 1 ] || rolls="${rendered_rolls}"
fi
# A look is what a frame costs to *draw*; the headless harness draws nothing,
# so a table there would be a flag that changed nothing it measures.
[ -z "${table}" ] || [ "${rendered}" -eq 1 ] || fail "--table chooses what --rendered draws on; add --rendered"

command -v adb > /dev/null 2>&1 || fail "there is no adb here; this runs inside the devcontainer (docs/build-setup.adoc)"

# Which device. Naming one is only necessary when both a phone and the emulator
# are attached, which is a real and easy situation to be in — and an adb
# command that does not choose fails outright when two are (docs/build-setup.adoc).
if [ -z "${device}" ]; then
  attached=()
  while read -r serial; do
    [ -n "${serial}" ] && attached+=("${serial}")
  done < <(adb devices | awk '$2 == "device" { print $1 }')

  case "${#attached[@]}" in
    0) fail "nothing is attached. Start the emulator with 'dinfinity-emulator &', or attach the phone with 'dinfinity-phone'" ;;
    1) device="${attached[0]}" ;;
    *) fail "more than one device is attached (${attached[*]}); choose one with --device or ANDROID_SERIAL" ;;
  esac
fi

property() {
  adb -s "${device}" shell getprop "$1" 2> /dev/null | tr -d '\r'
}

model="$(property ro.product.model)"
api="$(property ro.build.version.sdk)"
abi="$(property ro.product.cpu.abi)"
[ -n "${model}" ] || fail "${device} did not answer; is it still attached?"

echo "Device:  ${model} (${device}), API ${api}, ${abi}"

# A capture is not a run: it installs the app, starts it, records the screen
# while somebody rolls, and pulls the video back. It scores nothing, because
# what it is for is the half of Step 5 no scorecard can answer — whether the
# dice look like dice (`.claude/CLAUDE.md`, "Testing").
if [ -n "${capture}" ]; then
  case "${capture}" in
    '' | *[!0-9]*) fail "--capture takes a number of seconds, not '${capture}'" ;;
  esac
  [ "${capture}" -gt 0 ] || fail "--capture needs a number of seconds greater than zero"
  [ "${capture}" -le "${capture_max}" ] ||
    fail "screenrecord stops at ${capture_max} s; ask for that or run it again for the rest"

  if [ "${build}" -eq 1 ]; then
    echo "Building the app…"
    "${root}/gradlew" --console=plain -p "${root}" :app:assembleDebug

    app_apk="$(find "${root}/app/build/outputs/apk/debug" -name '*.apk' -print -quit 2> /dev/null || true)"
    [ -n "${app_apk}" ] || fail "no debug APK was built; look above for why"

    echo "Installing $(basename "${app_apk}")…"
    adb -s "${device}" install -r -g "${app_apk}" > /dev/null
  fi

  capture_name="harness-${label:-capture}.mp4"
  remote_capture="/sdcard/${capture_name}"
  adb -s "${device}" shell "rm -f ${remote_capture}" > /dev/null 2>&1 || true
  adb -s "${device}" shell am start -n "${app_package}/${app_activity}" > /dev/null

  echo
  echo "Recording ${capture} s — roll now. The video runs at whatever the panel does,"
  echo "which is 60 fps on the Pixel 10a unless something has throttled it."
  # --bit-rate rather than the 4 Mbps default: dice at 60 fps are exactly the
  # thing a low bit rate smears, and the video is for looking at.
  adb -s "${device}" shell screenrecord --bit-rate 16M --time-limit "${capture}" "${remote_capture}"

  mkdir -p "${out}"
  adb -s "${device}" pull "${remote_capture}" "${out}/" > /dev/null ||
    fail "the recording could not be pulled back; is ${remote_capture} there?"
  adb -s "${device}" shell "rm -f ${remote_capture}" > /dev/null 2>&1 || true

  echo
  echo "Video:   ${out}/${capture_name}"
  echo "Nothing was scored: a capture is for the eye, not for the scorecard."
  exit 0
fi

if [ -n "${soak}" ]; then
  echo "Run:     ${soak} of rolling ${dice}${shape}, seed ${seed}"
else
  echo "Run:     ${rolls} rolls of ${dice}${shape}, seed ${seed}"
fi
[ -n "${table}" ] && echo "Table:   ${table}"
[ -n "${rounding}" ] && echo "Edges:   ${rounding} of the size"
[ -n "${release}" ] && echo "Release: from a hand at ${release} mm/s"
[ -n "${friction}" ] && echo "Grip:    friction ${friction}"
[ -n "${restitution}" ] && echo "Bounce:  restitution ${restitution}"
[ "${frames}" -eq 1 ] && echo "Frames:  each roll stepped at 60 fps and timed; this runs in real time"
[ "${rendered}" -eq 1 ] &&
  echo "Frames:  each roll drawn on a screen-sized surface at the watched pace and timed; this runs in real time"

if [ "${build}" -eq 1 ]; then
  echo "Building the test APK…"
  "${root}/gradlew" --console=plain -p "${root}" ":${test_module//\//:}:assembleDebugAndroidTest"

  apk="$(find "${root}/${test_module}/build/outputs/apk/androidTest/debug" -name '*.apk' -print -quit 2> /dev/null || true)"
  [ -n "${apk}" ] || fail "no androidTest APK was built; look above for why"

  echo "Installing $(basename "${apk}")…"
  # -t allows a test APK, -r replaces one already there, and -g grants what the
  # manifest asks for so nothing stops to ask a person.
  adb -s "${device}" install -r -t -g "${apk}" > /dev/null
fi

# Where the run leaves its two files. External rather than internal so they can
# be pulled without root: an app may always read and write its own directory
# under Android/data, and adb may always reach it.
remote_dir="/sdcard/Android/data/${package}/files"

# Anything left from a previous run goes first. Otherwise a run that crashes
# before it writes leaves the last run's table to be printed as if it were this
# one's, which is the worst way for a harness to be wrong.
adb -s "${device}" shell "rm -f ${remote_dir}/harness-*" > /dev/null 2>&1 || true

arguments=(
  -e class "${harness_class}"
  -e harness.rolls "${rolls}"
  -e harness.dice "${dice}"
  -e harness.shape "${shape}"
  -e harness.seed "${seed}"
)
# The roll count goes along either way and the device ignores it when a soak is
# asked for, which is `RunLength.from`'s rule rather than this script's: one
# place decides what a run was asked for (docs/architecture.adoc, decision 53).
[ -n "${soak}" ] && arguments+=(-e harness.soak "${soak}")
[ "${frames}" -eq 1 ] && arguments+=(-e harness.frames 1)
[ -n "${label}" ] && arguments+=(-e harness.label "${label}")
[ -n "${table}" ] && arguments+=(-e harness.table "${table}")
[ -n "${rounding}" ] && arguments+=(-e harness.edgeRounding "${rounding}")
[ -n "${release}" ] && arguments+=(-e harness.release "${release}")
[ -n "${friction}" ] && arguments+=(-e harness.friction "${friction}")
[ -n "${restitution}" ] && arguments+=(-e harness.restitution "${restitution}")

echo "Rolling…"
# Anything an earlier run left on the device goes first. The run is scored from
# the files it wrote, and a file it did not write is a different run's answer:
# with labels in play — `--soak` names its own — the folder accumulates them,
# and the verdict below would happily read a PASS out of one of them.
adb -s "${device}" shell "rm -f ${remote_dir}/harness-*" > /dev/null 2>&1 || true

# `am instrument` rather than `connectedDebugAndroidTest`, and the verdict
# comes from what the run wrote rather than from either of them: AGP cannot
# pass a run on a device whose serial contains a colon, which is every phone
# attached over wireless debugging (docs/architecture.adoc, decision 19).
set +e
adb -s "${device}" shell am instrument -w "${arguments[@]}" "${package}/${runner}"
instrumentation=$?
set -e

mkdir -p "${out}"
# Only what *this* run wrote, by name. The out folder keeps every run ever
# made — which is the point of `-l` — so "every table in the folder" would
# print a run from last week and, below, could read its verdict.
tables=()
while read -r remote; do
  [ -n "${remote}" ] || continue
  adb -s "${device}" pull "${remote}" "${out}/" > /dev/null 2>&1 || continue
  case "${remote}" in
    *.txt) tables+=("${out}/$(basename "${remote}")") ;;
  esac
done < <(adb -s "${device}" shell "ls ${remote_dir}/harness-* 2> /dev/null" | tr -d '\r')

if [ "${#tables[@]}" -eq 0 ]; then
  fail "the run left no scorecard behind (am instrument exited ${instrumentation}); the output above says why"
fi

echo
for table in "${tables[@]}"; do
  cat "${table}"
done
echo
echo "Files:   ${out}"

# The verdict is the line the Kotlin wrote, and nothing here second-guesses it.
if grep -qh 'HARNESS VERDICT: PASS' "${tables[@]}"; then
  exit 0
fi
exit 1
