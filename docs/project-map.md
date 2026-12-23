# Project Map

This repository is a small monorepo: Android apps at different lifecycle stages,
one shared library, remote-access infrastructure, and research/tooling areas.
The repository is **Denza Lab** (`xor777/denza-lab`). An existing local checkout
may still use the historical `denza-gateway` directory name.

**Discontinued on 2026-12-23:** the owner changed car make and no longer develops
or supports the project. The statuses below are the ones each component had when
work stopped.

## Apps

| Path | APK / product | Purpose | Status |
| --- | --- | --- | --- |
| `legacy/denza-gateway/` | `denza-gateway` | SSH gateway from the car LAN to local ADB endpoints on the head unit. | **Legacy.** Maintenance-only; do not add features. Car ADB Gateway supersedes it for new remote-access work. |
| `legacy/denza-mirrors/` | `denza-mirrors` | Original driver-display side-camera enlargement. | **Legacy.** Frozen hardware-verified reference, removed from the root Gradle build after the accepted Denza Apps mirror scenarios were verified on the car. |
| `apps/denza-apps/` | `denza-apps` | Simulcast, side-camera mirrors, navigation and HUD guidance, explicit stock-IVI split sessions, Contour instruments (drawn as Luminofor since 2026-09-23), a bottom trip/spectrum strip, native weather adaptation, passenger-screen app installation, Shortcuts default-app role selection, a hidden stock-settings Russian locale toggle, and the car's cloud link over Wi-Fi («Облако», built 2026-09-23, not yet on the car). | **Active.** Version `0.6.1`; one installed APK contains the ordinary Denza Apps launcher and the toggle-controlled Split Screen alias and picker. Compose landscape shell, self-recovery, one display resolver, and one shared cluster scene. Mirror cycles, selectable navigation layouts, HUD guidance, trip inputs, native weather refresh, the former contextual split route, and FSE installation have been exercised on the author's car. The rebuilt Split Screen core was partially accepted live on 2026-09-18; see "A narrated live session, mapped to the logs (2026-09-18)" in [split-screen-findings.md](split-screen-findings.md), and section 12 of [split-screen-product-contract.md](split-screen-product-contract.md) for the protocol that is still owed. Shortcuts roles store the selected application directly; update recovery is deferred after the single-package navigation proxy failed live routing. The latest Mirrors cancellation fix and startup-notification change have focused live checks; the wider reversal/same-side/stress matrix remains open. Signal-hub delivery hardening has host-only validation. See [instrument-display-findings.md](instrument-display-findings.md) and [vehicle-data-findings.md](vehicle-data-findings.md) for the exact build boundaries. |
| `apps/car-adb-gateway/` | `car-adb-gateway` | Generic relay-only remote ADB gateway. Fixed `adbgw.ru`, one trusted computer, background recovery, no LAN listener. | Product candidate. The full chain (enrollment, tunnel, pairing, `cag connect`, `adb shell`) works end to end through `adbgw.ru` on an Android 15 emulator and on the owner's DiLink 5.1 since 2026-10-26; a wake from sleep, the API matrix and the soak remain. |

## Shared Android Modules

| Path | Purpose | Rules |
| --- | --- | --- |
| `libraries/dishare-bridge/` | Raw DiShare binder bridge used by `denza-apps` for screen discovery and starting/stopping shares. | Keep API notes in `docs/dishare-api-notes.md` aligned with transaction behavior. With `libraries/hud-link/`, the only place product apps may share car-access code. |
| `libraries/hud-link/` | The HUD's SOME/IP wire (Binder calls to the stock service, the protobuf writer, the road packet's field numbers, the map frame) and its one writer: the compositor (`HudScene`, the placement table `HudRole`), the session policy (`HudSession`) and `HudOutput`, which runs them on an Android thread. `denza-apps` writes to the HUD only through it; the YandexHUD module compiles it in (`tools/yandex_hud_build/`) and still keeps its own session until stage 3. | Plain Java 8, no Kotlin or AndroidX: it ends up inside Navigator's dex. Decisions stay apart from Canvas and Binder so they run on the JVM. Normative: `docs/hud-output-architecture.md`. |

## Supporting Areas

None of the `experiments/` modules below is in the default Gradle build; each is
configured only under the `experiments` property, as "Build Outputs" describes.

