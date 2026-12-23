# CLAUDE.md

Working notes for anyone changing this repository. `AGENTS.md` is a symlink to
this file, so Claude Code and Codex load the same rules. Keep it a router: one
line per doc and no status, which lives in each doc's Current state table. Keep
it under 32 KiB, the size Codex loads by default.

## What this is

**Discontinued on 2026-12-23.** The owner moved to a car of another make and no
longer develops, tests or supports the project; there is no car to verify
anything on. The repository stays public under MIT as a reference, with the
notice in `README.md` and on the download page. The rest of this file describes
the project as it stood when work stopped.

Denza Lab contains apps for a Denza / BYD head unit, the infrastructure around
them, and the research that made those apps possible. The tree has three broad
areas:

- **Apps** — Car ADB Gateway and Denza Apps are active; Denza Mirrors and Denza
  Gateway are frozen under `legacy/`.
- **Experiments** — host scripts in `tools/` and isolated on-device probes;
  historical Mirrors probes stay with the legacy source.
- **What we learned** — durable findings in `docs/` and parked code in
  `research/`.

The GitHub repository is `xor777/denza-lab`. An existing local checkout may
still use the historical `denza-gateway` directory name.

## Where to start

- [docs/project-map.md](docs/project-map.md) — structure and per-component status.
- [docs/feature-map.md](docs/feature-map.md) — what the driver sees (each tile, the strip,
  the instruments) → its code, panel, runtime, settings, docs, fixtures and tests. Start here
  when a task names a tile rather than a class.
- [docs/README.md](docs/README.md) — index of the findings docs.
- [docs/governance.md](docs/governance.md) — product/prototype/research lanes,
  where experiments live, promotion checklist, live-car debugging rules, the
  firmware behavior method, and how a findings doc is laid out.

Every findings doc opens with a **Current state** table (claim, status, section)
and a contents list. Read that first; then `rg -n '^#{2,3} ' <doc>` and
`sed -n 'a,bp'`. The docs are 40–240 KB, so never `cat` one whole.

## Read before touching

| You are changing | Read first |
| --- | --- |
| `ui/`, `design/`, `feature/trip`, `feature/cluster/dashboard` | [tools/design-canvas/luminofor/README.md](tools/design-canvas/luminofor/README.md) — the Luminofor design, normative: how to render a board and lay a `LuminoforFixtureActivity` screenshot over it with `compare.py`. [tools/design-canvas/README.md](tools/design-canvas/README.md) is the method and the boards before Luminofor. |
| `feature/vehicle`, `feature/cluster/dashboard`, `VehiclePageRenderer` | [docs/energy-display-contract.md](docs/energy-display-contract.md) — normative energy contract for the Contour and the car page. [docs/vehicle-data-findings.md](docs/vehicle-data-findings.md) — GNSS/IMU and the `autoservice` FID protocol. |
| `feature/split` | [docs/split-screen-product-contract.md](docs/split-screen-product-contract.md) — normative; wins over [docs/split-screen-findings.md](docs/split-screen-findings.md). The split pill's design: [tools/design-canvas/split-pill/README.md](tools/design-canvas/split-pill/README.md). |
| `feature/media`, `feature/defaultapps`, `feature/alice` | [docs/shortcuts-automation-findings.md](docs/shortcuts-automation-findings.md) — PersonBean roles and the normative steering-wheel Play/Pause contract. |
| `feature/cloud` | [docs/telematics/README.md](docs/telematics/README.md) — the car's own cloud client (`cloudmanager`) over Wi-Fi, the «Облако» tile, result codes. |
| `feature/diagnostics` | [docs/vehicle-diagnostics-architecture.md](docs/vehicle-diagnostics-architecture.md) — normative: the read-only whitelist, the resident shell helper and its line protocol, the ECU catalog, the scan engine, the acceptance order. What the car answers: [docs/vehicle-data-findings.md](docs/vehicle-data-findings.md), "Diagnostics and DTC". |
| `feature/hud`, `feature/fse`, `experiments/yandex-hud-module`, `libraries/hud-link` | [docs/hud-output-architecture.md](docs/hud-output-architecture.md) — normative: one writer per HUD, layers and fields → surfaces → mode, which app hosts the compositor. [docs/hud-projection-findings.md](docs/hud-projection-findings.md) — the HUD as a display and the working recipe on this car; [docs/fse-app-installation.md](docs/fse-app-installation.md) — installing on the passenger computer; [research/fse-firmware/README.md](research/fse-firmware/README.md), with BydHud's direct-drive internals (inactive on this car) in `bydhud-direct-drive.md` there. Turn-by-turn guidance: [docs/instrument-display-findings.md](docs/instrument-display-findings.md), "HUD turn-by-turn guidance". |
| `feature/cluster`, `feature/mirrors`, `feature/navigation` | [docs/instrument-display-findings.md](docs/instrument-display-findings.md) — cluster scene, Contour, Mirrors, navigation projection. |
| `feature/simulcast`, DiShare in `:dishare-bridge` | [docs/dishare-api-notes.md](docs/dishare-api-notes.md) |
| `feature/speaker` | [docs/speaker-lift-findings.md](docs/speaker-lift-findings.md) |
| `feature/locale` | [docs/system-language.md](docs/system-language.md) |
| `feature/weather` | [docs/weather-adapter-findings.md](docs/weather-adapter-findings.md) |
| `feature/adb`, `LocalAdbClient`, the startup gate | [docs/adb-authorization-recovery.md](docs/adb-authorization-recovery.md) |
| The spectrum analyser, audio capture | [docs/audio-capture-findings.md](docs/audio-capture-findings.md) |
| The car's own map | [docs/stock-map-findings.md](docs/stock-map-findings.md); our own data for it is in the private `xor777/amap-injector` |
| CarPlay | [docs/carplay-findings.md](docs/carplay-findings.md) |
| `:car-adb-gateway`, `platform/relay/`, `platform/downloads/`, `ops/ansible/` | [docs/car-adb-gateway-decision-log.md](docs/car-adb-gateway-decision-log.md) — a precondition for any change — and [docs/car-adb-gateway-architecture.md](docs/car-adb-gateway-architecture.md). |

Package paths are under `apps/denza-apps/src/main/java/dev/denza/apps/`.

## Firmware corpus (local, untracked)

[docs/firmware-corpus.md](docs/firmware-corpus.md) — the owner's two OTAs (in
`~/Dev/denza/firmware/`), everything already extracted and decompiled under `captures/` and
`reverse/`, the readers, where new copies and decompiles go, and the Python environment
(`.venv-firmware/`). Before extracting or decompiling anything, look it up:
`python3 tools/firmware_corpus.py find <name>`. `rg` skips the git-ignored `captures/` and
`reverse/`; search them with `rg --no-ignore`.

## Parked work

- Branches `stock-sender-parity` and `adas-odd-parity` — the map → ADAS (NOA) bridge:
  `libraries/adas-link`, `tools/adas_bridge`, `research/adas-bridge`, the ADAS probes and
  the ADAS overlay in the YandexHUD module, moved off main on 2026-11-01. Two separate
  experimental lines: YandexHUD builds 15 and 18–29 come from the first, 16–17 (ODD
  parity) from the second. Neither is merged anywhere: not main into them, not them
  into main or into each other.
- Branch `experiment/vehicle-voice-control` — a standalone vehicle remote (windows,
  doors, seats, shades, climate over ADB) with an offline Russian voice prototype,
  2026-10-16: `experiments/vehicle-control-probe` and its host tools. An experiment
  of its own, never merged into main.
- Branch `yangwang-u9` — Android 12 support for Denza Apps and a cloud-diagnostics
  export for a Yangwang U9 (DiLink 6.0), 2026-09-28. What that car answered is in
  [docs/telematics/other-vehicles.md](docs/telematics/other-vehicles.md).
- Branch `gh-pages` — the download page, written only by
  `platform/downloads/deploy_pages.sh`.

## The car

ADB serial `127.0.0.1:5555`, the same for every tool and doc. Car ADB Gateway
(`cag connect --watch`, LaunchAgent `ru.adbgw.cag`) serves it through `adbgw.ru`
from any network; until it takes the port, a legacy LAN tunnel may hold it.
`cag status` says which. Never `adb disconnect` it or kill its tunnel: other
sessions share it.

## Shell

- The shell is zsh: quote globs (`grep -r --include='*.kt'`) or use
  `rg -g '*.kt'`. An unquoted `*.kt` fails with "no matches found".
- `grep` is ugrep; a missing file is a warning, not an error.
- There is no `timeout` or `gtimeout`. Bound a command with
  `perl -e 'alarm shift; exec @ARGV' 20 <command>`.
- A word that starts with `=` is expanded as a command path: `echo =====` fails; quote it.