| Path | Purpose | Rules |
| --- | --- | --- |
| `docs/` | Stable project knowledge, decisions, and investigation summaries. | Update when behavior, commands, or known limitations change. |
| `platform/relay/` | Car ADB Gateway relay state engine and restricted SSH/PAM commands. | Deploy only through `ops/ansible`; state updates must remain locked, atomic, and idempotent. |
| `platform/downloads/` | The download page on GitHub Pages; it lists the newest GitHub release of Denza Apps, Yandex HUD and HUD Speed Mod (CAG-015). | Deploy with `deploy_pages.sh`; publish APKs as GitHub releases by tag prefix. |
| `platform/cli/` | Cross-platform `cag` developer CLI for macOS/Linux. | Do not edit user SSH config; keep relay and vehicle host-key pinning strict. |
| `ops/ansible/` | Repeatable relay host provisioning and verification. | Never place private keys/passwords in inventory; verify before any live deploy. |
| `tools/` | Host-side scripts for one-off live experiments, including isolated FSE cross-device probes. | Promotion into an app follows `docs/governance.md`. Passenger-screen findings belong in `docs/fse-app-installation.md`. |
| `experiments/night-vision-probe/` | Short-lived, host-driven front-camera source evaluation APK; the directory keeps its historical working name. | Research only. The AVC picture is a wide-angle parking-camera composition with little useful detail at distance. |
| `experiments/audio-probe/` | Short-lived, host-driven evaluation of audio capture paths for a spectrum analyser. | Research only, question answered. `Visualizer` on session 0 reads other apps' audio; `AudioPlaybackCapture` returns silence. See [audio-capture-findings.md](audio-capture-findings.md). |
| `experiments/single-package-split-probe/` | Disposable evaluation of one APK exposing a permanent control icon, a toggle-controlled split icon, and an INFO picker. | Research only. Launcher alias toggling, two same-component picker tasks, control isolation, close, and cold reopen are live-proven. Firmware pair persistence is not usable for restore. See [split-screen-findings.md](split-screen-findings.md). |
| `experiments/speaker-lift-yandex-probe/` | No-Activity normal-UID APK that observes entry into Yandex Music and issues the verified one-second stock MediaCenter LOCAL pulse. | Superseded: the product lever is the playback report `0x43E0000A` (contract v2, 2026-09-04), not this LOCAL pulse; kept as a record. See [speaker-lift-findings.md](speaker-lift-findings.md). |
| `experiments/display-probe/` | Short-lived evaluation of hosting another app on a display this app owns. | Research only, question answered. A MediaProjection-created public display accepts third-party activities and touch; it cannot be trusted, so windows on it are not focusable. See [split-screen-findings.md](split-screen-findings.md). |
| `experiments/adb-rescue-probe/` | A second ADB identity, for a car whose authorization prompt never renders and whose owner is the only person who can reach it. Reads what any app may read, can spend its own prompt slot, and once trusted drains the queue that holds Denza Apps' request. | Research only, question answered. Run live 2026-08-29: eight public-key submissions on a car with `adb_enabled = 1` and adbd listening produced no authorization dialog, which establishes the failure as system-side and not Denza Apps. It never reads or clicks the system dialog, and never clears Denza Apps' data. See [adb-authorization-recovery.md](adb-authorization-recovery.md). |
| `experiments/personbean-provider-probe/` | Disposable evaluation of what an ordinary app UID can do with `content://com.byd.autovoice/PersonBean` without ADB. | Research only, question answered. Read, write and a shell-verified restore all work from the app UID in about 2 ms; `ContentObserver` delivers nothing, so a reader re-reads instead of observing. See [shortcuts-automation-findings.md](shortcuts-automation-findings.md). |
| `experiments/dicar-media-probe/` | Disposable evaluation of the car's own media service from an app UID, as the instrument for the speaker-lift playback report. | Research only. An app UID that requests no permission gets a live `ICarMediaService` handle (Z9GT, 2026-09-03); the amplifier's reaction is what a Z9GT cannot settle. See [speaker-lift-findings.md](speaker-lift-findings.md). |
| `experiments/split-events-probe/` | Disposable evaluation of the firmware split signals from an app UID: the area push, the `homekey` broadcast and the gate transaction. | Research only, question answered. All three work with no permission and no ADB (2026-09-23): `homekey` +9 ms after the key, the area push +0.1 s, a gate flip 1 ms. See [split-screen-findings.md](split-screen-findings.md). |
| `experiments/alice-wheel-probe/` | Disposable ordinary-UID voice-key interception and Navigator microphone click, only with Navigator focused. | Research only, basic cases passed 2026-10-11. Probe removed; `feature/alice/` uses the shared service. Build 70 reveals hidden route controls with one speed-indicator touch. Build 73 selects Navigator whenever visible on display 0, including an unfocused split pane beside any app, with Denza Apps in the background. Physical `320` opens Alice with sustained MIC; a completely hidden Navigator leaves stock BYD. See [shortcuts-automation-findings.md](shortcuts-automation-findings.md#visible-navigator-in-split-screen). |
| `experiments/avc-stock-probe/` | Disposable evaluation of the stock AVC's exported Messenger from an app UID: its current mode (`what=35`) and the owner's turn-camera choice (`what=1011`/`1013`). | Research only. Read works with no permission (2026-09-23: bind 23 ms, answers 6–11 ms). See [instrument-display-findings.md](instrument-display-findings.md), "The stock turn-signal camera, read from the firmware". |
| `experiments/fse-hud-inspector/` | FSE HUD snapshot/export and explicit 20-second local arhud drawing probe. | 0.2.1 live: own 1280×640 window, 397 draws/frame callbacks, normal timeout; owner saw no change on the glass. 0.2.2 access/hash export update confirmed by stock installer; first report pending. BYDAuto access denied; no vehicle setters or DiShare. See [direct probe](hud-projection-findings.md#fse-local-probe) and [Cross research](hud-projection-findings.md#hud-cross-input-candidate). |
| `experiments/hud-frames-probe/` | Disposable moving-frames test of the HUD's picture slots and DiShare video, with separate activities for the street field and the native lane slot. | Research only. On the N9 (2026-10-16) an arbitrary field-8 PNG showed and all native street names stayed blank; transport `ret=0` proves acceptance, not a visible result. The field IDs still to show are listed in [instrument-display-findings.md](instrument-display-findings.md), "Still to do". See [module](../experiments/hud-frames-probe/README.md) and [hud-projection-findings.md](hud-projection-findings.md). |
| `experiments/hud-surfaces-probe/` | Disposable parked test of the HUD's camera fields, a warning in the manoeuvre block, the SOME/IP session handover and a picture in the lane window. | Research only; removed from the car on 2026-10-18. Its README maps each possible observation to a decision in [hud-output-architecture.md](hud-output-architecture.md). |
| `experiments/cluster-glow-probe/` | Disposable: the Contour's glow on the driver's display at a strength, shape and size picked on the head unit. | Question answered 2026-10-20: ×6 and size ×1.6 went into `spec.json`. Too bright on the road, so on 2026-10-26 the glow became `0.65·(P / span)^1.5` with radius 442; the probe's ×1 is that curve. See [module](../experiments/cluster-glow-probe/README.md) and [instrument-display-findings.md](instrument-display-findings.md). |
| `experiments/oversea-map-probe/` | Disposable side-by-side of one saved stock-map frame without and with the `oversea=true` masks from `cluster_hmi.pck`. | Closed 2026-10-18: built and checked on display 0, but it showed a gradient on an empty frame where the owner expected a map; the stock map was restored. See [module](../experiments/oversea-map-probe/README.md) and [adas-operating-limits.md](adas-operating-limits.md). |
| `experiments/dipilot-adb-rescue/` | Isolated APK that recovers ADB authorization with Dipilot's own identity, for a car whose prompt never renders; one recovery button. | Research only. 0.3.0 ran on the car 2026-10-09: Dipilot shell works, its service bound and inspected accessible trees; no dialog approval or queue recovery established. Key material stays untracked. See [adb-authorization-recovery.md](adb-authorization-recovery.md#dipilot-identity-rescue-local-review-2026-10-08). |
| `experiments/ads-version-probe/` | Bounded shell-UID read of the ADS controller's versions (request `0x712`, reply `0x71A`) and a separate DoIP reader; dex run through `app_process`, not a Gradle module. | Live 2026-10-18: six version answers, the configuration identity and 4.14.07 confirmed; no speed-ceiling parameter found. See [module](../experiments/ads-version-probe/README.md) and [adas-operating-limits.md](adas-operating-limits.md). |
| `experiments/hud-speed-module/` | Adapter embedded in the reviewed upstream HUD Speed 79.0 by `tools/hud_speed_build/`: hooks in its MainService pass warnings to Denza Apps, which draws the card. Not a Gradle module. | Published as HUD Speed Mod; emulator and JVM checks pass. The projector on this car, live detections and sleep/wake are not accepted. See [module](../experiments/hud-speed-module/README.md) and [hud-output-architecture.md](hud-output-architecture.md#hud-out-radar-adapter). |
| `experiments/yandex-hud-module/` | Java renderer embedded in the pinned Navigator debug APK by `tools/yandex_hud_build/`; separate MapKit scene, automatic route/background lifecycle and Binder/SOME-IP output. No product dependency. | Emulator verified 2026-10-14: foreground/background 9.76/9.90 fps, receiver death/rebind, triple clear and repeated stop; glass design v3 (contrast palette, own lanes, road events, manoeuvre arrows) re-accepted at 9.65/9.93 fps. Own experimental signer; no runtime Frida or screen capture. Not installed on the car; disable the other HUD sender and plan original-app restoration before a trial. See [module](../experiments/yandex-hud-module/README.md) and [HUD findings](hud-projection-findings.md#hud-yandex-embedded). |
| `research/yandex-hud-renderer/` | Independent 300×180 MapKit window inside Navigator. `hud-scene.js` is the design source for the embedded module (v3: contrast palette, red-orange cursor, own lane glyphs, road-event icons). Includes an 18-situation browser stand; primary UI stays open. Host runner: `tools/yandex_hud_renderer_probe.py`. | Emulator experiment, 2026-10-14: profiled/refactored to 9.93 fps (298 frames / 30 s), active preparation 16 ms median / 32 ms p95; main thread 8 / 12 ms. Three start/stop cycles and cancellation checked; initial frame stalls and car performance remain open. Requires process instrumentation; not an ordinary companion APK or a car-tested feature. See [HUD findings](hud-projection-findings.md#hud-yandex-independent-renderer). |
| `research/` | Parked experiments, deprecated modules, and the firmware readers (`research/split-firmware/`, `research/telematics-firmware/`, `research/fse-firmware/`), all outside product builds. | Failed or permission-blocked probes live here instead of app source. Current parked examples are `research/simulcast-aliases/`, `research/vehicle-events/`, `research/navigationbar-control-extension/` and `research/media-focus/` (the wheel pause's audio-focus helper, parked 2026-10-09). |
| `reverse/` | Local reverse-engineering input/output, often large. | APKs and extracted binaries must stay untracked. |

## How to read this repository

For current behavior, start with the implementation:

- Gradle modules live in `settings.gradle.kts`.
- App ids, exported components, and product/probe grouping live in each
  `AndroidManifest.xml`.
- Package boundaries define product vs on-device research code. The historical
  `dev.denza.mirrors` / `dev.denza.mirrors.probe` split is frozen under
  `legacy/denza-mirrors/`.
- CarPlay hardware, stock-software, Fission-boundary, and third-party MFi
  evidence lives in [docs/carplay-findings.md](carplay-findings.md).
- Docs explain direction and preserve field findings. If a page has drifted,
  correct that page instead of adding another status file.

`reverse/` and `captures/` are untracked local workbenches. `reverse/` holds the
older raw APKs and JADX outputs; the 2026-09 OTA extractions and decompiles live
under `captures/<topic>-firmware-<date>/`, listed in `CLAUDE.md`, "Firmware
corpus". Move only distilled, reusable conclusions into the nearest existing doc.

## Where experiments live

Car experiments have a predictable home:

- **Host-side probes** → `tools/` (shell/python scripts run from the laptop).
- **On-device probes for an existing product's domain** → an isolated
  `…​.probe` subpackage of that product module. Historical Mirrors probes remain
  frozen under `legacy/denza-mirrors/`.
- **Parked / non-built code** → `research/<topic>/` with a README explaining why
  it is not built.

Rule of thumb: keep `…​.probe` code out of product dependencies. Denza Apps has
no dependency on the frozen Mirrors source.
Legacy Denza Mirrors retains one historical violation:
`SideCameraOverlayMonitorService` can drive the experimental
`HudDiShareActivity` HUD path. Do not copy that dependency into active code.

When poking expands to a genuinely different area (not camera/DiShare), promote
the relevant probes into a dedicated experiment module rather than reviving the
legacy Denza Mirrors app.

## Component Inventory

### `legacy/denza-gateway/` (`denza-gateway`)

| Component | Status |
| --- | --- |
| `MainActivity`, `GatewayService`, `SshGatewayServer` | Product path for LAN SSH forwarding to local ADB. |
| `AdbProbe`, `ProbePlan`, `ForwardingPolicy` | Product support code with unit tests. |

### `apps/car-adb-gateway/` (`car-adb-gateway`)

| Component | Status |
| --- | --- |
| `GatewayService`, `GatewaySupervisor`, `GatewayBootReceiver` | `specialUse` foreground lifecycle, independent ADB/relay recovery, boot and package-update restart. |
| `InnerGatewayServer`, `AdbProxyChannel`, `RelayClient` | Loopback-only end-to-end SSH, fixed relay pin, one-computer pairing and relay tunnel; the computer's ADB reaches adbd through the app's approved key (CAG-016). `GatewayChainIntegrationTest` runs the whole chain in the JVM. |
| `AdbEndpointDetector`, `AdbProvisioner` | Smart/raw endpoint discovery with own-IPv4 fallback; the app's ADB key is offered once per explicit request, background checks are passive (CAG-017). |
| `MainActivity`, `GatewayScreens`, `ConnectionChain`, `GatewayTheme` | The car's dark kit in Luminofor's language: the «Машина — Сервер — Компьютер» chain with lit links and activity pulses, onboarding, pair/replace, persistent switch-off, the «Сведения» sheet. Stateless screens; the debug `ScreenFixtureActivity` renders 17 scenes. |

### `platform/relay/` and `platform/cli/`

| Component | Status |
| --- | --- |
| `platform/relay/cag_state.py` + wrappers | Atomic state, expiring codes, source lockout, device enrollment, pending/commit replacement, dynamic restricted keys, per-vehicle disconnect, `lock-check`. Provisioned on `adbgw.ru` through Ansible; live-verified 2026-10-26 (64 checks). |
| `platform/cli/cmd/cag` | Go client for `pair`, `connect`, ADB execution, `status`, and `disconnect`; used live against `adbgw.ru` on macOS on 2026-10-26. |

### `legacy/denza-mirrors/` (`denza-mirrors`, frozen)

Product package `dev.denza.mirrors`:

| Component | Status |
| --- | --- |
| `MainActivity` | Product UI for Denza Mirrors (was `ProjectionProbeActivity`). |
| `SideCameraOverlayMonitorService`, `SideCameraBootReceiver` | Historical dashboard camera monitor path. |
| `AvcAidlDashActivity` | Historical dashboard AVC display path. |
| `LocalAdbClient`, `AdbKeyStore` | Required support for local ADB commands from the app. |

Research package `dev.denza.mirrors.probe` (not product; promote before relying):

| Component | Status |
| --- | --- |
| `HudDiShareActivity`, `HudImageActivity`, `DiShareProbeActivity`, `DiShareProbeReceiver`, `MediaStreamProbeActivity`, `HudSomeIpProbeActivity` | DiShare/HUD research probes. |
| `AvcSurfaceClient`, `CameraStreamSource`, `CameraGlStreamSource`, `BydMediaStreamServer` | Probe support code for the HUD/media-stream experiments. |
| `AvcTurnSignalMonitorService`, `AvcTurnSignalMonitorActivity` | Legacy direct BYD light API probe. Permission-blocked in normal app tests; not a production trigger. |
| `AvcPipHookActivity`, `DashCameraActivity`, `DashPresentationActivity`, `ProjectionTargetActivity`, `ProjectionCommand*`, map demo activities | Historical probes/demos. Confirm live value before editing or invoking. |

### `apps/denza-apps/`

| Component | Status |
| --- | --- |
| `MainActivity`, `ui/DenzaAppsScreen` | Adaptive Compose shell with twelve dashboard tiles, including the `Приложения` entry for navigation, music and video defaults used by stock Shortcuts. Its panel reads and writes the three AutoVoice PersonBean roles directly through `ContentResolver` (live-proven 2026-09-03), and every role stores the selected application's real package. There is no default-app runtime proxy or background role listener. Every installed launcher remains selectable, but media command compatibility still depends on the application's firmware media integration. Fullscreen keeps the original landscape dashboard; the measured 2/3 pane exposes that dashboard through horizontal scrolling, while the measured 1/3 pane stacks every tile in one vertical list. Choosing an application is one chooser page everywhere: a panel shows what is chosen on a row and turns into the grid when the row is pressed (`tools/design-canvas/README.md`, "Choosing an application"); the grid fits what fits in the narrow pane, and the trip spectrum spans the pane above vertically stacked trip figures. Below the tiles sits the trip strip, whose **field has two pages and whose dots under it say so**: the analyser with the track and the trip's figures, and the car's own readings — what the pack is doing, its voltage, five temperatures against the cluster's own thresholds, the engine, the trip, and the last ten kilometres as a line (`docs/energy-display-contract.md`). A horizontal swipe anywhere on the strip moves between them and the choice is remembered. Tiles, panes and strip are drawn to the Luminofor boards (`tools/design-canvas/luminofor/`, approved 2026-09-23). The car's page claims `VehicleTelemetryHub` only while it is on screen. This is not the return of `BottomPanelPager`, which had four pages nobody could see and was deleted on 2026-08-27: two pages, one gesture, and an indicator that is drawn whether or not anybody swipes (`tools/design-canvas/README.md`, "The strip is two pages"). Settings use standard Material 3 switches, segmented selectors, and action buttons; the selected Simulcast apps are a strip of their icons on the panel's row, and «Экран справа» opens its chooser from both gestures on the tile. The driver's-screen tile includes an opt-in steering-wheel control: every ★ press independently requests one immediate action, with no double-press behavior. Its panel names the choice on a row and «Что показывать» is a page: this app's own instruments (`Приборы`) under one heading and every application the car can open under the other — no package list since 2026-09-23. The instruments have one placement, so the panel drops its placement row instead of showing three dead cells. Attention states show a concrete instruction and reuse existing action slots; technical diagnostics remain hidden in Help. The screen is `DenzaAppsRoot(state, actions)`: the published state and one `DenzaActions` object, built once by `AppActions` over the repository and the runtimes; which panel or chooser is open is the screen's own saved state (`DashboardWindows`), and a chooser waits for the ADB startup gate to drop before it shows (2026-10-09). |
| `DenzaAppRepository`, `core/FeatureModels`, `DenzaRuntimeCoordinator` | Separate desired/observed feature state, short user-facing status, boot/package-update recovery, and detailed Help diagnostics. The hidden diagnostic view captures raw DiShare receivers, stock Simulcast receiver-card bounds, their usable intersection, and every Android display for N9 rear-screen investigation. |
| Compose app picker | Four-column chooser page of installed apps (`DenzaMetrics.PICKER_COLUMNS`); tap to choose up to six for casting (`SimulcastApps.MAX_SELECTED`). Defaults to the installed subset of VK Video / Rutube / Kinopoisk / Yandex Navigator / VLC / YouTube. |
| `SimulcastApps` | Persists the chosen casting packages (prefs) and seeds defaults. |
| `SimulcastDialogOverlay`, `ScreenTarget` | Active visual path, riding on the shared accessibility service (`SimulcastAccessibilityService`). Draws the selected app row and only accepts drop zones present in both the accessibility tree and runtime-available `DiShareScreens`; includes HUD, FSE, left/right RSE, overhead, and the single-rear `screen_tv` alias while keeping IVI as source. |
| `SimulcastVideoSizeResolver`, `SimulcastVideoBoundsResolver` | Match a DiShare receiver to its physical Android display, retain that target's pixel viewport, and compute centered aspect-fit bounds around DiShare's firmware-enforced minimum 16:9 stream. The whole frame remains visible with correct proportions and unused target space is divided symmetrically. Unmatched targets use the proven `2560x1440` stream against the default IVI viewport; the chosen size, viewport, bounds, and match reason are logged. Rear-screen geometry is unit-tested but not yet live-car verified. |
| `SimulcastDialogGeometry` | Reads live row and receiver geometry from the dialog's accessibility tree instead of assuming fixed HUD/FSE rectangles. |
| `SimulcastOverlayService` | Casting controller: launches the target through `dishare-bridge` with the per-target video size and centered aspect-fit bounds, stops it, and shows the floating native exit control over the casting app. No longer draws the dialog overlay. |
| `RuntimeRecoveryReceiver` | Non-exported receiver that invokes runtime recovery only after boot or APK replacement. DiShare dialog visibility comes from the already-required accessibility observer, not app-spoofable vendor broadcasts. |
| `feature.cluster` | Fail-closed cluster display resolver, real-display geometry, and the shared map-base/camera-overlay scene (its decisions in the plain `CameraSceneController` and `SceneLayer` since 2026-10-09, `ClusterSceneService` the Android glue), plus `feature.cluster.dashboard`: an app-owned instrument dashboard drawn as a plain view in the base presentation, with no virtual display and no projection. Its keep-outs are derived from the map shade so the two cannot drift; the renderer supports `FULL` and `RIGHT` and refuses `CENTER`/`LEFT`, while the product offers `FULL` alone. State of charge and range are deliberately absent as stock duplicates. Reached from the driver's-screen card as one more choice in its picker, beside the applications; the projection machinery — transfer overlay, split routing, task discovery, and health checks — is skipped, but the display is resolved and the overlay appop granted before the scene is asked for. Built, unit-tested, and run on the car on 2026-08-25. The overlay owns AVC side-camera rendering. The retired Camera2 DVR implementation and its camera capability were removed from the product on 2026-08-26; its hardware findings remain documented for isolated research. No fallback display IDs. |
| `feature.hud` | Optional Yandex turn-by-turn bridge. Reads validated visible guidance across all accessibility displays and publishes maneuver, next-road, remaining route distance/time, and optional road text to the stock HUD SOME/IP road topic; unknown or stale guidance fails closed and clears the projection. Its second switch «Карта на проекции» (built 2026-10-09, not yet on the car) feeds the HUD's map window (event `0x8003`) with a crop of Yandex around the car while a route is held, from the main screen only, through a frame source behind `HudMapFrameSource`: a MediaProjection mirror of the main screen at half size, up to 12 fps, its token taken only from `MainActivity` with op 46 allowed and held by a `mediaProjection` foreground service. |
| `feature.mirrors` | Migrated AVC renderer and stock-camera monitor, using shared local ADB and typed signal demand leases, with no probe dependency. Since 2026-09-23 it follows the firmware model of the stock turn-signal camera (`MirrorTransitionReducer.kt`): side X shows while AVC's card of X is built and the lamps (FID `0x38A0002C`) flash X, and closes at once when the lamps leave X, the card ends, or the raw lever (`0x1330002C`) has an onset toward the other side. While Mirrors are on they set the stock choice to `1` and give the owner's value back when turned off. Run stationary on the car on 2026-09-23; not yet driven. See [instrument-display-findings.md](instrument-display-findings.md#the-firmware-model-contract-2026-09-23). |
| `feature.trip` | Always-present trip/spectrum strip. While visible, it uses standard Android GNSS at approximately 1 Hz, the validated Yandex guidance runtime, session-0 `Visualizer`, and the active media session (through `platform.media`'s hub); the park switch that ends a trip comes from `feature.vehicle`'s sweep (`VehicleWatcher.TRIP`), not from a shell of its own. GNSS, audio/media inputs, and rendering stop when the panel is detached or the Activity is paused. The retired mirror-toy, compass, journey-thread, event, and IMU pipeline was removed from product code on 2026-08-26. |
| `feature.vehicle` | Vehicle-telemetry backend used by `feature.cluster.dashboard`, plus the process-local typed `VehicleSignalHub`. Telemetry still uses its bounded `autoservice` allowlist and existing lifecycle. The Hub's first source is a separately scheduled, event-driven BYD light listener shared through demand leases; each activation registers only the union of keys currently requested by consumers. It exposes typed, freshness-bounded state, never arbitrary FIDs, frames, shell commands, or vehicle actions. |
| `feature.weather` | The «Погода» adapter, switched by its tile and on by default, in the app's own process since 2026-10-06 (no longer a `:weather` process). It obtains standard Android location, fetches MET Norway with bounded caching, atomically updates the stock BYD weather provider, and asks stock components to refresh their widgets. The tile's side is `WeatherFeature`, a `core.SliceFeature` (its reading, start and switch, out of `DenzaAppRepository` since 2026-10-09). See [weather-adapter-findings.md](weather-adapter-findings.md). |
| `feature.adb`, `adb/DenzaLocalAdb` | Live-verified blocking startup gate, compact ADB Rescue flow, and the canonical passive client for Denza Apps. The normal trusted probe is visually silent; unavailable/untrusted states keep the dashboard inert and suppress feature-runtime retries. Only the user-owned one-shot action can enqueue an authorization request. Queue draining remains disabled until the vehicle acceptance gate in [adb-authorization-recovery.md](adb-authorization-recovery.md) passes. |
| `platform.shell` | The shell commands several features share, built on top of `adb/DenzaLocalAdb`'s transport: `shellQuote` (one quoting rule, read back through a real `/bin/sh` in its test), `ServiceCallParcel` (the words of a `service call` reply), `ShellGrants` (`cmd appops set`, `pm grant`, `settings put`/`delete`), and `ShellProxyStager`: the shell-UID helper jars the build packs (`PackShellProxy`) are staged in `/data/local/tmp` as `<name>-<sha256>.jar`, verified by that hash, every other copy of the same helper deleted; `ShellProxyClasspath` adds the split's and navigation's fallback to the APK - for a refusal by the car, for a call the link did not carry, and, through `classpathAssignment`, for a command whose kept jar has gone. `ShellProxyBootstrap` (Java) is compiled into every helper jar: the main looper, the system context and the hidden-API exemption the helpers used to write out each. Unit-tested, partly against a real `/bin/sh`; not yet run on the car. The accessibility repair writes the car's service list through `ShellGrants` and quotes its own overlay grant's package with `shellQuote`, as it always sent it; the side cameras' overlay grant still builds its own command. |
| `platform.accessibility` | The app's shared accessibility service as a host with riders, and its settings and repair, out of the package root since 2026-10-09. The service only dispatches: `RiderDispatch` hands its connect, events, keys and going to the `AccessibilityRider`s that `DenzaAccessibilityRiders` lists, in one fixed order - the wireless-debugging dialog, the speakers' foreground app, the weather, HUD guidance, the wheel's Play/Pause, ★ and visible-Navigator Alice voice keys, the projection's overlay, runtime recovery - with a key ending at the first rider that consumes it and a rider that throws passed over; `AccessibilityHost` is how the rest of the process sees it (bound or not, a call carried to a rider on the main thread), and `AccessibilityHealth` the one check every rider makes before it asks for a repair (switched on and bound, plus a feature's own extra - the projection's overlay grant). `AccessibilityRepair` grants the overlay and runs `DenzaAccessibilityRepairController`, the ordered rewrite of `enabled_accessibility_services` (the shared service, then the split's last while the split is on) under `AccessibilitySettingsMutationLock`, one repair at a time for every owner through `AccessibilityRepairSingleFlight`; `AccessibilityServiceSettings` reads and writes the list and `SharedAccessibilityAccess` names the shared service's entries. The service class stays `dev.denza.apps.SimulcastAccessibilityService`, the name the car records. |
| `platform.tasks` | `TaskMoveOwnership`: which one of the split, the projection and the driver's-screen navigation may move tasks right now - one owner at a time, always with a deadline, a lease released early by its owner (split contract §11.21). Out of the package root since 2026-10-09; nothing about it is the projection's. |
| `feature.locale` | Reads the system locale and opens the car's own language list — the unlisted `com.byd.carsettings` screen at `android.settings.LOCALE_SETTINGS1`, which offers forty languages and applies one through the vendor HAL as the system locale. No permission, no override, no state of its own. The tile's side is `SystemLanguageFeature`, a `core.SliceFeature` (2026-10-09). See [system-language.md](system-language.md). |
| `feature.navigation` | Public app-owned virtual display, fixed shell operations for task movement on any application the car can open (`ProjectablePackages`: no list, only this app and the home screen left out, checked again inside the shell UID by `ClusterProxyMain`, which runs from its own `navigation-proxy.jar` since 2026-10-09 rather than from the APK), a chooser of the instruments and every launchable application, saved full/left/center/right placement, and an opt-in accessibility-filtered steering-wheel key binding. Every ★ press is immediate and independent; its complete key sequence is consumed only when the navigation state machine accepts the command. The persisted toggle repairs and reports its accessibility readiness independently of Simulcast. Projection, live layout switching, steering-wheel project/return, and HUD guidance while projected are live-car verified. Automatic following of the stock Map mode remains implemented but its unfinished UI control is hidden. |
| `feature.split` | Explicit «Разделить экран» launcher plus two standalone, resizeable Denza picker tasks, one per BYD root. Exact `START_IVI_PRIMARY` / `START_IVI_SECOND` categories create and target the native roots without transaction 115; unresizeable Launcher3/SR bootstrap tasks are not retained as hosts. The dedicated accessibility observer only primes a background shell when the stock picker appears; it creates no window and performs no task mutation until BYD reports balanced area `3`, the active divider pointer is released, and that released state is stable. A picker tap launches exactly the chosen app as an app-owned task above that picker, including Denza Apps itself, which has no special-case logic of any kind; ordinary apps use independent multiple tasks, while `singleTask`/`singleInstance` duplicates remain rejected by their Android contract. Since 2026-08-23 the feature runs on the contract core of [split-screen-product-contract.md](split-screen-product-contract.md), which is the normative source for split screen: where this table and that document disagree, that document wins. The core is four pieces behind one Android boundary. `SplitAutomaton` is a pure `(state, settled fact) -> (state', plans)` function and the only writer of semantic state; it knows nothing of ADB, time, threads or task ids, and an impossible fact is a strict no-op. `SplitActor` owns the single mutation queue with priority preemption rather than a FIFO executor, so `DISABLE` and `HOME` cancel and overtake what they outrank, a repeated launcher tap joins the live operation instead of starting a second one, and passive window hints coalesce to one. `SplitOperations` executes the ten steps of contract section 7 over the live-proven recipes behind `SplitPickerShellSession`, one unit each since 2026-10-09 - `SplitWorld` (the command funnel, the reads and the identity predicates), `SplitTaskCommands`, `SplitGate`, `SplitOwnedScene`, `SplitSceneBuilder`, `SplitSelect`, `SplitCollapse`, `SplitNavReturn`, `SplitEdge` and `SplitTeardown` - whose commands, settle pauses and identity checks are unchanged: every command and every pause passes a cancellation fence, a mutation journal records what may be undone and where the point of no return is, and a failure replays that journal backwards. `SplitStore` is one atomic snapshot behind one preferences key - toggle, revision and one package slot per pane - with a one-shot migration that reads the keys of the previous generations once and deletes them; task and root ids cannot appear there by construction, so a reboot has no numbers to trust. `SplitScreenCoordinator` is only the Android boundary: a persistent shell, the waiting window, the launcher catalog, the two global leases and a main-thread callback. Every product input enters `SplitCoordinatorCore` and becomes exactly one operation, which is what makes the mandatory K1-K15 scenarios of appendix B.3 ordinary unit tests (`SplitScenarioTest`). The retired router, transparent app host, placeholder and their persisted task ids are gone from the tree. Direct category placement, picker dismissal/reopen, divider movement including the coalesced-base boundary, collapse/reopen restoration, toggle shutdown, standalone-picker navigation projection/return, post-reboot recovery, and Home isolation are live-proven for the previous generation; the rebuilt core was **partially accepted live on 2026-09-18**. In six and a half minutes of the owner's own driving the logs record nine opens, every one committed, and ten selections, nine committed, with no crash, no eviction that covered the scene and nothing escaping to fullscreen; the two acceptance points the 2026-09-11 review owed were paid there - the first live resumption of a suspended gate without a tap, and four divider drags with the hub in the wide pane and never "Release to close" over it. The same session found three defects, all fixed after it and none of them re-run on the car: one dead app under cover ended the whole scene, a selection in the surviving fullscreen picker always rolled back, and a restart over a live session left the firmware gate open. Two costs are recorded as seen and not changed - the wide picker dying with `recent-task-trimmed` at every fullscreen launch from Home, and four Home hints over a visible split each costing a three-second area poll - of which the findings say "Neither changes what the user sees". The Home→dock race has step 1 only, and the findings are explicit that "it is not a guarantee for a faster tap". The rest of section 12 of the contract is still owed. Simulcast still needs its own focused cross-feature acceptance pass. |
| `feature.fse` | Lists suitable launcher apps from the IVI, copies a monolithic APK over the mounted FSE storage, sends the stock wallpaper installation request, and reports copy/install progress. Split APKs cannot be installed yet and are left out of the chooser (`fseChooserApps`). `FseInstallRuntime` holds the chooser's list, claims one install at a time and runs it on its own thread, writing the tile's state through a `core.StateCell` - out of `DenzaAppRepository` since 2026-10-09. |
| `feature.speaker` | The Devialet pop-out covers, as one sentence said to the car. `SpeakerCoverService` watches media sessions and eagerly-opening players, asks `SpeakerCoverPolicy` whether this is a moment to speak, and `SpeakerCoverProtocol` writes the single playback report `INSTRUMENT_MUSIC_STATE_SET` (`0x43E0000A`, device `1007`) = `1` through the shell, because the app's own UID is refused at the property layer. It never touches the motor and never touches the car's stock auto-lift flag `AUDIO_RLSA_STATE_SET` (`0x16300025`) — `SpeakerCoverFlagContractTest` fails the build if the package so much as names it. The panel's one «Поднять» button answers whether or not the automation is switched on. Normative source: "Product contract v2" in [speaker-lift-findings.md](speaker-lift-findings.md). |
| `feature.cloud` | The «Облако» tile: the car's own cloud client (`cloudmanager`) kept online over Wi-Fi, so the official Denza phone app works with the car as usual, status and remote control; the cloud takes the car while the modem sees a Chinese ICCID (factory eSIM or an rSIM). `CloudLinkService` watches the default network and `CloudLinkController` translates validated Wi-Fi (never mobile data, since 2026-11-19; actual stock APN state guarded) for the stock client through the shell - the `double_apn` profile, `notify_nw(4)` while there is Wi-Fi and `-5` when it has stayed gone - with `CloudLinkCore` deciding when, including bounded repeats after the stock receiver closes the gate itself. A second switch is the car's own `byd_off_wifi_switch` (Wi-Fi kept on through ACC-off), read back from the car. Off never touches the car on its own. Status: [telematics/README.md](telematics/README.md); contract: "Denza Apps «Облако» tile" in [telematics/cloud-tile.md](telematics/cloud-tile.md). The custom-SIM runtime (CUSTOM mode) left main in `eed3a411`; its branch was deleted on 2026-11-23, the experiment dropped. |
| `feature.media` | The steering wheel's Play/Pause key, answered directly instead of by the firmware's routing. `MediaResumeCore` is the pure policy and `MediaResumeController` the Android half: it subscribes to the `platform.media` hub, holds a target per live session (`MediaResumeSessions`), issues a direct transport command, and leaves a press for a package with no session left (the car unloads players in its sleep) to the firmware; a pause is always a direct pause. The focus-stack helper that once deferred some pauses was switched off on 2026-09-18 and moved to `research/media-focus/` on 2026-10-09. Identity is the package, the last-played one is persisted, and a refusal always names its reason from one vocabulary, which `MediaKeyDiagnostics` keeps in a ring that `MediaKeyReport` renders onto the «Сервис» screen — this firmware's `log.tag=M` swallows the tag, so an owner without host ADB has no other way to read it. See [shortcuts-automation-findings.md](shortcuts-automation-findings.md) for the normative contract. |
| `feature.defaultapps` | The three stock AutoVoice roles behind «Приложения»: navigation, music and video. `DefaultAppRoleRepository` reads and writes the `PersonBean` rows directly through `ContentResolver` from the app UID, with no ADB path; `DefaultAppsPolicy` models the exact `SETTING` keys and a first-run ordering, not an allowlist, so any installed application with a launcher may be persisted. `Settings.Global.byd_map_package` is deliberately not part of it. `DefaultAppsRuntime` is the tile's orchestration - its own thread, the coalesced refresh, the claimed writes - out of `DenzaAppRepository` since 2026-10-09; it writes the roles' field of the dashboard state through a `core.StateCell`. See [shortcuts-automation-findings.md](shortcuts-automation-findings.md). |
| `feature.diagnostics` | «Сервис → Диагностика», in every build since 2026-11-19 and on every model since 2026-11-29 (68-address Z9GT catalog; model gate removed): a read-only scanner in five packages. `bus` is the resident shell helper `DiagnosticBusMain` (`diagnostic-bus.jar`) and the request whitelist; `protocol` UDS, DTC formats and OBD; `ecu` the 68-address catalog; `scan` the engine and its model, whose system screens read the shared hub under `VehicleWatcher.DIAGNOSTICS` and the `autoservice` GETs of `DiagnosticExtras`; `ui` the Compose screens to the `scanner-*` boards: the systems down the left, «Автоскан» first, each system's page with its tabs, a block's screen across the window. Not yet run on the car. The first diagnostic window and its single-request helper were removed on 2026-10-20. See [vehicle-diagnostics-architecture.md](vehicle-diagnostics-architecture.md). |
| `feature.panel` | The colours every canvas panel draws with, resolved from `design.DenzaPalette` — the palette read out of this car's own SystemUI — plus the small blend and alpha helpers around them. It holds no literals: the six values it used to copy by hand had already drifted against a second copy in the split picker. |
| `feature.simulcast` | The projection, all of it since 2026-10-09, when its files left the package root: the dialog overlay (`SimulcastDialogOverlay`), the cast controller (`SimulcastOverlayService`), setup (`SimulcastCoordinator`), the switch and the chosen apps, and the casting geometry: `ScreenTarget` names a DiShare receiver, `SimulcastVideoSizeResolver` matches it to a physical Android display and keeps that target's pixel viewport, and `SimulcastVideoBoundsResolver` computes the centered aspect-fit rectangle around DiShare's firmware-enforced minimum 16:9 stream. Unit-tested; the rear-screen case is not yet live-car verified. |
| `platform.media` | What several features share about other apps' media sessions. `MediaSessionHub` is the process's one active-sessions listener and its one callback per session: it keeps every session it has seen in the active list until that session is destroyed (one that leaves the list is dormant, not gone), hands immutable snapshots to its subscribers, and detaches everything when the last one leaves; each subscriber decides for itself what "playing" means. `MediaSessionAccess` owns the one notification-listener grant `MediaSessionManager` asks for, and its repair over the local shell; the HUD, the wheel key and the speakers ask it rather than each other. The listener class stays `feature.hud.YandexNotificationArtworkListener`, because the car records that name in `enabled_notification_listeners`. |

### `experiments/night-vision-probe/`

| Component | Status |
| --- | --- |
| `NightVisionProbeActivity` | Historical class name for a short-lived source evaluator. Live work proved AVC `SUB_CAMERA_FRONT` (`2001`) can be handed to the Denza Apps/Mirrors presentation shape, then cropped to the rightmost `57%` in the centered `1023x720` camera frame. The source is the wide-angle surround-view composition and contains little useful detail at distance. |
| `tools/night_vision_probe.sh` | Research safety wrapper, not a product/operator feature. Its original `start` flow predates the accepted stock warm-handoff sequence; retain it for build/install/preflight/status evidence until the experiment is either repurposed for the DVR source or removed. |

### `experiments/audio-probe/`

| Component | Status |
| --- | --- |
| `AudioCaptureProbeActivity` | Answers whether a non-privileged app can observe what the car is playing. `Visualizer` on audio session 0 works and is source-agnostic; verified against VLC to a hundredth of a decibel and against live Yandex Music. Carries a reference-tone mode used to calibrate the misreported sample rate. |
| `PlaybackCaptureService` | `AudioPlaybackCapture` via `MediaProjection`. Initialises and reads frames, but every sample is zero while audio is audibly playing — the path is unusable here, and any recheck must assert on levels rather than status. |

### `experiments/single-package-split-probe/`

| Component | Status |
| --- | --- |
| `ProbeControlActivity`, `SplitEntryAlias` | One-package launcher topology probe. The control entry is permanent and the disabled-by-default alias can be added or removed immediately by the package itself without restarting Launcher3. The off/on cycle and alias tap are verified in the real app center UI. |
| `ProbePickerActivity` | Pane-neutral `MAIN + INFO` target. Two simultaneous tasks of this exact component are live-proven in roots 2/3, including fullscreen control isolation and clean picker close. SmartMulti does not persist the moved same-package pair, so product restore must remain app-owned. |
| `tools/single_package_split_probe.sh` | Host safety wrapper. Recreates collapsed native geometry through the exact baseline, transaction 115 and focus; creates, identifies, moves and resizes the two probe tasks; removes only exact bootstrap tasks; and never invokes runtime allowlist transaction 125. |

### `libraries/dishare-bridge/`

| Component | Status |
| --- | --- |
| `DiShareProjectionBridge` | Active raw binder wrapper for DiShare API/control services. Callers pass the share video size and optional target-view bounds per cast; Denza Apps uses the bounds for centered aspect-fit. Video or bounds dimensions outside `180..4096` fall back to the legacy safe paths. `start`, `startSourceOnly`, `startLikeCurrentShare` and `isStarted` serve only the parked `research/simulcast-aliases/` launcher. |
| `DiShareScreens` | Screen-discovery wrapper for `getScreens` (available receivers). |
| `LocalAdbClient`, `AdbKeyStore` | Shared `adbd` shell client with explicit automatic/passive authorization policy and a one-shot request API. The ADB identity is stored atomically under a cross-process file lock with migration from the legacy preferences. Tries loopback first, then local non-loopback IPv4 addresses because some firmwares expose ADB on WLAN but not `127.0.0.1`. See [adb-authorization-recovery.md](adb-authorization-recovery.md). |

### `research/simulcast-aliases/` (deprecated)

| Component | Status |
| --- | --- |
| `launcher` flavors | DEPRECATED and parked. Belonged to the old FLAG_NOT_TOUCHABLE + alias-launch path. Dropped from `settings.gradle.kts`; the accessibility overlay replaces it. Only the `denza-apps` APK is required on a fresh car. |

## Current Product Direction

- `car-adb-gateway` is the active generic relay-only connectivity app. It must
  not grow a LAN mode.
- `denza-apps` is the single active Denza feature app. Simulcast, migrated camera
  rendering, navigation and HUD guidance, explicit stock split sessions, the
  always-present trip/spectrum bottom strip, native weather adaptation, and
  passenger-screen installation share one UI and runtime state model.
- `denza-mirrors` is legacy and excluded from the root Gradle build. Use its
  frozen source only as a hardware-verified comparison point.
- `denza-gateway` is legacy and maintenance-only. The source remains buildable
  for existing installations, but new connectivity work belongs in Car ADB
  Gateway.
- For Simulcast, normal app uid is enough for direct DiShare launches. The native
  `ShareApp` visual metadata is solved at the UI layer: the accessibility overlay
  covers the stock row with an opaque plate and paints the chosen apps on it (no
  metadata injection, no helper APKs). The old alias/`SourceKeeperService` path is removed.
- HUD camera output is not a supported product path from a normal debug APK.
  DiShare can show generated frames and some app-accessible Camera2 feeds, but
  protected side/AVC feeds remain blocked.
- Vehicle event APIs are research-only for now. Normal app uid access to direct
  BYD getters/listeners was permission-blocked or did not deliver useful
  callbacks.

## Completed Denza Mirrors retirement

On 2026-07-19, after isolated mirror scenarios passed on the car and the
standalone app was retired, its source moved to
`legacy/denza-mirrors/` and was removed from the root Gradle build. Before the
move, `:denza-mirrors:assembleDebug` passed. The active `:denza-apps` module
depends only on `:dishare-bridge`; neither its sources nor the shared library
reference `dev.denza.mirrors` or `:denza-mirrors`.

The fast left-to-right AVC crash is still documented. The frozen app remains a
useful hardware reference; new camera work belongs in Denza Apps.

## Build Outputs

Git ignores generated APKs.

The default build configures the product modules and nothing else. The eight
probes under `experiments/` and the legacy `:denza-gateway` are configured only
when the `experiments` Gradle property is set, so a probe task needs
`-Pexperiments` in front of it.

```bash
./gradlew :denza-apps:testDebugUnitTest :denza-apps:assembleDebug
./gradlew :dishare-bridge:testDebugUnitTest :hud-link:testDebugUnitTest
./gradlew :car-adb-gateway:testDebugUnitTest :car-adb-gateway:assembleDebug
```

The opt-in modules:

```bash
./gradlew -Pexperiments :denza-gateway:testDebugUnitTest :denza-gateway:assembleDebug
./gradlew -Pexperiments :night-vision-probe:assembleDebug
./gradlew -Pexperiments :audio-probe:assembleDebug
./gradlew -Pexperiments :display-probe:assembleDebug
./gradlew -Pexperiments :single-package-split-probe:assembleDebug
./gradlew -Pexperiments :speaker-lift-yandex-probe:assembleDebug
./gradlew -Pexperiments :personbean-provider-probe:assembleDebug
./gradlew -Pexperiments :dicar-media-probe:assembleDebug
./gradlew -Pexperiments :split-events-probe:assembleDebug
./gradlew -Pexperiments :avc-stock-probe:assembleDebug
./gradlew -Pexperiments :adb-rescue-probe:testDebugUnitTest :adb-rescue-probe:assembleDebug
```

Useful local APK paths, which the split did not move:

```text
legacy/denza-gateway/build/outputs/apk/debug/denza-gateway.apk
apps/denza-apps/build/outputs/apk/debug/denza-apps.apk
experiments/night-vision-probe/build/outputs/apk/debug/night-vision-probe.apk
experiments/audio-probe/build/outputs/apk/debug/audio-probe.apk
experiments/single-package-split-probe/build/outputs/apk/debug/single-package-split-probe.apk
experiments/speaker-lift-yandex-probe/build/outputs/apk/debug/speaker-lift-yandex-probe.apk
experiments/display-probe/build/outputs/apk/debug/display-probe.apk
experiments/personbean-provider-probe/build/outputs/apk/debug/personbean-provider-probe.apk
experiments/dicar-media-probe/build/outputs/apk/debug/dicar-media-probe.apk
experiments/split-events-probe/build/outputs/apk/debug/split-events-probe.apk
experiments/avc-stock-probe/build/outputs/apk/debug/avc-stock-probe.apk
experiments/adb-rescue-probe/build/outputs/apk/debug/adb-rescue.apk
apps/car-adb-gateway/build/outputs/apk/debug/car-adb-gateway.apk
```

Do not stage APK files. If a large APK appears in `git status`, fix `.gitignore`
first.