## Modules

The default build configures the products and the library they share:

| Gradle | Path | App id / namespace |
| --- | --- | --- |
| `:denza-apps` | `apps/denza-apps/` | `dev.denza.apps` (active consolidation app), depends on `:dishare-bridge` and `:hud-link` |
| `:dishare-bridge` | `libraries/dishare-bridge/` | `dev.denza.disharebridge` (library) |
| `:hud-link` | `libraries/hud-link/` | `dev.denza.hudlink` (library: the HUD's SOME/IP wire, compositor and session policy, and the stock HUD camera, plain Java 8, also compiled into the YandexHUD module) |
| `:car-adb-gateway` | `apps/car-adb-gateway/` | `ru.adbgw.gateway` (active product candidate) |

The on-device probes and the frozen legacy app are configured only when the
`experiments` Gradle property is set (`./gradlew -Pexperiments <task>`):

| Gradle | Path | App id / namespace |
| --- | --- | --- |
| `:denza-gateway` | `legacy/denza-gateway/` | `dev.denza.gateway` (legacy/maintenance-only) |
| `:night-vision-probe` | `experiments/night-vision-probe/` | `dev.denza.nightvision.probe` (isolated front-camera source evaluation) |
| `:audio-probe` | `experiments/audio-probe/` | `dev.denza.audio.probe` (isolated audio capture path evaluation) |
| `:display-probe` | `experiments/display-probe/` | `dev.denza.display.probe` (isolated app-owned display evaluation) |
| `:single-package-split-probe` | `experiments/single-package-split-probe/` | `dev.denza.singlepackage.probe` (disposable launcher-alias and same-package picker evaluation) |
| `:adb-rescue-probe` | `experiments/adb-rescue-probe/` | `dev.denza.adbrescue.probe` (second ADB identity for a car whose prompt never renders) |
| `:speaker-lift-yandex-probe` | `experiments/speaker-lift-yandex-probe/` | `dev.denza.speakerlift.yandexprobe` (disposable Yandex-open → stock LOCAL pulse evaluation) |
| `:personbean-provider-probe` | `experiments/personbean-provider-probe/` | `dev.denza.personbean.probe` (disposable app-UID PersonBean ContentResolver evaluation) |
| `:dicar-media-probe` | `experiments/dicar-media-probe/` | `dev.denza.dicarmedia.probe` (disposable app-UID car media service evaluation for the speaker lift) |
| `:split-events-probe` | `experiments/split-events-probe/` | `dev.denza.splitevents.probe` (disposable app-UID split area push, `homekey` and gate evaluation) |
| `:hud-frames-probe` | `experiments/hud-frames-probe/` | `dev.denza.hudframes.probe` (disposable moving-frames test of the HUD's picture slots and DiShare video) |
| `:hud-surfaces-probe` | `experiments/hud-surfaces-probe/` | `dev.denza.hudsurfaces.probe` (disposable parked test of the HUD's camera fields, a warning in the manoeuvre block and the SOME/IP session handover) |
| `:fse-hud-inspector` | `experiments/fse-hud-inspector/` | `dev.denza.fsehud.probe` (FSE snapshot/export and a manual 20-second local arhud Activity; no vehicle setters or DiShare) |
| `:avc-stock-probe` | `experiments/avc-stock-probe/` | `dev.denza.avcstock.probe` (disposable app-UID read and write of the stock AVC mode and turn-camera choice) |
| `:alice-wheel-probe` | `experiments/alice-wheel-probe/` | `dev.denza.alicewheel.probe` (disposable foreground-only Navigator Alice voice-key interception) |
| `:cluster-glow-probe` | `experiments/cluster-glow-probe/` | `dev.denza.clusterglow.probe` (disposable: the Contour's glow on the driver's display at a strength, shape and size picked on the head unit) |
| `:oversea-map-probe` | `experiments/oversea-map-probe/` | `dev.denza.overseamap.probe` (disposable: one saved stock-map frame without and with the `oversea=true` masks) |
| `:dipilot-adb-rescue` | `experiments/dipilot-adb-rescue/` | `dev.denza.dipilotkey.probe` (Dipilot's own ADB identity and one recovery button, for a car whose prompt never renders) |

The frozen Denza Mirrors source lives at `legacy/denza-mirrors/` and is not
included in the root Gradle build.

## Build

```bash
export JAVA_HOME=/opt/homebrew/opt/openjdk@17/libexec/openjdk.jdk/Contents/Home
export ANDROID_HOME=/opt/homebrew/share/android-commandlinetools

./gradlew :denza-apps:testDebugUnitTest :denza-apps:assembleDebug
./gradlew :dishare-bridge:testDebugUnitTest :hud-link:testDebugUnitTest
./gradlew :car-adb-gateway:testDebugUnitTest :car-adb-gateway:assembleDebug
```

Probes and the legacy app are not in the default build; ask for them with
the `experiments` property:

```bash
./gradlew -Pexperiments :adb-rescue-probe:testDebugUnitTest :adb-rescue-probe:assembleDebug
./gradlew -Pexperiments :night-vision-probe:assembleDebug
./gradlew -Pexperiments :denza-gateway:testDebugUnitTest :denza-gateway:assembleDebug
```

The parked «Сервис → Предупреждения машины» recorder is built in only with
`-Pwarnings` (`./gradlew -Pwarnings :denza-apps:assembleDebug`).

The same form works for every module in the second table above.

## Conventions

- Keep `…​.probe` code out of product dependencies. Denza Apps has no probe or
  Denza Mirrors dependency. The frozen standalone Mirrors source retains one
  documented historical product-to-probe exception.
- Product apps share car-access code only via `:dishare-bridge`, and the HUD's SOME/IP wire,
  compositor and session via `:hud-link`. `:hud-link` stays plain Java 8 with no dependencies:
  `tools/yandex_hud_build` compiles it into Navigator's dex with `javac --release 8`.
- Do not add features to `:denza-gateway`. Limit changes to maintenance or work
  required to retire it safely.
- New camera behavior belongs in `:denza-apps`; use
  `legacy/denza-mirrors/` only as a frozen historical reference.
- `:car-adb-gateway` is relay-only. Do not add a LAN listener or configurable
  relay without updating the CAG decision log first.
- Deploy `platform/relay/` only through `ops/ansible`; the `platform/downloads/` page goes to GitHub Pages
  with its `deploy_pages.sh`. Keep code/grant transitions locked,
  atomic, and covered by relay tests.
- New "poke the car" code goes to `tools/` (host) or a `…​.probe` package
  (on-device), never into a product package.
- Establish firmware behavior corpus-first: read the decompiled
  framework/SystemUI from this vehicle and read-only car dumps before a live
  install. Vendor controllers keep persistent state; a live run is a
  hypothesis test that starts from a documented reset, owned by exactly one
  session at a time. Full rules: `docs/governance.md`, "Firmware Behavior
  Method".
- UI work starts at the board, not at the screen. `tools/design-canvas/luminofor/`
  holds the design; render the board with its `shot.py` and put it beside a
  screenshot of the app before calling a screen finished. Numbers copied off a
  board are not the same as a screen that looks like it - the first cut matched
  every value and matched nothing that could be seen.
- When docs and implementation disagree, follow the code, manifests, and Gradle
  files, then correct the relevant page. A design board is the exception: it and
  the code are both normative, they are joined by `LuminoforSpecContractTest`,
  `LuminoforScreenContractTest`, `StripBoardContractTest`, `StripGeometryTest`,
  `ContourGeometryTest`, `ContourFrameBuilderTest` and
  `ContourFixturesContractTest`, and they move in one change or neither moves;
  a screen is finished when `luminofor/compare.py` finds its screenshot and its
  board agree to antialiasing.
  Energy is joined once more on top of that: `EnergyReadoutsTest` holds the
  cluster and the car page to one answer about every energy string either of them
  prints, and `VehicleLogReplayTest` holds the arithmetic to whatever
  `captures/vehicle-log/` records — files written by the host recorder
  `tools/vehicle_log.py` or by the car's own `VehicleCapture`, which the replay
  reads without knowing which of the two made them.
- Record durable findings in the closest existing doc, not only in chat. Create a
  new `.md` only when the topic has a durable owner. Parked code → `research/`.
  Update the doc's Current state table in the same change. When a finding
  overturns an earlier one, mark the earlier one where it stands
  (`docs/governance.md`, "Findings Documents"); a correction appended further
  down is not enough.
- Never commit APKs, reverse-engineered APKs, or large extracted binaries
  (`reverse/`, `captures/`, build outputs are git-ignored).
- Treat a `com.byd.avc` crash as an escalation alert. Capture
  `logcat -b crash -v time`, tell the user once, and continue safe in-scope work
  without repeating the suspected trigger until it is isolated.
