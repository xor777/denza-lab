# ADB Authorization Recovery

## Current state

Updated 2026-11-21. Static firmware evidence and local checks do not establish recovery on a
currently inaccessible vehicle.

| Claim | Status | Section |
| --- | --- | --- |
| The startup gate and healthy one-shot request work on the reference DiLink 5.1 car (the one-shot button and its latch were replaced on 2026-11-19, see below) | live, 2026-08-18 | [Live result](#2026-08-18-live-result) |
| Product queue recovery remains disabled pending vehicle acceptance | code | [Vehicle acceptance gate](#vehicle-acceptance-gate) |
| A feature tile whose call failed on the channel says «Нет доступа» and its press runs the passive check: the feature retries if the car still trusts the app, and the startup gate comes up if it does not (`FeatureResolution.CHECK_ACCESS`, `AdbProblem`). **Superseded 2026-11-19:** on a trusted key the check is a window of four looks over 10 s, and only definite answers across it leave `TRUSTED`; a feature's refused key or closed port starts that window by itself | code, 2026-10-09 | [Product behaviour](#product-behaviour) |
| The access row says a state and the switch reading; exception names are only the «Последний сбой» row of «Технические сведения» (the recovery dialog that said them too is gone since 2026-11-19) | code, 2026-10-09 | [Explaining the channel](#explaining-the-channel-and-reaching-diagnostics-past-the-gate-v35-2026-08-26) |
| A foreground opening on a refused key sends one request by itself, holds its socket up to 2 min and leaves the gate on the approval with no press; an approval without the box puts the car's own box on the gate and sends one follow-up; the app sends at most three requests by itself in 24 hours (every request counts, the gate's control is never stopped); the latch, **Я подтвердил — проверить**, **Разрешить новую попытку** and the recovery dialog are gone | code, unit tests and emulator (`ro.adb.secure=1`), 2026-11-19; not on a car | [Holding the request](#holding-the-request-and-the-prompt-queue-2026-11-19) |
| Review fixes of 2026-11-19: a noisy look no longer drops a held request; each outcome reaches the app once; a request on the car's screen outranks every restore state on the gate; the cap keeps request times dated ahead of the clock; one follow-up per opening, under the cap, and an approval counts as without the box only after 2.5 s; leaving during the handshake sends no key; a throw on the worker ends in `ERROR` with its control; the gate's title names the state when nothing is on the car | code, unit tests and emulator, 2026-11-19; not on a car | [Holding the request](#holding-the-request-and-the-prompt-queue-2026-11-19) |
| A departure about 40 ms after the dialog's activity starts, before it draws, leaves adbd's prompt pending with no dialog: every later request is skipped until an answer or an adbd restart | emulator (`ro.adb.secure=1`), 2026-11-19; not on a car | [Holding the request](#holding-the-request-and-the-prompt-queue-2026-11-19) |
| The prompt queue that hid the dialog on 2026-11-19 was held by a pending first prompt for another key, not by the app's repeats; holding the socket did not move it, one rejection did | live (Car ADB Gateway), 2026-11-19 | [Holding the request](#holding-the-request-and-the-prompt-queue-2026-11-19) |
| Second review of 2026-11-19: while the gate is up and the key is not trusted, a passive look repeats every 5 s whatever the gate shows, so trust that arrives by any route takes the gate down with no press; the 2-min hold looks once more at its end before it says nobody answered; the looks after an approval run from 0 to 10 s and one that fails is looked at again | code, unit tests and emulator (`ro.adb.secure=1`), 2026-11-19; not on a car | [The access state](#the-access-state-and-what-shows-it-2026-11-19) |
| One function, `AdbStartupGatePolicy.view`, decides what the gate and the «Сервис» access row show, in one order: a request on the car's screen, a switch read off, the restore's states, the phase (the table is normative). «Все функции работают» needs `TRUSTED`; the restore's report says the car refused the key only when a refusal was seen | code and unit tests, 2026-11-19; not on a car | [The access state](#the-access-state-and-what-shows-it-2026-11-19) |
| An automatic request is decided and recorded in one place on one clock reading; the first start after 0.7.1 seeds the day's log from `last_attempt_at`, so the upgrade day sends no second prompt behind a 0.7.1 request still waiting; «Технические сведения» counts the keys that reached the car | code and unit tests, 2026-11-19; not on a car | [The access state](#the-access-state-and-what-shows-it-2026-11-19) |
| A panel saved with the screen waits for the gate; one startup pass per recovery cycle; a feature's refused key or closed port starts one 10 s window of looks, and only definite answers across it leave `TRUSTED`; the restore's switch is written off the main thread and a refused write keeps the setting; a damaged key file falls back to the intact legacy copy; the restore repairs accessibility each time the shared health says it is gone | code and unit tests, 2026-11-19; not on a car | [The access state](#the-access-state-and-what-shows-it-2026-11-19) |
| What the second review left as known limits, each with its car check | code reading, 2026-11-19 | [Known limits](#known-limits-2026-11-19) |
| **ADB недоступен** gives the service-centre sentence to a car never trusted and to a switch read off; a car trusted before is told newer firmware closes ADB at start and access comes back over Wi-Fi only while the restore is on and able to act, and otherwise gets the switch reading alone | code and unit tests, 2026-11-19; not on a car | [Product behaviour](#product-behaviour) |
| The isolated Dipilot rescue uses the exact private identity and full public blob from BydDipilot 7.32 | APK corpus, 2026-10-08 | [Dipilot identity rescue](#dipilot-identity-rescue-local-review-2026-10-08) |
| Dipilot key material is supplied only from an ignored owner-local file; tracked sources contain no private key or public blob | build inputs, 2026-10-13 | [Local key storage](#local-key-storage-and-history-redaction-2026-10-13) |
| Published `main` and `denza-apps-v0.7.0` have redacted key history, but the original commit remains accessible by SHA until GitHub Support purges server-side objects | fresh-clone audit and GitHub API, 2026-10-13 | [Local key storage](#local-key-storage-and-history-redaction-2026-10-13) |
| Dipilot rescue has one explicit recovery button; 0.3.0 automatically enabled/bound its service and inspected accessible trees on the car, with a pinned four-line status | owner photos, 2026-10-09; no dialog approvals or queue recovery established | [Dipilot identity rescue](#dipilot-identity-rescue-local-review-2026-10-08) |
| The 0.4.0 owner photos show the existing Denza Apps public key was read and submitted once, but no approval or target-key shell was established; different and unavailable system fingerprints were reported together | owner photos received 2026-10-10; recovery unproved | [Denza Apps key recovery](#denza-apps-key-recovery-040-local-2026-10-09) |
| Dipilot rescue 0.5.0 attempts recovery autonomously, understands both dump formats, approves identifiable preceding keys, and reports success only after two signed shell connections inside the Denza Apps UID | unit/build/lint and Android emulator protocol checks; car acceptance pending | [Autonomous target recovery](#autonomous-target-recovery-050-2026-10-10) |
| The owner's 0.1.0 photo shows Dipilot shell works; the service was off, no clicks ran and the queue remained unknown | owner photo, 2026-10-09; no queue recovery established | [Dipilot identity rescue](#dipilot-identity-rescue-local-review-2026-10-08) |
| The owner's 0.2.0 photo shows a connected click service, 29 scans, six windows on the last scan and zero recognized ADB windows with a button; shell still works and the queue is unknown | owner photo, 2026-10-09; no approvals or queue recovery established | [Dipilot identity rescue](#dipilot-identity-rescue-local-review-2026-10-08) |
| A blocked dashboard has a gate once the first check is over: a restore under way (`Connecting`, and `Restored` until the check says trusted) shows «Восстановление доступа» with the ring and the door to «Сервис», and a re-check keeps the gate that is up (a reset of the one-shot latch included, with the dialog's words kept and the gate's button inactive while the ring turns); `Connecting` ends when the network changes. A restore that failed on a network is not restarted by passive hints on that network for 10 minutes; the screen coming on, Wi-Fi coming back and a press on the gate do restart it. Until then (0.7.x) the gate was hidden during `Connecting` and attempts followed each other back to back. **Superseded 2026-11-19:** a look that read the switch off outranks every restore state, and an attempt that inherits `Connecting` and ends early leaves it standing ([Known limits](#known-limits-2026-11-19)) | code and unit tests, 2026-11-19; not on a car; the defect read from the code against a field report of 0.7.x on newer firmware, not reproduced on a car, the reported car's readings not seen | [The gate hidden while a restore connects](#the-gate-hidden-while-a-restore-connects-field-report-2026-11-19) |
| Accessibility cannot guarantee access to a completely hidden authorization window | firmware | [Dipilot identity rescue](#dipilot-identity-rescue-local-review-2026-10-08) |
| Automatic restoration is on by default, uses the existing RSA key over STLS and rejoins runtime recovery. The two candidates a comparison found are implemented: the accessibility service is made ready in-process before the network dialog is raised, and a dialog wave writes once and its retries read, under the 10-minute cooldown. No car acceptance yet | code and unit tests, 2026-11-19; not on a car | [Autonomous restore](#autonomous-restore-implementation-2026-10-08), [Comparison](#recovery-path-comparison-2026-11-19) |
| Wireless recovery requires an already authorized key. A remembered successful connection does not make that trust permanent. The reference IVI firmware contains the modules for a direct system route to the ADB switch screen | firmware + static review | [Reopening 5555](#reopening-5555-through-wireless-debugging), [Direct system route](#direct-system-route-to-the-adb-switch-screen-2026-11-21) |
| «Сервис → Восстановление ADB» says whether there is access, what the first look after the last boot found and what the restore did, from a per-boot record a later open-port check does not overwrite; «Технические сведения» has one «Восстановление ADB» section with every reading once | code, emulator boards; on the car since 2026-10-18 18:18, record written, first reading after a reboot pending | [The page after a boot](#the-page-after-a-boot-2026-10-18) |

## Contents

- [Product behaviour](#product-behaviour)
- [Explaining the channel, and reaching diagnostics past the gate](#explaining-the-channel-and-reaching-diagnostics-past-the-gate-v35-2026-08-26)
- [Operator flow](#operator-flow)
- [The second asker](#the-second-asker-adb-rescue-probe-built-and-run-2026-08-29)
- [Stuck prompt queue](#stuck-prompt-queue)
- [Holding the request, and the prompt queue](#holding-the-request-and-the-prompt-queue-2026-11-19)
- [The access state and what shows it](#the-access-state-and-what-shows-it-2026-11-19)
  - [Known limits](#known-limits-2026-11-19)
- [Live result](#2026-08-18-live-result)
- [Vehicle acceptance gate](#vehicle-acceptance-gate)
- [The two states are not actually distinguished](#the-two-states-are-not-actually-distinguished-reported-2026-08-26)
- [The prompt is never drawn on this car](#the-prompt-is-never-drawn-on-this-car-live-2026-08-29)
- [How ADB authorization actually works on DiLink 5.1](#how-adb-authorization-actually-works-on-dilink-51-corpus-2026-08-29)
- [Port 5555 after a reboot](#port-5555-after-a-reboot-and-reopening-it-through-wireless-debugging-corpus-2026-10-06)
  - [Direct system route to the ADB switch screen](#direct-system-route-to-the-adb-switch-screen-2026-11-21)
- [Autonomous restore](#autonomous-restore-implementation-2026-10-08)
  - [The page after a boot](#the-page-after-a-boot-2026-10-18)
  - [The gate hidden while a restore connects](#the-gate-hidden-while-a-restore-connects-field-report-2026-11-19)
  - [Recovery path comparison](#recovery-path-comparison-2026-11-19)
- [Dipilot identity rescue](#dipilot-identity-rescue-local-review-2026-10-08)
- [Local key storage](#local-key-storage-and-history-redaction-2026-10-13)
- [Autonomous target recovery](#autonomous-target-recovery-050-2026-10-10)
- [The persistent shell is a terminal](#the-persistent-shell-is-a-terminal-live-v31-2026-08-26)

Status: startup gate and the healthy one-shot path exercised on DiLink 5.1 on 2026-08-18;
deliberately stuck queue recovery is still pending.

This page covers the local ADB identity used by Denza Apps. Transport reachability and Android
ADB authorization are separate: a reachable `adbd` endpoint may still reject the app key, and a
trusted remote tunnel does not prove that the Denza Apps key is trusted.

## Product behaviour

Denza Apps has one canonical ADB identity and one owner for authorization prompts:

- `RuntimeRecoveryReceiver` is the only manifest owner of `BOOT_COMPLETED` and
  `MY_PACKAGE_REPLACED`. It starts one short-lived foreground bootstrap service; the quiet
  **Восстановление фоновых функций** notification disappears after convergence and is forcibly
  removed after 60 seconds. The service does not take an ACC lock and does not keep the vehicle
  awake. Weather keeps only its private periodic-alarm receiver and has no independent boot path.
- The main-process `Application`, that receiver, and a dynamic `SCREEN_ON` receiver all enter one
  coalesced recovery cycle. `SCREEN_ON` is only a wake hint for a process that is still alive; it
  cannot resurrect an application that quickboot already killed. Every enabled feature is
  reconciled independently once ADB is trusted, so a failed Binder call or one failed feature does
  not prevent the remaining features from starting.
- Every sleep of the car force-stops the product, and nothing reachable exempts it: the ACC
  whitelist (`accmodemanager.setPkg2AccWhiteList`) enforces `DEVICE_ACC`, which neither the APK
  nor the shell holds. Until 2026-09-23 Denza Apps sent that call over ADB on every
  `BOOT_COMPLETED` and read the refusal's hex dump as success; the registrar was removed once the
  firmware was read (`split-screen-findings.md`, "The self-start switch, and a registrar that never
  registered"). Survival across sleep is therefore a cold start on every wake: the wake's
  `BOOT_COMPLETED` starts the process and this recovery contour.
- The BYD system page is named **Disable self-start** / **Disable background Apps**. A checked or
  enabled switch on that page means the application is *blocked* from background self-start, not
  allowed. Denza Apps must therefore be absent from that deny-list, or its switch must be off.
  **Every APK update switches it back on**: the firmware treats the update's `PACKAGE_REMOVED` as
  an uninstall and the following `PACKAGE_ADDED` as a fresh install with the blocked default
  (live 2026-09-23). After each installed build the switch has to be turned off again.
- Autoload owns one finite readiness window: passive probes happen at 0, 4, 8, 16, and 32 seconds
  after cycle start. `UNAVAILABLE`, `ERROR` and a refusal (`AUTHORIZATION_REQUIRED`) may repeat a
  passive check inside that window: car services can still be coming up, and a prompt answered with
  the box after its request was closed trusts the key with nobody watching. Background work never
  submits a key (`AdbAutostartRetryPolicy.action`; `RuntimeRecoveryManifestContractTest`).
- A feature whose call fails on the channel while the app runs - an untrusted key, a pending
  request, a refused or silent adbd (`AdbProblem`, by type) - says «Нет доступа» on its tile, and
  the press runs one passive check (`DenzaAppRepository.checkAdbAccessThen`). A car that still
  trusts the app gets the feature retried; one that does not leaves `TRUSTED`, and the startup gate
  comes up over the dashboard. The press never submits a key (since 2026-10-09; it used to retry
  the feature under the gate's words «Подтвердите запрос…» or «Включите отладку USB…»).

  > **Superseded 2026-11-19:** one look no longer takes a trusted key away. On `TRUSTED` the check
  > is four looks at 0, 2, 5 and 10 s (`AdbRescuePolicy.LOSS_LOOKS_MS`); any that gets in ends it
  > with nothing changed, and only a window of definite answers - the key refused, nothing
  > listening on 5555 - leaves `TRUSTED`. A feature's own client starts the same window when it is
  > refused or finds the port closed (`LocalAdbClient.ChannelObserver`), so the press is no longer
  > the only way the app learns of a loss.
  Outside this window, opening the app (and the accessibility service connecting) runs one passive
  check in every phase that is not `TRUSTED`, unless a check or the request is already in flight
  (`AdbStartupGatePolicy.entryAction`). Until 2026-10-08 only `UNKNOWN` was checked on opening, and
  autoload skipped `AWAITING_CONFIRMATION`. A request approved with *Always allow* on a car that
  slept before **Я подтвердил — проверить** was pressed left every later process waiting for that
  press: the key was trusted and no feature started.
  This is startup convergence, not resurrection after Android `force-stop`.
- **The request (since 2026-11-19).** A foreground opening of the main screen
  (`MainActivity.onStart` → `AdbRescueCoordinator.foregroundStarted`) sends one request by itself
  when the phase is `AUTHORIZATION_REQUIRED`, the system switch, read again just before, is not
  off, nothing is held, this opening has not asked yet and fewer than three requests went out in
  the last 24 hours (`AdbAccessCore.autoAllowed`; the times persist in the `adb_rescue` prefs).

  > **Superseded 2026-11-19:** the cap is no longer a check in the loop's pick. `AdbAccessCore.reserve`
  > reads the clock once on the worker, decides the cap and writes the entry; a request whose key
  > never reached the car is released and not counted. The first start after 0.7.1, which kept no
  > log, seeds it from 0.7.1's `last_attempt_at` and `attempt_count`, and a 0.7.1 request still
  > pending (`request_pending`) stops the first automatic request of the new release.
  Every request counts toward the three - the opening's, the follow-up and a press of the control
  - because each is a queue entry the car keeps; the cap stops only the first two. A time dated
  ahead of the clock counts as recent: a head unit that boots with its clock behind would
  otherwise drop the real entries and reset the cap on every such boot (`AdbRescuePolicy.recent`;
  the log keeps its last ten times).
  A refusal found by the opening's own passive check counts: the request follows the check on the
  same worker. A rotation is not an opening (`isChangingConfigurations`), and the car's prompt
  only pauses the activity, so it is not one either.
- The request's transport stays open (`LocalAdbClient.AuthorizationRequest.awaitApproval`) for up
  to two minutes, with a passive check about every three seconds. adbd sends CNXN on that
  transport when the driver allows the key, with or without the box, and the gate leaves by itself
  on `TRUSTED`: there is no **Я подтвердил — проверить**. The hold ends only on that approval, on
  a look that finds the key trusted, on the switch turning off, on adbd closing the transport, on
  the timeout, or when the main screen stops in the foreground
  (`AdbRescueCoordinator.foregroundStopped`); a look that fails on its own - a read timeout, a
  refused connection - is ignored, since the prompt may still be up (until the review of
  2026-11-19 any such look dropped the request). Leaving while the request is still being opened
  stops it before the public key is written (`LocalAdbClient.RequestCancellation`): nothing
  reaches the queue. A configuration change keeps the request; one whose screen does not come back
  within 5 s counts as leaving. A denial sends nothing to the transport, so the ring turns until
  the timeout, which ends in `AUTHORIZATION_REQUIRED` with **Запросить снова**.

  > **Superseded 2026-11-19:** at the timeout the hold looks once more before it says nobody
  > answered, so an approval in its last seconds is not read as none; and while the gate is up the
  > idle look goes on every 5 s, so a prompt approved with the box after the hold took the gate down
  > by itself.
- An approval whose passive looks still refuse the key at 0, 1 and 2.5 s was given without
  **Всегда разрешать отладку с этого компьютера**: only that box persists the key. The framework
  answers adbd before it posts the key's store to its own handler, so a store a second late is
  not a missed box (until the review the second look was at 1 s and a late store cost one stray
  prompt). The gate then shows that box, ticked, in the car's own words (`AdbAlwaysAllowLabel`,
  the firmware's `usb_debugging_always` in its language), and one follow-up request goes out at
  once - one per opening, and only under the day's three. Past that the gate keeps the box with
  **Доступ не выдан** and its control.

  > **Superseded 2026-11-19:** the looks after an approval run at 0, 1, 2.5, 5 and 10 s
  > (`AdbRescuePolicy.APPROVAL_LOOKS_MS`). A look that finds the key trusted ends them; a refusal
  > from 2.5 s on is the missed box; a look that fails is looked at again, and a window none of
  > whose looks answered leaves its last, from which the idle look goes on.
- With no request out, nothing on the car is waiting to be confirmed, so the title is the state:
  **Доступ не выдан** over the switch reading (the glyph in orange) and one control. It reads
  **Запросить снова** once a request went out from this process and ended unanswered or denied,
  **Запросить доступ** while none has (the day's three spent at the opening)
  (`AdbStartupGatePolicy.askLabel`). The control sends one request now, past the daily cap too;
  it is the only way to ask outside an opening. There is no one-shot latch, no **Разрешить новую
  попытку** and no recovery dialog. (Until the review the title stayed **Подтвердите доступ к
  ADB** with **Доступ не выдан** under it.)
- A refused/timeout/no-route endpoint is shown as **ADB недоступен**. A car that never trusted
  this app, and a car whose switch reads off, get the service-only instruction. One that did
  trust it (`AdbRestorePreferences.trustedBefore`), with the switch not off and the restore on and
  able to act (not `Disabled`, `Unsupported` or `NeedsActivation`), is told that newer firmware
  closes ADB when the car starts and that access comes back over Wi-Fi; with the restore off or
  unable, nothing will bring it back, so the gate says the switch reading alone (until the review
  that sentence went to every car trusted before). A successful ADB handshake with an untrusted
  Denza Apps key is shown separately as **Подтвердите доступ к ADB** while a request is on the
  car's screen; that gate outranks every restore state, since the request follows the look that
  found the refusal on the same worker step and the restore may still be in a state from before
  it.

  > **Superseded 2026-11-19:** the order is one function now, with a switch read off second, above
  > every restore state; see [The access state](#the-access-state-and-what-shows-it-2026-11-19).
- Every outcome reaches the app's listener once, so the runtime starts once on an approval and the
  restore hears a refusal once (until the review each was heard twice). Whatever throws on the
  worker - the car's adapter, the listener - releases it and ends in `ERROR`, whose gate has
  **Проверить снова**.
- Feature clients use `DenzaLocalAdb` in `PASSIVE` mode. They may sign a challenge with an
  existing key, but never submit that public key to Android's prompt queue.
- A one-off `LocalAdbClient.shell` tries `127.0.0.1` first, then the unit's own IPv4 addresses
  (wlan0's among them). They all reach the same adbd. The client moves to the next address only
  while the command cannot have reached adbd: a refused connection, or a failed transport setup or
  handshake. From the moment the OPEN carrying the command is written, any failure goes to the
  caller, a read timeout included. Until 2026-10-08 a timeout after the OPEN sent the same command
  to the next address. A slow `notify_nw`, radio-profile change or speaker report could then run
  twice on a vendor controller that keeps state. The persistent shell already worked this way: it
  tries addresses only while connecting and never sends a command again.
- The key pair is stored in one atomic file protected by an OS file lock. The old
  `adb_auth` SharedPreferences pair is migrated without changing the identity. This prevents the
  main process and `:weather` process from racing to create different first-install keys.
  Since 2026-11-19 a canonical file that cannot be read, or whose halves do not share a modulus,
  falls back to an intact legacy pair and is written again from it (`AdbKeyStore.load`); a key is
  made only when there is no copy at all.
- «Сервис» keeps the same two controls under the access row: the gate's ask control, worded as
  on the gate (**Запросить доступ** or **Запросить снова**), while a request can go out, and
  **Проверить доступ**; both wait while a check or a request is under way. «Технические сведения»
  counts the requests sent and those of the 24 hours before the moment it is read (until the
  review that number was taken at the last request and never decayed).
- Until 2026-11-19 the gate offered **Запросить доступ** and **Восстановить ADB**, a dialog with
  **Отправить один запрос**, **Разрешить новую попытку** and **Проверить доступ**, and a persisted
  one-shot latch that kept `AWAITING_CONFIRMATION` across restarts until **Я подтвердил —
  проверить**. The request's transport was closed at once, so the app learned of an approval only
  from a press or the next check. All of it is removed.
- No key material, endpoint, or token is included in support diagnostics.

Technical diagnostics are an ordinary **Сервис** tile on the dashboard. They were a seven-tap
gesture on the `Трансляция` card header until v33; a live run found the other half of that
bargain, because a tap that missed the undisclosed target landed on a tile instead, and an odd
number of them switched the mirrors off in silence.

## Explaining the channel, and reaching diagnostics past the gate (v35, 2026-08-26)

Status: built and unit-covered; **not yet run on a car**. The two claims that only the car can
settle are that the seven taps land while the shield is up, and that the label survives the
narrow pane. Neither has a unit test — the module has no Robolectric and no `compose-ui-test`.

The gate covers the dashboard, and the dashboard is where the **Сервис** tile is. Until v35 that
meant the support ring — the product's only channel of truth about what it did — was unreachable
exactly when something was wrong. Two things close that:

- Every blocking state of the gate offers **Что такое ADB**, which opens one window with the same
  two paragraphs for all of them: what the channel is, and that it is opened at the car by someone
  with the equipment. The copy deliberately does not branch. A car whose switch is off and a car
  whose key is untrusted are different problems with the same answer for the owner, and writing
  that answer twice would be two records of one fact.
- Seven taps on that window's title, within three seconds of each other, open the service screen.
  The gesture is safe *here* for the reason it was unsafe on the dashboard: the window has no other
  controls in it, so a tap that is not the seventh has nothing to hit.

The window can be touched at all because it is a `Dialog`, so the platform gives it a window above
the activity, while the gate's shield is a full-screen `clickable` inside the activity's own
window. The recovery panel has reached the owner by that same route since v29.

Until 2026-10-08 the door opened onto a blank **Технические сведения** in a fresh process. Before
`TRUSTED`, `DenzaAppRepository.refresh` published only the gate's phase, and the report was built
only on paths that need a trusted shell. The page then had no access phase, no switch reading, no
version and no firmware. Behind the gate `refresh` then built the report and the split's
**Журнал работы** too (`behindAdbGate`). Since wave 1 of the refresh clean-up (2026-10-08) no
recompute builds them: the open service panel does (`ServiceReport`, through
`DenzaAppRepository.setServiceReportOpen`), at once and every second while it stands, gate or no
gate. Neither needs the shell: they read prefs, the package manager, the displays and what the
process holds. The tiles still keep their last state.

What *does* differ between the two states is the cause, and that goes on the gate itself, under
the instruction. It carries a classification and never a failure label: a disabled switch is named
outright because it is a reading, an unreadable flag stays silent because absence of evidence is
not evidence of an off switch, and exception names like `ConnectException` stay on the service
screen where they mean something to whoever is reading them.

> **Superseded 2026-10-09:** exception names no longer stand on the service panel's access row or
> in the gate's «Восстановить ADB» dialog, which both print the note under the message. The note is
> the switch reading there too (`AdbRescuePolicy.switchReading`), the message a state («Нет связи с
> машиной», «Доступ не подтверждён»), and the name is the «Последний сбой» row of «Технические
> сведения» (`AdbRescueSnapshot.lastFailure`). The gate's ERROR screen reads «Доступ не
> подтверждён» / «Машина не ответила на проверку» over «Проверить снова». A failed «Разрешить
> новую попытку» keeps the phase it had and says «Новая попытка не разрешена»; it used to set
> ERROR and put up that screen although nothing was checked.

## Operator flow

1. Open Denza Apps. If no overlay remains, the passive startup probe proved existing trust and no
   authorization request was generated.
2. If **ADB недоступен** is shown, use the service path described on screen; an APK cannot unlock
   the disabled endpoint.
3. If **Подтвердите доступ к ADB** is shown with the ring, the request is already on the car's
   screen: allow it there, with **Всегда разрешать отладку с этого компьютера** ticked. The gate
   leaves by itself. If the gate shows that box instead of a sentence, the last approval came
   without it; the next request is already out.
4. If it shows **Доступ не выдан** and **Запросить снова**, the last request went unanswered or
   was denied; with **Запросить доступ**, the day's three are spent. The button sends one now.
5. If no dialog appears, do not press again and again: every press adds one more entry to the same
   queue. Use the stuck-queue procedure below when a separately trusted transport is available.
   (Until 2026-11-19 the steps were **Запросить доступ** once, then **Я подтвердил — проверить**.)

An ordinary APK cannot inspect or drain `libadbd_auth` before its own ADB key is trusted. A second
APK is therefore not a *repair* on its own: it creates another RSA identity and adds another
pending request to the same queue. What it can be is the second asker - see below.

## The second asker (`:adb-rescue-probe`, built and run 2026-08-29)

Status: run on the owner's vehicle the day it was built. It answered the question it was made for
on the first attempt — see "The prompt is never drawn on this car" below.

A vehicle owner reported the state this exists for: Denza Apps shows an authorization instruction,
the owner says debugging is unlocked at the car, and no system dialog is ever drawn. From the
host there is nothing to look at - no ADB means no logcat, no `dumpsys`, no queue. From inside
Denza Apps there is nothing left to spend: it owns one key and one prompt slot by design, and on
that car the slot is already gone.

The probe is a separate application with an ADB identity of its own, so its request is independent
of whatever the product already spent. That independence is the whole instrument, because it turns
an unanswerable question into a two-way test the owner can run alone:

- a prompt appears for the probe's key - the authorization path on that car works, and the problem
  is Denza Apps' own latch or its own key, both of which the product can already clear from its own
  screen (since 2026-11-19 there is no latch: each opening asks once, three a day);
- no prompt appears for the probe's key either - the path itself is broken, and the queue is the
  first place to look.

The cost is exactly the one this page has always named: each press of the request button spends
another slot in the same queue. The probe does not hide that behind a latch. On a car where nothing
is drawn a latch would leave the owner with no move at all, so the count of requests it has sent is
printed on the screen instead, and the trade is stated rather than made for them.

Once the probe's key *is* trusted it stops being a diagnostic and becomes the repair, because a
trusted shell is the thing the product could never get to. Its **Спасти Denza Apps** button runs
the bounded procedure below - read `adbd_auth`, reject one prompt at a time with `service call
adb 2`, re-read after every call, stop at five - and then force-stops and relaunches Denza Apps so
it asks again on a car that can now answer. It does not touch Denza Apps' data: the product clears
its own one-shot latch from its own screen (a latch removed on 2026-11-19), and the thing it cannot
clear is Android's queue.

This is also where the queue drain earns the live validation the acceptance gate asks for. It runs
in a probe, on an identity that is not the product's, which is what the governance lane is for.

What it reads with no ADB and no permission, all on one photographable screen: `adb_enabled`,
`ro.adb.secure`, `ro.debuggable`, `service.adb.tcp.port`, `init.svc.adbd`, `sys.usb.state`, the
build and model, whether Denza Apps is installed and at which version, and the probe's own key
fingerprint - the string the prompt would show, so a dialog that *does* appear can be told apart
from the product's.

Two things it deliberately does not do. It never reads or clicks the authorization dialog: an
accessibility service could do both, and automating a security confirmation is precisely what that
dialog exists to prevent. And it never runs `pm clear dev.denza.apps`, which would take the
product's ADB identity and its settings with it.

Build and install:

```bash
./gradlew -Pexperiments :adb-rescue-probe:testDebugUnitTest :adb-rescue-probe:assembleDebug
```

The probe is not in the default build; `-Pexperiments` is what configures it.

The APK lands at `experiments/adb-rescue-probe/build/outputs/apk/debug/adb-rescue.apk`. On a car
without ADB it has to reach the head unit the same way Denza Apps did - see
[fse-app-installation.md](fse-app-installation.md).


## Stuck prompt queue

> **Read again 2026-11-19:** the queue that hid the dialog on 2026-11-19 was held by one pending
> first prompt, for another computer's key, and not by an overflow of this app's repeated
> requests; holding the request's socket did not move it, and one rejection of the outstanding
> prompt did. The procedure below stands. What the queue does with each request is in
> [Holding the request, and the prompt queue](#holding-the-request-and-the-prompt-queue-2026-11-19).

The observed failure signature is one dispatched authorization prompt followed by queued prompts,
with logcat repeating `adbd_auth: prompt currently pending, skipping`. The visible dialog can be
missing even though the system still considers that prompt pending; these are SystemUI/adbd auth
records, not Denza Apps windows that the app can safely close.

Queue recovery is intentionally **not active in the APK** until it is revalidated on the current
firmware. If a trusted safety/local ADB transport still exists, the previously successful bounded
procedure is:

1. Stop or quiet high-frequency ADB clients so they cannot enqueue more requests.
2. Capture `libadbd_auth` / `adbd_auth` logs and retain the already trusted transport.
3. Reject one queued prompt at a time with `service call adb 2`, observing the log after every
   call. Stop at `adbd_auth: no prompts to send`; never run an unbounded loop.
4. Start exactly one connection from the intended Denza Apps key.
5. Match the displayed key/fingerprint to that intended identity, approve it, then prove a full
   disconnect/reconnect with the same key.

Never clear all trusted ADB keys as part of this flow. If no trusted transport remains, recovery
requires physical/system UI access; Denza Apps must remain passive rather than guessing at binder
calls.

## Holding the request, and the prompt queue (2026-11-19)

Status: code, unit tests and an Android 15 emulator with `ro.adb.secure=1`, 2026-11-19. Not on a
car.

**What the queue does with a request.** Every RSAPUBLICKEY a client sends is its own entry in
`libadbd_auth`'s queue. Closing the socket that sent it does not remove the entry, and two entries
for the same key are not merged. One prompt is dispatched at a time; while it is pending, the
others wait and the log says `adbd_auth: prompt currently pending, skipping`. Only an answer to
the dispatched prompt moves the queue on.

**The evidence of 2026-11-19** (Car ADB Gateway on the owner's car,
[car-adb-gateway-architecture.md](car-adb-gateway-architecture.md), "ADB recovery after
enrollment"). A request sent from a fresh opening produced no dialog; the native log said
`prompt currently pending, skipping`, and the framework still named another computer's key as the
last one received. Holding the requesting socket open for two minutes did not move the queue.
One operator rejection of the outstanding prompt did: the framework received the app's key, the
stock dialog came up with the matching fingerprint, the approval persisted, and a second queued
request for the same fingerprint was confirmed with it. The prompt that blocked the queue was a
pending first prompt for a different key, not an overflow of the app's own repeats, which is what
[Stuck prompt queue](#stuck-prompt-queue) had been read as.

**What the app does about it.** It cannot see or drain the queue, so it spends as few entries as
it can and notices an answer the moment it comes:

| | Until 2026-11-19 | Since |
| --- | --- | --- |
| Who sends a request | a press on **Запросить доступ** or **Отправить один запрос** | the foreground opening of the main screen, once; **Запросить снова** |
| Requests a day | one, then a latch until **Разрешить новую попытку** | the app sends at most three by itself in 24 hours, every request counted, the control's too; the control is never stopped |
| The request's socket | closed at once | held up to 2 min, a passive look every 3 s; a look that fails or finds the car busy keeps it held |
| How an approval is noticed | **Я подтвердил — проверить**, or the next check | CNXN on the held socket, or a look that finds the key trusted |
| An approval without the box | trusted for that one socket, then refused again; nothing said | looks at 0, 1 and 2.5 s; still refused at 2.5 s, the gate shows the car's box, ticked, and one follow-up request goes out (one per opening, under the cap) |
| Leaving while the request is opened | the request went out anyway | a cancel before the key is written sends no key; one during the handshake closes the socket |
| States on the gate | **Запросить доступ** + **Восстановить ADB**; the ring of `REQUESTING`; **Я подтвердил — проверить** + **Восстановить ADB**; a three-button dialog behind both | **Подтвердите доступ к ADB** + the ring while a request is on the car, outranking every restore state; **Доступ не выдан** + **Запросить снова** (or **Запросить доступ** if this process has sent none) when nothing is; the box in place of the sentence on either |

**The emulator, 2026-11-19** (`system_ext/etc/build.prop` set to `ro.adb.secure=1`, the app
connecting to the guest's own adbd on `127.0.0.1:5555`):

- An opening with an untrusted key raised exactly one `adbd_auth: prompting user for adb
  authentication`, and the gate showed the ring under the stock dialog.
- Under that dialog `MainActivity` is `PAUSED`, not `STOPPED` (`dumpsys activity activities`): the
  dialog is not a departure, and the held socket stays open while the driver reads it.
- **Allow** without the box: the gate switched to the box in the system's language («Always allow
  from this computer» on that image) with the ring, and the follow-up request raised the prompt
  again 2.5 s after the tap. adbd had sent CNXN on the held socket; fresh passive connections were
  still refused.
- **Allow** with the box: the gate left by itself and the runtime started; no press, no further
  prompt.
- **Cancel**: nothing reached the socket. The ring turned on, a rotation sent no second request,
  and at the timeout the gate came back to **Доступ не выдан** with **Запросить снова**.
- The fourth opening within 24 hours sent nothing; **Запросить снова** sent one at once.
- Home with the prompt up: on this image the stock dialog closed with it, and the next request
  was drawn at once. The queue could not be made to stick here; that remains the car's case.
  **Overturned by the review run below:** Home about 40 ms after SystemUI's
  `UsbDebuggingActivity` started, before it drew, left the queue stuck.
- The framework keeps an «always allow» key in its own keystore (`adb_temp_keys.xml`) as well as
  `adb_keys`, and re-writes `adb_keys` from it; removing a line from `adb_keys` does not untrust a
  key. The emulator runs used a new app key instead.

**The emulator again, after the review fixes (2026-11-19)**, a fresh Android 15 AVD with
`ro.adb.secure=1`:

- One opening, one `adbd_auth: prompting user`; `MainActivity` stayed the top full-screen window
  under the dialog.
- **Allow** without the box: CNXN came on the held socket; the follow-up prompt came 2.6 s after
  the tap. A second **Allow** without the box raised no third prompt: the gate showed
  **Доступ не выдан**, the box and **Запросить снова**. A press raised the prompt; **Allow** with
  the box ticked left the gate with no further press.
- The framework wrote `adb_keys` about 0.1 s after the tap (the dialog's answer at 43.685 s, adbd
  reloading its keys at 43.780 s), well inside the 2.5 s look.
- **Cancel**: the ring stayed up; at 2 min the gate came to **Доступ не выдан** with
  **Запросить снова**. The fourth opening sent nothing.
- Leaving 0-0.2 s after a press on **Запросить снова**: every request that was recorded sent its
  key (seven of seven), and at 0.01 s neither happened. On localhost the handshake is too quick for
  a cancel to land inside it; the unit tests (`LocalAdbClientTest`, `AdbAccessCoreTest`) cover
  that path with a fake adbd.
- **The queue stuck.** In one of those runs Home reached SystemUI about 40 ms after
  `UsbDebuggingActivity` was started and before it drew; it was destroyed with no answer. adbd kept
  the prompt pending, and every later key logged `prompt currently pending, skipping`: no dialog,
  no way out from the app. This is the car's stuck queue made by one quick departure at the moment
  of opening. Only an answer, or adbd's restart, clears it.

**Unverified on a car:**

- whether a departure right after the request, before the car's dialog draws, leaves its queue
  stuck as it did on the emulator;
- how late the car's framework persists an approval with the box: the gate waits 2.5 s before
  treating it as an approval without the box, and a later write sends a needless follow-up;
- what the cap does with a clock that is not yet set at boot: request times dated ahead of the
  clock are kept and counted, so a boot whose clock starts behind still sees the day's requests;
  requests sent while the clock is behind are forgotten once it is set, and requests sent while it
  ran ahead stay counted until the real time passes them;

- that the car's prompt only pauses `MainActivity` (its SystemUI dialog is the stock
  dialog-themed `UsbDebuggingActivity` in the corpus, unchecked live) - and not stops it, which
  would close the request under its own prompt;
- that the car's adbd sends CNXN on the held socket after an approval, with the box and without it;
- that the box's words on the gate match the car's dialog (`usb_debugging_always` from the OTA:
  «Всегда разрешать отладку с этого компьютера», and the zh-rCN/TW/HK strings);
- what three entries a day do on a car whose prompt is never drawn
  ([The prompt is never drawn on this car](#the-prompt-is-never-drawn-on-this-car-live-2026-08-29)):
  each one waits in the queue until it is answered or rejected;
- that the 3-second looks of a held request leave the autonomous restore and other ADB clients
  alone;
- the **ADB недоступен** sentence for a car trusted before, on newer firmware that closes the port
  at start.

## The access state and what shows it (2026-11-19)

Status: code and unit tests, 2026-11-19, after the second review of the request flow; three
emulator checks below. Not on a car.

**What the gate and the access row show (normative).** `AdbStartupGatePolicy.view` reads the
access snapshot and the restore's and returns one `AdbAccessView`; the gate
(`AdbStartupGatePolicy.overlay`) and the «Сервис» access row (`ServiceModel`) are both drawn from
it, so they cannot disagree. The first row that holds wins:

| Order | View | Holds when | Gate | «Сервис» access row |
| --- | --- | --- | --- | --- |
| 1 | `TRUSTED` | the phase is `TRUSTED` | none | «Все функции работают» if no tile is in trouble; no access controls |
| 2 | `REQUEST_ON_SCREEN` | a request is out (`AWAITING_CONFIRMATION`) | **Подтвердите доступ к ADB**, the ring | waits; not counted as missing |
| 3 | `SWITCH_OFF` | the phase shown (or re-checked) is `UNAVAILABLE`, `AUTHORIZATION_REQUIRED` or `ERROR` and the look read Android's switch off | **ADB недоступен**, the service sentence, the reading, **Проверить снова** | no access, with its controls |
| 4 | `RESTORE_WIFI` | the restore is on and `WaitingWifi` | **Ожидание Wi-Fi** | no access |
| 5 | `RESTORE_CONNECTING` | `Connecting`, or `Restored` over a closed port's phase | **Восстановление доступа**, the ring | no access |
| 6 | `RESTORE_DIALOG` | `NeedsDialog` | **Подключение к сети** | no access |
| 7 | `RESTORE_FAILED` | `Failed` | **Восстановление доступа**, **Проверить доступ** | no access |
| 8 | `UNAVAILABLE` | the phase is `UNAVAILABLE` | **ADB недоступен**, **Проверить снова** | no access |
| 9 | `NOT_GRANTED` | `AUTHORIZATION_REQUIRED` | **Доступ не выдан**, the ask control | no access |
| 10 | `NOT_CONFIRMED` | `ERROR` | **Доступ не подтверждён**, **Проверить снова** | no access |
| 11 | `FIRST_CHECK` | anything else: the process's first look | none, the invisible shield | waits |

`AdbStartupGatePolicyTest` holds the full matrix - every phase under every restore state, with the
switch on, off and unread. The restore's report separates its two `NeedsActivation` cases: a
refusal it saw («машина не доверяет приложению») and a closed port without the permission or the
earlier trust («порт закрыт, восстановление невозможно»), whose status reads «Доступа нет. Через
Wi-Fi его не вернуть».

**How trust is seen.** A key the car trusts is found by any of: the CNXN on a held request; a
look during the hold (every 3 s) or at its end; the looks after an approval (0, 1, 2.5, 5, 10 s);
the idle look, every 5 s while a screen is in front and the key is not trusted, whatever the gate
shows (`AdbRescuePolicy.IDLE_LOOK_MS`), stopped with the screen; a feature's own client that got in
(`AdbRescueCoordinator.channelReached`, one look); the autoload window (0, 4, 8, 16, 32 s); and a
press. Each reaches the app through one listener, which starts the runtime once per recovery cycle
(`RuntimePasses`): a cycle runs one startup pass, whoever starts it.

**How a loss is seen.** A feature's client that is refused or finds 5555 closed
(`LocalAdbClient.ChannelObserver.lost`; a timeout is not heard) asks for one verification, however
many say it at once: four looks at 0, 2, 5 and 10 s (`AdbRescuePolicy.LOSS_LOOKS_MS`). It leaves
`TRUSTED` only when none got in and every one was definite, through the same listener as any
other change, so the gate, the restore and the access row follow. A loss changes no setting and
sends no key in the background; in front of the screen the opening's one request follows it, under
the day's three.

**Behind the gate.** A panel or chooser saved with the screen and brought back after the process
died waits for the gate to drop (`DashboardWindows.shown`); a panel opened from «Сервис» while the
gate is up stands.

**The emulator, after the second review (2026-11-19)**, a fresh Android 15 AVD with
`ro.adb.secure=1` and the guest's adbd on `127.0.0.1:5555`; each run a new key (`pm clear`):

- Three openings, three `adbd_auth: prompting user`, one each, and no `prompt currently pending,
  skipping`.
- **Allow** with the box 51 s into the hold: the gate left by itself.
- **Allow** with the box 1:59.6 after the prompt: the gate left by itself, the dashboard with no
  press.
- **Allow** with the box 2:09.8 after the prompt, after the hold had closed its socket: the runtime
  started 2.1 s after the tap and the gate was gone - the idle look found the trusted key.

The AVD was deleted afterwards. Nothing here was run on a car.

### Known limits (2026-11-19)

Left as they are after the second review: each needs a rare combination or the car to settle.

| Scenario | What the driver may see | Car check |
| --- | --- | --- |
| Access goes while the app runs and nothing uses ADB at that moment | the dashboard stays as it was until a feature next calls or a tile is pressed; tiles that call by themselves, Mirrors among them, read «Нет доступа» on their own, and the gate follows about 10 s after the first refused call. Features are not paused: each keeps its own failure until the startup pass after access returns | revoke the key (or close 5555) with the app in front and the mirrors on; time the gate |
| Access goes while the app is in front | the car's prompt comes up by itself after the gate: the opening's one request, under the day's three | the same run; count prompts |
| A restore restarted by a network change ends early because the network changed again (finding 5). **Superseded 2026-11-19:** an attempt stopped in its settings write by a network change leaves through `leaveConnecting` - `WaitingWifi`, another attempt, or `Failed` after three - so the ring no longer stands | «Восстановление доступа» with the ring until the next hint: the screen coming on, Wi-Fi, «Сервис» through «Что такое ADB» (until 2026-11-19) | roam between access points of one Wi-Fi during a restore |
| The opening's request goes out without window focus or with the display going off (finding 6) | a prompt raised under another window or a dark screen waits unseen until answered or the 2-min hold ends; later requests wait behind it | open the app with a system dialog over it, and as the screen turns off; `dumpsys window` for focus |
| The canonical key file and the legacy copy are both damaged | every ADB call fails («Нет доступа», the gate); no new key is made, since the old one may still be readable | none; read-only on the car |
| The accessibility service never binds after the restore's repair | each restore attempt that needs the Wi-Fi dialog repairs again, taking both Denza services down for about 3 s (since 2026-11-19 also in-process before each dialog write, at most one per network in 10 minutes) | after an update, with the restore needing the dialog |
| The service never binds, or goes while a dialog waits and does not come back (2026-11-19) | the dialog stays until the driver answers it; the next write - a forcing request, another network, or (while no wave has run out on this network) the first hint after the 10-minute cooldown - raises a fresh one. A service that binds late, after the 3 s wait, presses the dialog standing there as it connects. Until 2026-11-19 a retry rewrote every 15 s and reached it sooner, with a stack of dialogs | cold start with the port closed: is the dialog pressed by itself; kill the service with a dialog up and prove the reconnected service presses it; «Служба перед диалогом» and «Сетевой диалог» in «Технические сведения» |
| The idle look every 5 s while the gate is up | nothing; one passive connection to adbd each time, never offering the key | that the looks leave the restore and other ADB clients alone |

## 2026-08-18 live result

On the target DiLink 5.1 firmware:

- `adb install -r` preserved the Denza Apps identity and a trusted cold launch reached the normal
  dashboard without a visible checking overlay or crash.
- After clearing only Denza Apps data, one passive startup probe reached the authorization overlay.
  During a retained 15-second observation there were no additional auth attempts, feature-runtime
  log events, `:weather` process, permission dialog, or crash.
- The overlay's one-shot action produced exactly one standard Android **Allow USB debugging?**
  dialog. After approval, a passive check removed the overlay, started the main and `:weather`
  runtimes, and the trusted shell path granted the required location/audio permissions without
  separate runtime permission dialogs.
- The unavailable/service copy is unit-covered but was not forced live because disabling the only
  local `adbd` endpoint would also remove the retained safety transport.
- Pending-prompt restart suppression, same-fingerprint cross-process proof, and bounded stuck-queue
  draining remain acceptance items below; queue controls therefore remain disabled.

## Vehicle acceptance gate

Before enabling queue controls in the product, perform and retain evidence for all of these on the
target firmware:

1. Install the same-signed APK with `adb install -r`; do not uninstall, because uninstalling loses
   app state and the ADB identity.
2. With the Denza Apps key untrusted, run **Проверить доступ** and prove from auth logs that no
   public-key prompt was added.
3. Exercise representative feature clients (split, navigation, mirrors, HUD, FSE, weather) and
   prove they remain passive while authorization is absent.
4. Open the app in front with the key untrusted and prove exactly one public-key request is
   submitted; rotate, and prove no second one. Reopen it a fourth time within 24 hours and prove
   none is sent by itself. (Until 2026-11-19 this item pressed **Отправить один запрос** and
   proved the persisted latch; both are gone, see
   [Holding the request](#holding-the-request-and-the-prompt-queue-2026-11-19).)
5. Approve the dialog with the box and prove the gate leaves with no press, then that trusted
   shell access survives a full disconnect/reconnect.
6. Exercise the main and `:weather` processes and prove they use the same public-key fingerprint.
7. Reproduce a deliberately pending prompt under a retained safety transport, verify the bounded
   one-at-a-time drain command and stopping condition, and only then decide whether a firmware-
   gated queue action can be exposed in ADB Rescue.
8. With a request on the screen, prove `MainActivity` is paused and not stopped; approve once
   without the box and prove CNXN arrives on the held socket and exactly one follow-up prompt
   follows; approve with the box and record from logcat how long after the tap the framework
   writes `adb_keys` (the gate waits 2.5 s).
9. Leave the app within a fraction of a second of an opening, before the dialog draws, and prove
   whether the queue is left pending (`prompt currently pending, skipping` on the next request).
10. Reboot and open the app before the clock is set; record the clock and prove the cap counts the
    day's earlier requests.
11. With a request on the screen, approve with the box at about 1:59 of the hold and prove the gate
    leaves with no press; approve an earlier prompt with the box after its hold ended and prove the
    idle look takes the gate down by itself.
12. Upgrade from 0.7.1 the day 0.7.1 sent a request still on the screen; prove the first opening of
    the new release sends none, and the next one does.
13. With the app in front and the mirrors on, revoke the key (or close 5555); prove the gate comes
    up within about 10 s of the first refused call, with one prompt, and that the dashboard returns
    with one startup pass on approval.
14. Reboot with the port closed after the boot, the restore on and Wi-Fi up. On a run where the
    network dialog is not pressed, leave it unanswered for two minutes and count the
    wireless-debugging dialogs raised (`WifiDebuggingActivity` starts in logcat, and what is on the
    screen): expect one. Then open «Сервис» and prove it raises exactly one more.
15. Cold start with the port closed and the network not yet trusted: prove the network dialog is
    pressed by itself with no hand on the screen, and read «Служба перед диалогом» in «Технические
    сведения». Repeat once with our services removed from `enabled_accessibility_services` before
    the reboot (other entries left alone): the reading should be `enabled, bound`, the dialog pressed,
    and every other entry still in the setting in its order.
16. With the network dialog standing unanswered, take our services out of the setting and put them
    back (or force-stop and reopen the app): prove the service presses the standing dialog as it
    connects, «Сетевой диалог» reads `allowed`, and a USB debugging prompt standing at the same
    moment is not touched.

Until this gate passes, the diagnostics UI reports queue recovery as disabled. Local unit tests and
an APK build prove only the state machine and packaging, not vehicle behaviour.

## The two states are not actually distinguished (reported 2026-08-26)

The product classifies its ADB situation from the handshake alone: a refused or
unroutable endpoint becomes **ADB недоступен**, and a completed handshake with an
untrusted key becomes **Подтвердите доступ к ADB**. Nothing else is consulted —
`adb_enabled` appears nowhere in the app or the bridge.

A vehicle owner reported the failure this allows, with a screenshot: **Подтвердите
доступ к ADB** on a car where ADB is not unlocked at all. The mechanism follows
from the classification: `adbd` answers, so the handshake completes and the key is
untrusted, so the product asks for a confirmation the system will never render.
The person is then told to press a button, approve a dialog that cannot appear,
and press *check* — an instruction that cannot succeed, which is worse than
silence.

`Settings.Global` carries the distinguishing signal and an ordinary app can read
it from its own process, with no ADB and no permission: `adb_enabled = 0` means no
prompt will ever be shown, whatever is enqueued. On the reference car it reads 1,
alongside `ro.adb.secure = 1` and `ro.debuggable = 0`, so authorization is
enforced and the untrusted-key state there is genuine.

Until the signal is read, the two instructions cannot be told apart, and copy that
promises the easy remedy is a guess. The service path is the only remedy true in
both states.

**The flag has now been read, and the fix misses this car** (live, 2026-08-29 —
see "The prompt is never drawn" below). It reads `adb_enabled = 1`. The
second mechanism this section allowed for is the one that happened, and the
reclassification below never fires on the car it was written for.

The paragraph that follows is kept as it was written, because its reasoning was
right and its conclusion was the one that held.

**The reported car's flag was never read, and the fix assumes it.** The
reclassification only fires when `adb_enabled` reads 0. Nobody has read that
value on the car in the screenshot — the reasoning runs the other way, from a
symptom to a mechanism that can produce it. There is at least one other way to
reach the same screen: if BYD's service-level "ADB unlock" is a separate gate
from Android's flag, that car can hold `adb_enabled = 1` with `adbd` listening
and an untrusted key, which is a genuine `AUTHORIZATION_REQUIRED` that this
change deliberately leaves alone. In that case the owner still gets an
instruction they cannot carry out, and the fix misses.

**The screen now answers this by itself (v38, 2026-08-27).** There is no access to
that car and no way to ask it anything, but the owner reported the defect with a
photograph — so the gate was made to carry what it read. Every screen a person
can be stuck on (`UNAVAILABLE`, `AUTHORIZATION_REQUIRED`, `AWAITING_CONFIRMATION`,
`ERROR`) states the system switch in plain words, and the three readings are
deliberately distinct:

- `Отладка по ADB выключена в системе автомобиля`
- `Отладка по ADB включена в системе автомобиля`
- `Состояние отладки по ADB прочитать не удалось`

Combined with the title, that is enough to tell the four cases apart from a
screenshot alone, with no instructions to the owner and no hidden gesture. A
switched-on flag under **Подтвердите доступ к ADB** means the reported car is a
genuine untrusted key and this classification never applied to it; a switched-off
flag under **ADB недоступен** means the fix caught it.

The earlier silence was reasoned as "absence of evidence is not evidence of an
off switch", which is true and still holds — the app never reports an unreadable
flag as a switched-off one. What was wrong is that saying *"could not be read"*
is itself a reading, so the gate stayed silent in exactly the two cases where
nobody knows the answer.

The explanation window holds either way, because it names the service path in
every state.

## The prompt is never drawn on this car (live, 2026-08-29)

The rescue probe was installed on the owner's vehicle and its request button was
pressed eight times. No authorization dialog appeared for any of them. What the
screen read, on that car:

| Reading | Value |
| --- | --- |
| `adb_enabled` | `1` |
| `ro.adb.secure` | `1` |
| `ro.debuggable` | `0` |
| `init.svc.adbd` | `running` |
| `service.adb.tcp.port` | `5555` |
| `sys.usb.state` / `persist.sys.usb.config` | `adb` / `adb` |
| `persist.adb.tls_server.enable` | unset |
| `ro.build.display.id` | `TP1A.220624.014 release-keys` (Android 13) |
| `ro.product.model` | `DiLink5,1` |
| Denza Apps | installed, 0.6.0-alpha, versionCode 40 |
| Handshake | adbd answers and refuses the key |
| Public keys submitted | 8, from an identity that had never asked before |

Every precondition for a prompt is satisfied and no prompt is produced. The
switch is on, so the v38 reclassification does not apply. adbd is alive,
listening, and completing handshakes, so the endpoint is not the problem. The
key is a fresh identity with no history on this car and no latch of its own, so
nothing in Denza Apps' state can account for it. Eight submissions is well past
any dedup or cooldown.

**This is a system-side failure, and it is not Denza Apps.** That is the finding
the probe existed to produce, and it is now established rather than assumed —
which is the one thing that could not be learned from the product, because the
product had already spent its single request before anyone could ask.

The mechanism is not identified. The signature — adbd refusing every key with no
prompt, on a car whose switch is on — is what AOSP produces when adbd has no
framework to ask: `adbd_auth` hands the key to `AdbDebuggingManager` in
`system_server`, which draws the dialog through the confirmation component. If
that path is gutted or points at a component this firmware does not have, adbd
can only reject. BYD's service-level "ADB unlock" being a separate gate from
Android's flag, as this page allowed for above, is the same class of cause.
Distinguishing them needs the auth log, which needs a shell, which needs the
prompt. The probe cannot break that circle and neither can any other APK.

**Scope clarification, 2026-10-09:** that limitation described the fresh-identity rescue above.
The separate Dipilot-identity probe now has an already trusted shell, as confirmed in the owner's
photos below. It can read system diagnostics without a new prompt. The missing dialog's mechanism
and the presence of a native pending queue still have not been established.

Consequences for the product:

- The gate currently tells this owner to press a button and approve a dialog.
  On this car that instruction cannot be carried out, and `adb_enabled = 1`
  means the v38 copy states the switch is *on* — which is true and makes the
  instruction read as more actionable, not less.
- A car that answers, refuses a key, holds the switch on, and draws nothing is a
  fourth state, distinct from the three the gate knows. It is only detectable by
  spending a request and watching, so the product cannot classify into it on its
  own; what it can do is stop promising the remedy after the attempt is spent.
- Repeated pressing costs a queue slot each time and buys nothing here. The probe
  prints the count for exactly this reason.

Untried, and the only remaining leads that are not another APK: whether the
dialog is drawn on the passenger or cluster display rather than the head unit;
whether a restart re-dispatches the queue; and wireless debugging pairing, which
is a different code path from this dialog — though `persist.adb.tls_server.enable`
is unset on this car, so it has likely never been enabled.


## How ADB authorization actually works on DiLink 5.1 (corpus, 2026-08-29)

Read from this vehicle's own firmware: `reverse/hud/apks/com.android.systemui.apk` and
`reverse/speaker-lift/dex/services/classes.dex`. This settles what "the car is unlocked" means
here, and it is not what the phrase suggests.

**The prompt is dispatched by stock AOSP.** `AdbDebuggingManager.startConfirmationForKey` is
unmodified: it resolves `config_customAdbPublicKeyConfirmationComponent`, tries it as an activity
and then as a service, and logs `unable to start customAdbPublicKeyConfirmation…Component` if
neither resolves. `com.android.systemui.usb.UsbDebuggingActivity` is present in the dex *and*
declared in SystemUI's manifest, behind `MANAGE_DEBUGGING`, alongside a
`UsbDebuggingActivityAlias` gated on `DUMP` and a `WifiDebuggingActivity`. Nothing is missing, so
"BYD removed the confirmation component" is ruled out.

**The dialog itself is not stock, and the difference is the whole answer.** `UsbDebuggingActivity`
carries a BYD branch before it builds any UI:

```java
boolean z = SystemProperties.getInt("persist.sys.factory.version.flag.config", 0) == 1;
if (z && this.mKey != null) {
    IAdbManager.Stub.asInterface(ServiceManager.getService("adb")).allowDebugging(true, this.mKey);
    finish();
    return;
}
```

With that property at `1` the activity approves **every key that is ever offered**, permanently
(`alwaysAllow = true`), and finishes without drawing anything.

**This is a bypass that exists in the firmware; it is not how the reference car works.** That was
claimed here when the branch was first read, and the reference car refutes it: on 2026-08-18 its
one-shot request produced a normal *Allow USB debugging?* dialog (recorded above). The auto-approve
branch returns before any UI is built, so a car that draws the dialog necessarily has this flag at
`0`. The working configuration on this project's own vehicle is therefore flag `0` plus a
functioning stock prompt, over a network transport and with no USB anywhere.

**One stock detail that matters and was nearly misread.** `UsbDebuggingActivity` registers the
`UsbDisconnectedReceiver` that finishes the dialog on USB detach *only* when
`service.adb.tcp.port` reads 0:

```java
if (SystemProperties.getInt("service.adb.tcp.port", 0) == 0 && !zEquals) { ...register... }
```

This car reads `5555`, so the receiver is never registered. A dialog dying instantly because no
USB cable is attached is a real failure mode on head units and it is excluded here on the code,
not on a guess.

### What this means for the reported car

The owner's car refuses keys, which means the auto-approve branch is not running. Two states
remain, and one property separates them:

| `persist.sys.factory.version.flag.config` | What it would mean |
| --- | --- |
| `1` | The activity runs the bypass, so no dialog is ever drawn - which matches. It should also have trusted the key, and did not. `allowDebugging` failing or `getService("adb")` returning null both produce exactly that: the branch logs `Unable to notify Usb service`, finishes, and leaves the key refused with nothing on screen. |
| `0` | The same configuration as the reference car, which draws the dialog. The flag would then be a red herring and the suppression is something else. |

The probe reads the property and states which of the two it found. An unread value is reported as
unread and never as a lowered flag.

**The anchor measurement has not been taken.** Reading the flag on this project's own working car
is one command over the ADB that already works there, and it fixes the baseline that the reported
car's reading is compared against:

```bash
adb shell getprop persist.sys.factory.version.flag.config
```

The reference car is expected to read `0` or empty, because it draws the dialog. If it reads `1`,
the branch above is understood wrongly and this whole section needs revisiting.

If the reported car reads `0` as well, the flag explains nothing and the difference between the
two cars lies elsewhere. If it reads `1`, the flag is the difference, and the remedy is not an APK
and not a dialog: a `persist.` property is written below the application layer, by service or
factory tooling. Nothing in the decompiled corpus outside SystemUI so much as mentions it.


## Port 5555 after a reboot, and reopening it through wireless debugging (corpus, 2026-10-06)

Owners on the forum report that IVI builds from mid-2026 (version strings with «2606») leave
port 5555 closed after every reboot of the head unit, so anything that reaches adbd over TCP
needs a restoration path after boot. Nobody has seen this on this project's car, which runs
`Di5.1_34.1.33.2605218`, and the 2606 OTA is not in the corpus. What follows is read from the
2605 image, with the files under `captures/adb-firmware-20261006/`.

It matters to the product directly: `LocalAdbClient` talks only to `127.0.0.1:5555`
(`PORT = 5555`), classic protocol, no TLS. On a build that closes that port, every feature
behind the startup gate stops after each reboot. Until the restoration implementation below, Denza Apps had no reopening path.

### What opens 5555 on the 2605 image

- `/system/etc/init/hw/init.rc:1685–1694`, commented `houcl add for wifi adb`:
  `on property:sys.connect.adb.wiress=1` sets `service.adb.tcp.port 5555` and restarts adbd;
  `=0` clears the port and restarts it. Owners describe 2606 as having lost this hook. That is
  their reading, not checked here.
- The only writer in the corpus is BYD's `BydDevelopmentTools` (shared UID `android.uid.system`,
  `/system/byd/devices/users/priv-app/`), TestTools → *Wireless adb debug switch*:
  `LogControlAndTestToolsActivity:386–391` writes `persist.sys.adb.wiress.enable`,
  `sys.connect.adb.wiress` and, through BYD's `SystemProperties.setHost`, the same property on
  the fission host side. Unlike the FSE copy of this app, the IVI copy does not write the
  property again when the screen opens (`G0()` only reads).
- That app's only `BOOT_COMPLETED` receiver starts repair mode and nothing else. No component
  in the decompiled corpus sets `sys.connect.adb.wiress` at boot, and a `sys.` property does not
  survive a kernel reboot.
- adbd falls back to `persist.adb.tcp.port` when `service.adb.tcp.port` is empty (the string
  is in `/system/apex/com.android.adbd/bin/adbd`; this is AOSP behaviour).

What keeps 5555 open across a full reboot on 2605 is therefore **open**:
`persist.adb.tcp.port`, a native daemon outside the corpus, or whatever the remote unlock
wrote. Also open: whether these reports mean every wake from sleep or only full reboots. The
car's sleep is a quickboot (the kernel and init keep running, so properties survive), and that
is a different event from a kernel reboot. One read-only measurement on the working car
settles the first question, and it should be taken before any OTA:

```bash
adb shell 'getprop | grep -iE "adb|wiress|usb.config"'
```

Since 2026-10-08 the product reads the deciding values itself, with no host ADB. Each runtime pass
with a trusted shell reads them, and **Сервис → Технические сведения → Восстановление ADB**
shows them under the restore's own rows (a section of its own, «Восстановление порта ADB», until
2026-10-18); see [Consequences for the product](#consequences-for-the-product). A screenshot of
that section taken after a full reboot answers the first question for that car.

### Reopening 5555 through wireless debugging

Owners describe a restore that uses Android's own wireless debugging to ask adbd for
`tcpip:5555`. Every step is stock AOSP on this image:

1. While classic ADB still works, the app grants itself `WRITE_SECURE_SETTINGS` with
   `pm grant` over its own shell. The manifest must request the permission. Denza Apps has done
   both since 2026-10-08 (`AdbPortRestore`, below); until then it did not request it.
2. After the reboot it writes `Settings.Global.adb_wifi_enabled = 1`. `AdbService` and
   `AdbDebuggingManager` are unmodified (`AdbDebuggingManager` handler case 11, about lines
   838–858, and `verifyWifiNetwork` at 1115). With no Wi-Fi the setting is put back to 0. On a
   BSSID that is not trusted, the framework starts the network confirmation and also puts it
   back to 0. A write that does not stick for about a second therefore means the dialog is up.
3. The dialog is SystemUI's `WifiDebuggingActivity`, and it is stock. It has no
   `persist.sys.factory.version.flag.config` bypass, unlike `UsbDebuggingActivity` above. Its
   Allow button ignores obscured touches (`lambda$onCreate$0`, flags 1|2). An accessibility
   `ACTION_CLICK` is not a touch, so a service can press it. *Always allow on this network*
   stores the BSSID, and a phone hotspot gets a new BSSID each time it starts, so on a hotspot
   the dialog comes back after every reboot.
4. Try the valid port in `service.adb.tls.port` first. If it is missing or the connection does
   not restore 5555, discover `_adb-tls-connect._tcp` over mDNS. Only an advertisement from one
   of the unit's own addresses counts; advertisements queued behind a remote host must still be
   resolved. Local Wi-Fi does not need validated internet access.
5. Connect to that port: `CNXN`, adbd answers `STLS`, then TLS 1.3 with a self-signed
   certificate around the app's RSA key. adbd checks that key against `adb_keys`
   (`adbd_tls_verify_cert`), the same file that *Always allow* on the classic prompt writes.
   No pairing code is needed.
6. Open `tcpip:5555`. adbd sets `service.adb.tcp.port` and restarts, and the reply may come
   back as EOF. Success is the classic port answering again, not the reply.

*Always allow* in the classic dialog writes a user key to `/data/misc/adb/adb_keys`; it does
not promote it to a system key. In this image `AdbDebuggingManager.AdbKeyStore` reads system
keys from `/adb_keys` (`SYSTEM_KEY_FILE`, lines 1431–1447), while `isKeyAuthorized` (1756–1768)
applies `adb_allowed_connection_time` to user keys (one week by default, unlimited only when
that setting is zero). A persisted “trusted before” flag is therefore only a prerequisite for
trying restoration. After a long idle period the same certificate may be refused; the product
must not silently pair a new identity or claim that remembered trust is current authorization.

The positive button is the stock alert's `android:id/button1`. The framework resource for the
checkbox is `android:id/alwaysUse` (`com.android.internal.R.id.alwaysUse = 0x01020239`); a Java
class name is not a resource package. Decompiled framework resource aliases are unreliable,
so exact accessibility IDs and actual clicks still need a window dump on the car.

**This keeps ADB open; it does not open it.** Every one of these preconditions has to hold:

- The app's key is already trusted.
- `WRITE_SECURE_SETTINGS` was granted before the port closed.
- Android 11 or later (this car runs 13).
- Wi-Fi is connected. The framework refuses wireless debugging without it.
- The OTA left wireless debugging and `adb_enabled` working. What 2606 changed is not known
  here.

A car where ADB was never opened gets nothing from this. Neither does an update installed before
the permission was granted.

### Consequences for the product

| Claim | Status | Where |
| --- | --- | --- |
| 2605 opens 5555 through `sys.connect.adb.wiress`, written only by BYD's developer tools | firmware | `init.rc:1685`, `LogControlAndTestToolsActivity:389–391` |
| Who sets it, or `persist.adb.tcp.port`, after a full reboot on 2605 | open | getprop above, or «Технические сведения → Восстановление ADB» on the service page |
| Denza Apps reads `persist.adb.tcp.port`, `service.adb.tcp.port`, `sys.connect.adb.wiress`, `persist.sys.adb.wiress.enable` and `adb_wifi_enabled` over its trusted shell once per runtime pass, read-only, and shows them on the service page | code | `AdbPortReadout`, `AdbPortRestoreReport` |
| 2606 closes 5555 after a reboot | open | owners' reports only |
| The wireless-debugging path and its dialog are stock on 2605 | firmware | `AdbDebuggingManager`, `WifiDebuggingActivity` |
| Feature clients still use classic 5555; the restore manager can reopen it over STLS using the same identity | code, vehicle acceptance pending | `LocalAdbClient.PORT`, `LocalAdbTlsClient`, `AdbRestoreManager` |
| Denza Apps requests `WRITE_SECURE_SETTINGS` and grants it to itself over its trusted shell on every runtime pass where it is missing | code | `AndroidManifest.xml`, `AdbPortRestore.prepare` |
| That self-grant succeeds on this car | open | `WRITE_SECURE_SETTINGS` in «Технические сведения → Восстановление ADB», after one trusted runtime pass |

The four parts (permission preparation, STLS/discovery, the network-dialog accessibility rider,
and the Wi-Fi waiting gate) are implemented locally as of 2026-10-08. The wire handshake,
SystemUI click and boot behavior remain pending on the car; no 2606 image has been added.

On every runtime pass that has a trusted shell, `DenzaAppRepository.startAdbRuntime` hands
`AdbPortRestore.prepare` one job on its own thread. If `checkSelfPermission` says the permission is
missing, it sends `pm grant dev.denza.apps android.permission.WRITE_SECURE_SETTINGS` over a
persistent shell and checks again. Nothing else is written. A held permission is left alone.
Then, on the same shell, one read-only command (`AdbPortReadout.COMMAND`) reads
`persist.adb.tcp.port`, `service.adb.tcp.port`, `sys.connect.adb.wiress` and
`persist.sys.adb.wiress.enable` with `getprop`, and `adb_wifi_enabled` with `settings get global`.
The answer is kept in memory until the next pass. A refusal or a transport failure in either step
is recorded and never raised, so it cannot fail the pass, and one failing step does not skip the
other. A failed read keeps the last answer and says when it was taken.
**Сервис → Технические сведения** shows the result in a section of its own, **Восстановление
порта ADB**. Its `WRITE_SECURE_SETTINGS` row is read live and says how the permission came to be
held, or why it is not: *выдано*, *выдано приложением*, *не выдано: <what `pm` said>*, or *не
выдано, ждёт доступа к ADB* before any trusted pass. Under it are the five values, *не задано*
for an unset one and *—* before anything was read, and **Прочитано**: how long ago, or the
failure. The section is a model of its own (`AdbPortRestoreState`, `AdbPortReadout`,
`AdbPortRestoreReport`), so a later restore can add its rows to it.

> **Superseded 2026-10-18:** these rows are the second half of one section, «Восстановление ADB»,
> under the restore's own; the restore's copy of `WRITE_SECURE_SETTINGS` is gone and this live one
> stays — see [The page after a boot](#the-page-after-a-boot-2026-10-18).

The rule for the car follows from the preconditions: a build that holds the permission has to be
on the car before such an OTA is installed.

### Direct system route to the ADB switch screen (2026-11-21)

The direct route establishes the engineering menu's verification state and
requests the ADB switch screen through BYD's system diagnostics. The target is
`com.byd.byddevelopmenttools.LogControlAndTestToolsActivity`, the **LOG control /
Test tools** screen with the USB and wireless ADB switches. Its manifest declares
`android:exported="false"`, so the launch relies on a system component.

Both module markers required by the route are present in the Development Tools
and diagnostic components of IVI build `34.1.33.2605218.1`. The evidence comes
from static review. On-vehicle confirmation is pending. Opening the screen,
turning on ADB, and authorizing an ADB key are separate operations.

## Autonomous restore implementation (2026-10-08)

Status: local implementation and tests; **vehicle acceptance pending**. This is the stock AOSP
wireless-debugging path, implemented independently. It does not write BYD's wireless properties,
clear authorization queues/keys, pair a new key or send anything to the camera package.

`AdbRestoreManager` owns a pure `AdbRestoreSystem` seam. `AndroidAdbRestoreSystem` supplies passive
classic shell probes, Settings, property reading, local Wi-Fi, `AdbTlsDiscovery`, the shared
accessibility repair and normal runtime recovery. `LocalAdbTlsClient` in `:dishare-bridge`
presents the exact `AdbKeyStore` RSA identity in a cached self-signed certificate. BouncyCastle
1.86 builds only that envelope with an explicit local provider; it is never globally registered.
The protocol follows [AOSP's STLS constants](https://android.googlesource.com/platform/packages/modules/adb/+/refs/heads/main/adb.h),
with TLS 1.3 and no public-key request or pairing. All destinations must match loopback or a local
interface, checked both when resolving mDNS and before connecting.

The function defaults to ON (`adb_restore`, `adb_restore_enabled=true`). Successful classic or
Rescue checks persist `trusted_before`; this is historical evidence, not a guarantee against
key expiry. The first real passive classic probe wins: when it succeeds the state is `NotNeeded`,
no `adb_wifi_enabled=1` is written, and permission/accessibility preparation happens while the
trusted shell is still available. `AdbPortRestore.ensurePermission` and the existing preparation
pass share a grant lock, so the missing permission is not concurrently granted by two owners.
A ready accessibility service - switched on and bound, `AccessibilityHealth.ready`, the check every
rider uses since 2026-10-09; before it, bound alone - is left alone. Any other joins `AccessibilityRepair.repair`
and its existing ordered transaction; transient failures get two more attempts, 15 seconds apart,
with a generation guard before queued writes. Other features' requests still own their shared repair.

When classic access is absent, restoration needs prior trust, the permission, Android 11+, and
connected Wi-Fi (internet validation is unnecessary). Missing trust/permission is `NeedsActivation`,
missing Wi-Fi is `WaitingWifi`. A changed network is checked at every asynchronous boundary. The
manager writes `adb_wifi_enabled=1`, waits 1.5 seconds and treats a system rollback as `NeedsDialog`.
A fresh rollback starts delays 2/5/10/15 seconds (then 15), at most five minutes on that network.
Settings writes within that wave have a 15-second interval; passive hints honor the persisted
10-minute cooldown. A suppressed write cannot create a new wave. An exhausted network waits for a
new network, confirmed success or the explicit `settings` hint. The network/time and outcome/time
pairs are stored atomically.

> **Superseded 2026-11-19:** a wave's retry no longer writes. Every write raised one more network
> dialog on top of the one waiting (about twenty in a wave), and an approval sets
> `adb_wifi_enabled=1` by itself, which the retry reads. The 10-minute per-network cooldown now
> holds for every request that does not force, retries included, so a wave has one write - the
> attempt's - and reads after it. A forcing request (`settings`: «Сервис» opened; `switch`: the
> restore's switch turned on; `gate`: the gate's or the recovery dialog's button) still writes at
> once and starts its own wave. An exhausted network still waits for a new network, a success or a
> forcing request, however long ago its write was: its dialog stands unanswered, and one more every
> ten minutes would only be a slower stack. The trade: a dialog the driver dismissed comes back only
> with a forcing request (or, before any wave ran out, after the cooldown), where it came back within
> 15 s; and the 15 s rewrite was also what reached a dialog the accessibility service missed - the
> rider presses on a window-state event, and a service bound after the dialog came up saw none
> until the next dialog. The service is now made ready before the write, and on connecting it looks
> at the windows already up and presses a network dialog standing there
> ([The dialog's service before the write](#autonomous-restore-implementation-2026-10-08)).
> `AdbRestoreManagerTest` holds one write per wave, an approval mid-wave, a forcing request mid-wave,
> and an exhausted network that passive hints do not write however late, a forcing request does and
> another network does.

**The dialog's service before the write (2026-11-19; code and unit tests, not on a car).** The
preparation above runs only where there is a shell: on the classic path and after a restore. A
cold start with 5555 closed - the case the restore exists for - has none, and nothing checked the
service before `adb_wifi_enabled=1` raised the dialog. Now, after the cooldown check (a suppressed
write prepares nothing) and just before the write, `AdbRestoreManager.readyDialogService` reads the
shared health: bound (`AccessibilityHealth.ready`) is left alone; listed and within its bind
deadline (`available`) is waited for and never rewritten; anything else is listed in this process
by `AccessibilityRepair.repairInProcess` with the `WRITE_SECURE_SETTINGS` the restore already
needs, then waited for. The wait is 3 s (`DIALOG_SERVICE_BIND_WAIT_MS`: the repair's own 2 s bind
grace and a second of margin), polled every 100 ms. Nothing here is fatal: an enable that throws or
a service that does not bind leaves the write to go ahead, and an attempt abandoned meanwhile writes
nothing.

When something is to be done (an enable, a wait, or both: up to about 7 s with the split on), the
manager publishes `Connecting` first, so the gate shows «Восстановление доступа» with the ring rather
than the state before it; a bound service publishes nothing early and costs no time. `Connecting` is
honest here - the restore is under way towards the port - and the alternatives are not: `NeedsDialog`
names a dialog not yet raised, and a new state would be a new row in the gate's normative order for
seconds of screen time. Its other meanings hold: the boot record reads «восстанавливается» and then
the outcome, and the dialog wave starts as before, after the write's `NeedsDialog`. Every exit after
it publishes a final state: the write reverted is `NeedsDialog`, the write held is `Connecting`
proper and the restore's own end, a network that changed or went away leaves through
`leaveConnecting` (`WaitingWifi`, another attempt, or `Failed` after three), and an abandoned
attempt leaves what the switch put there. A suppressed write never gets here
(`AdbRestoreManagerTest`, the early-publish tests).

The in-process enable is the shell repair's transaction (`DenzaAccessibilityRepairController`) over
another boundary: `SecureAccessibilityServiceList` writes `Settings.Secure` where
`AccessibilityServiceSettings` sends `settings put`. So it keeps the shell's properties: every other
application's entry stays as it stood and in its order; ours are removed and listed again once each,
the shared service first; `accessibility_enabled` is set to 1 with the listing; the split's service
is listed only while the split is on, last, after a 2 s pause for the shared one, and the split's
lease is recorded as the shell repair records it (`DenzaAccessibilityEntries`, tested in
`DenzaAccessibilityEntriesTest`). It waits out a bind the system has under way, does not join the
shell repair's flight (one under way with the port closed is about to fail), and rewrites under the
setting's lock only if the service is still not available there. It skips the overlay grant, which
needs the shell and which the dialog does not.

«Технические сведения → Восстановление ADB» has one more reading, **Служба перед диалогом**, kept
across restarts: `bound`, `binding, bound`, `enabled, bound`, `… not bound in 3 s`, `enable failed:
<exception>` or `missing, no permission`.

The shared accessibility service (`SimulcastAccessibilityService`) hosts `WifiDebuggingDialogAutoAllow`
through `WifiDebuggingDialogRider`, which it hands every window-state event. It accepts only the SystemUI
`WifiDebuggingActivity` and the exact event window, follows the event source to its root, or uses
that `windowId` in `service.windows` when the source is missing. It finds Allow before changing a
checkbox, checks actual `ACTION_CLICK` results and allows once if the checkbox is absent/refused.
There is at most one pending 300-ms layout retry per window, and the wish is checked again before
each click. No other SystemUI authorization dialog is touched. Checkbox/button IDs still need
confirmation in a live window dump.

**A dialog already up when the service connects (2026-11-19; code and policy tests, not on a
device).** With one write per wave, a service that binds later than the 3 s wait above would never
see the dialog: its window-state event went to nobody, and no other comes while it stands. So the
rider, on connecting and only then (no polling, no other event types), offers each SystemUI window
in `service.windows` to the same `WifiDebuggingDialogPolicy.allow` - the same Allow and checkbox ids,
the same single press checked by its `ACTION_CLICK` result, the same `recordAutoAllow` and
`dialog-allowed` hint. A window carries no activity name, so `WifiDebuggingDialogPolicy.recognizes`
takes SystemUI's own title in its place: a visible node of that SystemUI window must say exactly
SystemUI's `wifi_debugging_title`, read from SystemUI's resources in the system's language (the
car's SystemUI has it, and `WifiDebuggingActivity` sets it as the alert's title). The USB
authorization dialog shares the ids and has its own title (`usb_debugging_title`), so it cannot
match; a SystemUI window that is not the dialog records nothing. There is no network check in either
entry: the dialog names the network, and the policy presses whatever network it asks about, as it
always has. The service already declares `flagRetrieveInteractiveWindows`, `flagReportViewIds` and
`canRetrieveWindowContent`; nothing was added. `WifiDebuggingDialogPolicyTest` holds the
recognition; what only a device shows is whether `service.windows` lists the dialog at the moment
of connecting, whether its title node is visible to the service, and whether
`createPackageContext` of SystemUI gives the title in the car's language.

A valid `service.adb.tls.port` is tried before mDNS. The resolver queues services and resolves
serially, filters remote addresses and stops its discovery registration once on every completion
or cancellation. TLS requests `tcpip:5555`; EOF after OPEN is an expected restart outcome, never
success by itself. The manager polls a real passive classic shell once a second for 15 seconds,
then rejoins `DenzaAppRepository`/`DenzaRuntimeCoordinator` recovery on `Restored`. The feature
helpers remain owned by their existing runtimes; there is no new generic daemon.

Main-process start, connected Wi-Fi/capability changes, Wi-Fi loss, `SCREEN_ON`/`USER_PRESENT`,
failed passive recovery checks and trusted runtime preparation provide hints. Hints coalesce,
attempts serialize, and OFF persists first, increments the generation, cancels the attempt/wave
and writes `adb_wifi_enabled=0` when permitted. A stale attempt cannot write it back to 1 or
restart the runtime. Opening «Сервис» sends the explicit cooldown-resetting `settings` hint.
«Сервис → Восстановление ADB» provides the switch and the same neutral readings as
`SupportDiagnostics`; the existing port-property section is retained.

> **Superseded 2026-10-18:** the page is a sentence, the switch and three rows about the last boot,
> and the technical page has one section with the port's readings in it — see
> [The page after a boot](#the-page-after-a-boot-2026-10-18).
 `WaitingWifi` has a neutral
gate with no ineffective action; technical failures stay in the report. Luminofor has full/narrow
restore-page fixtures and a Wi-Fi gate fixture.

The remaining acceptance must identify the same-signed APK by hash and start from the documented
baseline. First prove on 2605 that live classic access leaves `adb_wifi_enabled` unchanged and no
network dialog appears. Only a separately owned run may then close 5555: verify the real STLS
handshake, property/mDNS, exact SystemUI IDs/clicks, hotspot BSSID changes, restored feature
runtimes, OFF during a dialog/discovery, and the crash buffer. Local fake-system tests and emulator
board comparisons do not establish these car-side behaviors or anything about 2606.

Local validation on 2026-10-08: 1711 Denza Apps tests, 53 bridge tests and 14 Car ADB Gateway tests
passed; both product debug APKs built. Seven service/gate boards were rendered against the API-35
emulator (2560×1600, 320 dpi). The new full/narrow restore page compared at 1.14%/2.67% moved
pixels (mean 1.30/2.33 levels), and the Wi-Fi gate at 0.60% (mean 0.88). Visual inspection of the
overlays found aligned rows and controls; residue is text antialiasing and the emulator's gesture
bar. Screenshots and validation metadata live in `captures/adb-restore-20261008/` (untracked).

### The page after a boot (2026-10-18)

Status: code, unit tests and emulator boards; on the car since 2026-10-18 18:18 (`71c1686b`); the
first reading after a reboot is still to come.

The owner opened «Сервис → Восстановление ADB» and could not tell whether a restore was needed,
whether one had been tried, or what had happened. The code explains it:

- The page showed the last check alone. Every hint is a check - the app starting, the screen,
  Wi-Fi, the watchdog - and each wrote its outcome over the last one. Opening «Сервис» is a hint
  too (`settings`, which resets the cooldown), so the page always showed the check its own opening
  had made a second before: «Триггер: settings» and the time of the tap.
- A restore was erased the same way: the first check after it found the port open and wrote
  `not-needed` over `restored`. A non-empty «TLS-порт» was the only trace left.
- «Состояние» and «Последний исход» were one value written twice (`publish` sets both from
  `state.label()`). `WRITE_SECURE_SETTINGS` stood in two sections of «Технические сведения», one
  remembered at the last check and one read live, so they could disagree. «Wi-Fi» showed `wifi`:
  on Android 12+ a `NetworkCapabilities` read without location info redacts the SSID, and the
  placeholder was all there was. The whole page was printed again as a section of the report.

The fix keeps a record per boot, `AdbBootRecord` in `AdbRestoreManager`, one preference value
(`boot_record`) written whole:

- A boot is told by `Settings.Global.BOOT_COUNT`; where it cannot be read, an elapsed-realtime
  reading below the last one written means a later boot. An earlier boot's record is not loaded.
- The first look after the boot is kept: `OPEN`, `CLOSED`, or `REFUSED` (the key refused).
- A look that finds the port closed after it last worked starts a closure (`closedAtMs`).
- Every published state that means work moves the outcome (`CONNECTING`, `WAITING_WIFI`,
  `NEEDS_DIALOG`, `NEEDS_ACTIVATION`, `FAILED`, `RESTORED`). `NotNeeded` changes it only when the
  restore had not finished, to `RETURNED`: access came back, not by the restore. A check that finds
  the port open after a restore leaves `RESTORED` and its time alone.

The page, in `AdbRestoreReport`:

- A sentence (`status`): «Доступ есть, восстанавливать не нужно», «Доступ есть: после
  перезагрузки его вернуло приложение», or, orange or red, what it waits for or why it cannot.
- The switch «Восстанавливать автоматически», saying what it does; the old note is gone.
- «Последняя перезагрузка» (`bootRows`): «Когда», «Доступ после неё» (был сразу / был закрыт /
  ключ не принят), «Восстановление» (не понадобилось / удалось в 08:11, за 23 с / ждёт Wi-Fi /
  не вышло в … / доступ появился в …).
- The row on «Сервис» says the outcome (`summary`), in its tile colour when it needs somebody,
  instead of «Автоматически после перезагрузки» on every car.

«Технические сведения» has one «Восстановление ADB» section (`technicalRows`, then
`AdbPortRestoreReport.rows`): «Включено», «Перезагрузка» with the boot count, «После неё», «Последняя
проверка» (state, time and what made it, in words), «TLS-порт», «Сетевой диалог», «Повторы», then the
live `WRITE_SECURE_SETTINGS`, the five port values and «Прочитано». Turning the switch on is its own
hint, `switch`, forcing like `settings`.

Boards `sheet-service-restore`, `sheet-service-restored`, `sheet-service-restore-wifi` and
`one-sheet-service-restore` draw the three cases; `SheetFixtures` builds the record from the board's
`adbRestore` times of day. Against the API-35 emulator the eight service boards that
changed compared at 0.72–2.29 % of pixels moved (mean 0.84–1.97 levels), antialiasing only.

On the car (2605 image), seconds after `adb install -r` on 2026-10-18 at 18:18, the record read
back with `run-as` was `140|1792269809297|66880753|OPEN|0||0`: `BOOT_COUNT` is readable from the
app's own UID (140), the boot is 17.10 at 23:43 (uptime 18.6 h), and the first look found the port
open with nothing to restore. That first look is the install's, not the boot's: a record begins at
the first look its process makes, and an update starts the process long after the boot.

What the car has to show: after a full reboot on a 2605 image, the page says «был сразу» and
«не понадобилось», and opening «Сервис» again does not change either.

### The gate hidden while a restore connects (field report, 2026-11-19)

Status: read from the code of 0.7.0/0.7.1 against a field report; **not reproduced on a car**, and
the «Технические сведения» readings of the reported car have not been seen. No image of the newer
firmware is in the corpus, so why the restore fails there is not known.

The report: on newer firmware the app opens, a dialog with one wide blue button is on screen for a
fraction of a second, and then the dashboard stands with every tile disabled and nothing over it.
A reboot changes nothing.

The dashboard in that picture is one state of the code and no other:
`adbStartupBlocked && !adbStartupOverlay.visible` in `DenzaAppsScreen` - the phase is not `TRUSTED`,
so `DashboardBody(enabled = false)` and the invisible input shield are up, and
`AdbStartupGatePolicy.overlay` returned `visible = false`. It does that for `UNKNOWN`/`CHECKING`,
which a passive check leaves within seconds (900 ms to connect and 2.5 s to read per address), and
for `AdbRestoreState.Connecting`, which outranks the phase.

`Connecting` is not short. With `trusted_before`, `WRITE_SECURE_SETTINGS` and Wi-Fi in place, and
`adb_wifi_enabled` holding, one attempt is the TLS `tcpip:5555` request (5 s to connect and 5 s for
each read), 15 s of classic probes (each up to 1.5 s), up to 45 s of mDNS discovery, a second TLS
request and 15 s more of probes before it publishes `Failed`: with the 1.5 s settings settle in front,
up to about 100 s. (The figure was given as 75 s until 2026-11-19, without the two TLS requests and
the probes' own time.) And attempts follow one another:

- every passive check that ends `UNAVAILABLE`, `ERROR` or `AUTHORIZATION_REQUIRED` sends the
  `recovery` hint (`DenzaAppRepository.onAdbRescueChanged`), and the autoload window makes five of
  them in 32 s, the app's opening one more;
- every `onCapabilitiesChanged` of the Wi-Fi network sends `wifi`, and a signal-strength change is
  one;
- the gate's own «Проверить доступ» under `Failed` runs a check, whose failure is a hint.

A hint that arrives during an attempt waits and starts the next one the moment this one ends, so
`Failed` - the only state of this loop with a gate, and through «Что такое ADB» the only door to
«Сервис» - is on screen for milliseconds between two `Connecting`. That is the dialog that flashes
when the app is opened: the last published state is drawn, the entry check fails at once on a
closed port, and the next attempt hides it. On a fresh process the same happens with «ADB недоступен»
while the settings write settles (1.5 s).

The car this fits has had the app trusted once (the two preconditions are written only then) and
closes 5555 at every boot, which is what owners report of builds after 2605. The restore was built
for exactly that car; where it does not succeed, it takes the gate away instead.

What to ask of a reported car: whether the app ever worked on it, the title of the dialog in a
frozen frame of the video («Восстановление доступа», «ADB недоступен», or SystemUI's network
confirmation), and the «Восстановление ADB» section of «Технические сведения». The page is reachable
on 0.7.x only by turning the head unit's Wi-Fi off first: `WaitingWifi` has a gate that stays, with
«Что такое ADB» and its seven taps; the restore's switch on «Сервис» then ends the loop.

Since 2026-11-19 the code holds three rules (code and unit tests; not on a car):

- A blocked dashboard always has a gate once the first check is over. `Connecting` shows
  «Восстановление доступа» over «Возвращаем доступ через Wi-Fi» with the working ring and «Что такое
  ADB», and no other button. `Restored` shows the same gate while the phase is still the closed
  port's (`UNKNOWN`, `CHECKING`, `UNAVAILABLE`, `ERROR`), so «ADB недоступен» does not flash between
  the restore and the check that says `TRUSTED`; over a phase that wants the driver it is that
  phase's gate. `WaitingWifi`, `NeedsDialog` and `Failed` still outrank the phase. The only blocked
  state without a gate is the first passive check of a process (`AdbStartupGatePolicyTest`, which
  walks every phase under every restore state, under a restore switched off and with none).

  > **Superseded 2026-11-19:** a look that read Android's switch off outranks every restore state:
  > the restore cannot open a port the switch keeps shut, and its ring hid the one sentence that
  > helps. The order is [The access state](#the-access-state-and-what-shows-it-2026-11-19)'s table.
- `Connecting` ends. An attempt that has published it and stops because the network changed (the id
  is the BSSID, so roaming between access points of one Wi-Fi is a change) or went away publishes
  `WaitingWifi` without Wi-Fi, and otherwise queues a fresh attempt on the new network. Before,
  with no hint coinciding, the state stayed `Connecting` and the ring turned for good. Three such
  restarts in a row, with no attempt run to `Restored` or `Failed` between, end in `Failed` (`network
  kept changing`, held on the network seen last), so an id that never settles gets the gate with its
  button; a finished attempt, `wifi-lost`, the switch or a forcing request starts the count again.

  > **Superseded 2026-11-19:** not in every case. The attempt a network change restarts inherits
  > `Connecting`; if it ends early in its own settings write because the network changed again, only
  > its predecessor's exit cleared the state, so it stands until the next hint
  > ([Known limits](#known-limits-2026-11-19), review finding 5).

  > **Superseded 2026-11-19, later the same day:** an attempt that stops in its settings write
  > because the network changed now leaves through the same exit as after the TLS request
  > (`leaveConnecting`), so an inherited `Connecting` ends there too. It was needed for the
  > `Connecting` published while the dialog's service is made ready
  > ([The dialog's service before the write](#autonomous-restore-implementation-2026-10-08)).
- A re-check does not take a standing gate down. `AdbRescueSnapshot.recheckOf` holds the phase a
  check is looking at again (`UNAVAILABLE`, `AUTHORIZATION_REQUIRED`, `AWAITING_CONFIRMATION`,
  `ERROR`); the gate keeps its title, text, reading and buttons and only the ring replaces the
  glyph, and its button does not answer while the ring turns (a press used to send the restore
  another forcing `gate` hint). The recovery dialog stays open through the check with its words
  (`recheckMessage`, `recheckDetails`) and buttons in place and the buttons inactive; «Проверяю
  доступ…» is the access row's on «Сервис». «Разрешить новую попытку» is a re-check too: the phase
  goes to `UNKNOWN`, so nothing can be requested before a check says the key is refused, and
  `recheckOf` keeps the gate it was pressed on through the reset and the check that follows. It
  used to take the gate down, and the recovery dialog with it.
- A restore that failed on a network is not restarted by passive hints on that network
  (`AdbRestoreManager.FAILED_COOLDOWN_MS`, 10 minutes, in memory only: a new process gets one fresh
  attempt). The classic probe still runs on every hint, so a port that opens by itself is
  `NotNeeded` and a refused key is `NeedsActivation`. The hold ends with the screen coming on
  (`screen-on`), with Wi-Fi lost (`wifi-lost`, `WaitingWifi`), on another network, with `NotNeeded`
  or `Restored`, with the switch, and with a forcing request: «Сервис» opened, or a press on the
  gate's button, the recovery dialog's or the service panel's (`gate`, «нажата проверка доступа» on
  the technical page). The `Failed` gate's «Ожидаем следующего подключения к Wi-Fi или пробуждения
  экрана» is what the code does. Hints that arrive during an attempt merge into one request, whose
  trigger is the newest; the screen coming on (`wake`), a forcing press and a dialog wave's `retry`
  are flags merged with OR, so a passive hint after them no longer cancels what they asked for.
  Hints queued during an attempt that then fails are held like any other on that connection. A
  `wifi-lost` during an attempt starts a new connection: the attempt notes the connection count
  when it starts and sets the hold only if the count has not moved, so a drop and reconnect to the
  same router during a failing attempt is not held by that failure.

  > **Superseded 2026-11-19:** a dialog wave's `retry` is no longer a flag. It existed for the
  > retry's 15 s write interval; a retry now only reads, under the same cooldown as any passive hint
  > ([Autonomous restore](#autonomous-restore-implementation-2026-10-08)).

### Recovery path comparison (2026-11-19)

Static comparison of release 4.4.2 (`94eae05fc95c7cd88554e954dbca29d5c3f06cf9`)
with Denza Apps `5dcb6080`. The comparison release and its main branch were at
the same commit. Source and test cases were read. No build, vehicle test or
product code change was performed.

Both implementations check the classic channel first, can use a permission
already retained from an authorized shell session to enable stock wireless
debugging, and try the published TLS endpoint before local mDNS. They allow
for the TLS connection to close when the listener restarts and check classic
ADB afterwards. Denza Apps checks actual shell output and stops the port
restore on a definite key refusal. The comparison implementation's dedicated
restore check uses its existing client's connect result, which can reuse a
socket that has not yet observed a remote close.

| Difference in the comparison release | Relevance to Denza Apps | In Denza Apps |
| --- | --- | --- |
| Before wireless debugging, a separate branch attempts to bring the classic listener back through Android's global ADB switch and vendor settings. If something changed, it makes three short checks. Failure proceeds to the wireless path. | Denza Apps treats a read of the Android ADB switch being off as a distinct state. The comparison tests use fakes for the setting writes. Field confirmations after the combined 4.4.0 changes do not identify the branch that worked. | Not adopted: a new kind of system write (Android's ADB switch, vendor properties) with no reading from this car of what it does |
| It checks whether the accessibility service is bound before raising the network confirmation dialog and allows up to 3 s for it to bind if preparation was needed. | Denza Apps prepares the service on the healthy classic path and after restoration. A service that became unavailable in between can be late for the first dialog. Record its health at the time of the dialog before drawing conclusions about this failure. | Adopted 2026-11-19: the service is made ready in-process before the write, with a 3 s wait, and its health is recorded ([The dialog's service before the write](#autonomous-restore-implementation-2026-10-08)); code and unit tests, not on a car |
| A wave checks for confirmation over up to five minutes but keeps the same 10 min per-network write cooldown during polling, apart from an explicit settings request. This change followed reports of stacked network dialogs. | Denza Apps has the same bounded wave but can issue another settings write every 15 s while it runs. The network dialog is independent of the RSA authorization prompt. The comparison supports checking whether one settings write followed by reads is sufficient on the affected firmware. | Adopted 2026-11-19: a retry reads, one write per wave ([Autonomous restore](#autonomous-restore-implementation-2026-10-08)); code and unit tests, not on a car |
| A tracking-service watchdog pings the helper every 30 polling ticks, limits restarts to one per minute and sends recovery hints after restart attempts. Wi-Fi availability and the edge into validated Wi-Fi also send hints. | The watchdog observes helper health. It gives a recovery trigger during idle use if that helper fails, while a healthy helper can coexist with a lost ADB channel. Denza Apps handles feature failures directly and keeps a separate input for Wi-Fi loss. | Not adopted: not applicable - Denza Apps has no resident helper of that kind to watch; features report a lost channel themselves |

Two field replies after 4.4.0 reported recovery on DiLink 5.0 after earlier
problems on firmware 2606 and 2608. These reports establish that the combined
changes helped on those installations. They do not identify the recovery branch
or establish cold-boot recovery without Wi-Fi.

The recovered transport, trusted key and healthy feature runtime are three
separate observations. The existing Denza checks for definite refusal, network
changes, the per-network failure hold and actual shell output still apply. The
comparison does not establish a way to renew a revoked key or a successful
cold-boot restore on the reference vehicle.

Evidence in the ignored capture `captures/adb-restore-comparison-20261119/`.
Relevant points in the comparison source are `AdbRestoreManager.kt:304`, `:351`,
`:429`, `:540`, `:580`, `TrackingService.kt:1466`, `:1747` and
`AdbProtocolClient.kt:77`. The classic path and service order are covered by
`AdbRestoreClassicFirstTest.kt` and `AdbRestoreServiceFirstTest.kt` respectively.

## Dipilot identity rescue (local review, 2026-10-08)

`experiments/dipilot-adb-rescue` is an isolated APK, included only with `-Pexperiments`.
The owner explicitly chose **approval**, including `alwaysAllow`, rather than rejecting queued
requests. This does not change the product's disabled queue-recovery policy above.

The probe's `DipilotIdentity` was compared with the static byte arrays in
`com.byd.windowmanager.utils.adb.AdbClient` from
`~/Dev/denza/firmware/BydDipilot7.32.apk`: both the private PKCS#8 DER and the complete Android
public blob plus comment match. The single-class decompile is retained in
`captures/dipilot-adb-rescue-20261008/AdbClient.java`; it contains key material and is untracked.
No key material is printed in this document or in the probe's diagnostic log excerpts.

**Storage correction, 2026-10-13:** the original implementation embedded the private key as Java
string fragments. The tracked class now references generated key material. The owner's ignored
local file supplies the same identity; the public repository does not contain those fragments.

**Correction, 2026-10-09:** version 0.1.0 searched windows before reading the queue only when the
Dipilot shell check failed. With a trusted shell, the click fallback was inside the log-driven
pending-queue loop. An unknown queue skipped that loop even if the service was enabled. The
owner's photo (`photo_2026-10-09 14.07.21.jpeg`) shows both shell checks succeeding, native
`adb client authorized`, the service off, an unknown queue and no approvals. This proves access
with the Dipilot identity; it does not establish an empty queue or failure to recognize windows,
because no window scan ran. Version 0.2.0 removes the log condition from the initial window scan.

**Owner result, 2026-10-09, 0.2.0:** `photo_2026-10-09 15.48.09.jpeg` shows the service connected,
29 window scans, six windows in the last scan, zero recognized ADB windows with a button, zero
click attempts and zero accepted clicks. Shell works after window search and on the final new
connection. Both queue observations remain unknown; the retained native log shows trusted-client
authorization without queue markers, and no Binder approvals ran. This confirms that the earlier
scan-launch error is fixed on the car. The zero counter does not distinguish missing accessibility
trees, an unrecognized dialog text, or a missing positive button; neither an empty queue nor its
recovery is established.

**Owner result, 2026-10-09, 0.3.0:** the three `photo_2026-10-09 17.13.*.jpeg` images show an
initially disabled service, automatic secure-setting setup and an actual service connection.
Thirty scans saw five windows on the last pass; all five had trees. Two SystemUI roots had 63/48
nodes and no recognized ADB text; the other roots belonged to BydMate, the probe and
`com.byd.launcherhmap` (the latter on display 4). No ADB window/button or click was recognized.
The component check found none of its known Activity names in the two system snapshots. This
narrows the earlier unknown to absent/unrecognized ADB content in the accessible trees, rather
than missing trees or a scan that never ran. The 0.3.0 component parser omitted the firmware's
`UsbDebuggingActivityAlias`; 0.4.0 includes it, so those negative snapshots cannot exclude that
alias. Trusted Dipilot shell still works, while the native queue remains unknown. The owner
identified the app whose own connection fails as **Denza Apps**; the trusted Dipilot connection
does not submit that app's key or prove its trust.

The on-screen sequence in 0.5.0 is:

1. Press the single **«Восстановить ADB»** button. Opening the app alone does not start recovery.
   A four-line status stays below the button: Dipilot shell/service, Denza Apps key result,
   windows/recognized ADB windows/click attempts and accepted clicks, and the queue-log observation.
   Scan counts remain in the full report, which scrolls
   separately below it; selecting/copying that report does not need a second button.
   Attempt a passive shell connection with the Dipilot identity, execute a control-string command,
   and show **ДА** or **НЕТ** plus the failure reason before arming clicks. This Dipilot check
   submits no public key: possession of the private key alone does not make it trusted by the car.
2. If shell works, read the queue observation before window search. If the probe's accessibility
   service is off, use that trusted shell to add only this component to the current user's secure
   enabled-service list, preserving the other components, then enable accessibility. Verify the
   written settings and wait at most five seconds for the actual service connection. If shell
   is unavailable and the click service needs setup, open this service's Settings page (general
   accessibility settings as fallback). With a trusted shell, failed click-service setup instead
   continues directly to target recovery without taking the owner to Settings. When shell is
   unavailable, enable **«Ключ Dipilot»** there and return; the pending run resumes automatically,
   including after process death in Settings. Returning without enabling it does not loop through
   Settings. The report remains selectable for copying without another button.
3. Search accessible windows on all displays for up to twelve seconds and at most eight accepted
   clicks **regardless of initial shell success or PENDING/DRAINED/UNKNOWN queue logs**. Recheck
   shell after accepted clicks, while continuing to search for subsequent windows. The service
   has its own scan deadline, so a slow shell check cannot keep clicks armed indefinitely. Show
   whether the service actually connected, how many scans/windows it saw, how many ADB windows
   had a button, and how many `ACTION_CLICK` attempts Android accepted. These counters do not
   prove authorization. A completely hidden window may still be inaccessible to the service.
   In 0.3.0, retain up to sixteen latest window observations, keyed by display and window ID.
   Each shows its type, root package, node count and why it was skipped: no tree, other package,
   text not recognized as ADB, or recognized ADB without an Allow button. SystemUI ADB-related
   text and positive/negative button labels help identify localization mismatches; other app text
   and unrelated notification text are omitted, and key bodies are redacted. An unreadable window
   is recorded separately and does not stop inspection of the other windows. Recognition and
   approval rules remain the same as in 0.2.0.
4. Approve requests with `service call adb 1 i32 1 s16 '<current public key>'`, within a shared
   limit of five Binder approvals for this and the later target stage combined.
   This stage requires shell and a pending observation in all logcat buffers, including native
   `adbd`. Show queue observations before and after approvals with redacted excerpts. A first
   dispatched prompt counts as pending even without a second client. Missing logs and an
   approval without a native empty-queue marker mean **НЕИЗВЕСТНО**, not an empty queue.
   Verify Binder's exception code, then wait for a new confirmation or `no prompts to send`.
   Confirmation timestamps distinguish duplicate requests for the same key; an answered or
   drained historical request must not be reused. Accessibility clicks are disarmed during
   Binder approvals and used as a bounded fallback when the current key cannot be read.
5. If no click was accepted and shell is available, read `dumpsys activity activities` and
   `dumpsys window windows`. Print only whether SystemUI USB/wireless debugging Activity names
   occur in each snapshot. An empty, denied or timed-out dump is unknown, not evidence of absence.
   Component presence does not prove visibility, accessibility or a native pending queue.
6. With clicks disarmed and a trusted shell, run autonomous Denza Apps key recovery below,
   including passive target-key shell and reconnect checks. The owner need not separately open
   Denza Apps to establish whether its identity now works.
7. Repeat the passive Dipilot shell check on a new connection. Report shell trust and
   the queue independently. A retained empty marker says the queue was empty at that event;
   it cannot rule out later requests whose logs were lost.

Firmware evidence: `AdbService` enforces `MANAGE_DEBUGGING` on both approval and rejection;
`AdbDebuggingManager` checks the supplied fingerprint against `mFingerprints`, posts the response
asynchronously, and persists the key when `alwaysAllow` is true. A successful Binder reply therefore
does not establish that the fingerprint matched or that the native queue advanced.
`ActivityRecord.dump()` uses `Intent.toInsecureString()`, which normally prints only
`(has extras)`, so the `dumpsys activity` fallback cannot be relied on to expose the current key.
`AccessibilityController` populates visible windows and filters those that do not matter to
accessibility; requesting all displays does not reveal every hidden window.

Sources are the IVI 2605 corpus under `captures/split-firmware-20260923/jadx/services/` and
`jadx/systemui/`, plus AOSP
[adbd_auth.cpp](https://android.googlesource.com/platform/frameworks/native/+/refs/tags/aml_sta_331711010/libs/adbd_auth/adbd_auth.cpp),
where both `AllowUsbDevice` and `DenyUsbDevice` advance one dispatched prompt. Active clients can
continue adding requests, and a queue longer than the probe's bound can remain pending.
The 0.2.0 service setup follows the secure-setting observer in this vehicle's
`AccessibilityManagerService`; it uses shell privileges and adds no permission to the probe's
manifest. Local validation for 0.2.0: 39 unit tests pass, debug APK builds, lint has no errors.
The tests cover the owner's trusted-shell/unknown-queue scenario, service
activation/connection failures, continued search after clicks, approval limits, cancellation,
and preservation of other accessibility components. The 0.3.0 owner's photos establish service
activation and tree inspection; none of the three versions' owner runs established queue recovery.

Local validation for 0.3.0: 52 unit tests pass, debug APK builds, lint has no errors. Additional
tests cover window skip reasons and display identity, bounded/redacted observations, unavailable
system dumps, and the four-line status with the exact readings from the owner's 0.2.0 photo.

### Local key storage and history redaction (2026-10-13)

The owner requested preservation of the working identity locally and removal from published Git
history. `.local-secrets/dipilot-adb-rescue/identity.properties` holds the original `pkcs8Base64`
and `publicBlobBase64` members. The directory is owner-only, the file is mode `600`, and
`/.local-secrets/` is explicitly git-ignored. Its values are not reproduced in documentation,
commands, reports or a checked-in example.

The opt-in probe build generates `DipilotKeyMaterial.java` under its ignored `build/` directory
from that file, through the Android variant generated-source API. Missing input or invalid
base64 syntax stops the build; there is no replacement key, dummy identity or committed fallback. The existing
fingerprint and protocol tests verify that the preserved key is still the original identity.
The locally built APK necessarily contains the key so it can authenticate; it remains ignored
and must not be uploaded to a public release or artifact store.

The exposure audit found one matching source blob; its introduction commit is recorded in the
ignored local exposure report. It was reachable from `main` and
`denza-apps-v0.7.0`. Existing PR refs and the other remote heads/tags precede that introduction.
History redaction replaces the complete encoding and each original source fragment, including
the public-blob prefix, with `[REDACTED]`. The code and other history are retained. Old release
tags are historical snapshots: redacted key literals are deliberately unusable there; the current
probe obtains its identity from the local file above.

Before rewriting, private local bundles preserve both local and remote refs under the same
ignored owner-only directory. They must never be pushed. The rewritten mirror is checked across
all reachable objects before publishing, and an independent fresh clone verifies the published
heads/tags afterward. GitHub's cached views of old commit IDs require
[GitHub Support](https://docs.github.com/en/authentication/keeping-your-account-and-data-secure/removing-sensitive-data-from-a-repository#fully-removing-the-data-from-github)
for server-side garbage collection; changing branch/tag refs alone cannot prove those caches
were deleted. Other clones must follow the rewritten history without merging old ancestry back.

Verification on 2026-10-13: the rewritten mirror and an independent GitHub clone have zero
matches across all reachable objects. The two affected refs were updated atomically with explicit
leases on their previous SHAs; the other twenty-two remote refs stayed unchanged. Across 225
rewritten commits, tree changes were limited to redacting `DipilotIdentity.java`; the final tree
retains the local-input implementation above. All 84 probe tests pass, assembly and lint succeed,
and an assembly attempted without the local key fails even when previous generated outputs exist.
The local key was restored byte for byte after that check.

The GitHub contents API still returns the original file when addressed by its introduction SHA.
The response was inspected internally and not printed or saved. Full removal from GitHub is
therefore **pending Support**, despite clean branch/tag history. A ready-to-send support request
and the ref/commit maps are retained locally under `.local-secrets/dipilot-adb-rescue/`; they
contain repository metadata and no actual key material.

### Denza Apps key recovery (0.4.0, local, 2026-10-09)

**Superseded by 0.5.0 below:** this version could only inspect public-key persistence and left the
signed connection check to the owner. An unavailable or differently formatted system fingerprint
prevented its approval attempt. That is not sufficient for autonomous recovery or acceptance.

The owner requested reauthorization of the **existing** Denza Apps identity. Android runtime
permissions and ADB RSA trust are separate. The product's `DenzaLocalAdb` uses the comment
`denza-apps@denza`; the shared `AdbKeyStore` stores its pair in
`getNoBackupFilesDir()/adb_auth_key_v1`, with legacy `adb_auth` SharedPreferences migration.
An app update preserves this identity. No target key is generated, replaced or removed by this
probe. In 0.4.0 its only target storage read returned public X.509 RSA DER.

The explicit button adds this bounded stage after window/queue inspection:

- Run `run-as dev.denza.apps sh -c ...` over the trusted Dipilot shell. Read the eight-byte
  file header and the four-byte public length, then emit only the public member; skip the
  private member. If the atomic file is absent, extract only the `public_x509` XML value from
  legacy preferences. A missing/non-debuggable target or malformed public key stops this stage.
  Host-shell fixture tests prove the extraction does not export or change a synthetic private
  member. The owner photos received 2026-10-10 subsequently establish public extraction on this
  head unit; they do not establish permission to execute the 0.5.0 helper.
- Convert the RSA-2048/65537 public DER to the 524-byte Android ADB blob and display its
  fingerprint. Read `dumpsys adb` internally. A matching blob in `user_keys` or `system_keys`
  establishes that the system's persisted trust list contains that identity; matching XML
  metadata alone does not. Raw keys and dumps are never displayed.
- If already stored, submit nothing and direct the owner to check access in Denza Apps.
  Otherwise, if `last_key_received` matches this fingerprint, attempt one
  `allowDebugging(true, key)`. **That field is the framework's last received fingerprint, not a
  current pending-queue query.** This attempt does not assert a live prompt or a drained queue.
- If the fingerprint does not match, open one local ADB socket, receive `AUTH TOKEN`, and send
  this public key once as `AUTH RSAPUBLICKEY`. No target private key or signature is needed to
  create the explicit prompt; the AOSP daemon dispatches this packet directly to the framework.
  Hold the socket during the bounded confirmation attempt, and close it on completion/failure.
  Persist a per-fingerprint attempt latch immediately before writing AUTH, so an ambiguous send
  or process restart cannot resubmit the same key on every button press. Connection/challenge
  failure before the latch allows a later attempt. A socket is retried at another own IP only
  if TCP connect failed, before any ADB packet was written.
- Wait at most five seconds (plus bounded shell calls) for the matching framework fingerprint
  or a saved key. A different/unavailable fingerprint prevents target approval. If a prior
  attempt latch exists, only observe/approve; do not submit again. A request behind a stuck
  queue can remain there after socket closure; the latch is intentionally retained.
- Check Binder's reply, then wait at most three seconds (plus bounded shell calls) for the key
  to appear in the system trust list. Report **«ключ сохранён системой»** only from that new
  dump, independently of Binder acceptance. This is not a signature/shell check using the target
  private key. The owner must open Denza Apps and run its access check; only that establishes
  that the app can reconnect with its own identity.

Expected firmware action is the exact corpus `AdbDebuggingManager` case 3: fingerprint equality
permits `OK` and schedules key persistence for `alwaysAllow`; a mismatch returns without either.
Case 5 receives a public key and updates the fingerprint before starting confirmation. Native
`AllowUsbDevice` consumes the currently dispatched prompt or logs an unknown prompt. Thus a
stale matching fingerprint can still allow framework persistence without proving native queue
progress. A Binder success without a newly stored key falsifies recovery, as does a subsequent
Denza Apps connection failure. Preserve all existing keys and the trusted access for this owner
run; clearing app data or the system trust list is not the recovery baseline.

Protocol sources: AOSP [adb.cpp](https://android.googlesource.com/platform/packages/modules/adb/+/refs/heads/android12-gsi/adb.cpp)
(`AUTH RSAPUBLICKEY` dispatch) and the native [adbd_auth.cpp](https://android.googlesource.com/platform/frameworks/native/+/refs/tags/aml_sta_331711010/libs/adbd_auth/adbd_auth.cpp)
linked above. The authority/persistence checks come from this vehicle's decompiled framework,
including the plain `field=value` dump format in `DualDumpOutputStream`.

Local validation for 0.4.0: 69 unit tests pass, debug APK builds, lint has zero errors. Tests cover
public-only binary/XML extraction, encoding against the known Dipilot public identity, saved-key
recognition, stale/different fingerprints, a single socket submission, the persisted request latch,
Binder success without persistence, inaccessible target storage, cancellation and the four-line
target result. Socket fixtures check framing, checksums and absence of a public submission when
adbd does not issue the expected RSA token. These are code/protocol checks, not vehicle acceptance.

**Owner result received 2026-10-10:** the three `photo_2026-10-10 09.51.*.jpeg` photos show
Dipilot shell working before and after recovery, a connected click service, thirty scans, five
windows on the last pass and no ADB windows or clicks. Two SystemUI roots have 63/44 nodes without
recognized ADB text; the known debugging components are absent from the two dump snapshots.
Stage 6 reads the Denza Apps public key and reports one public submission, followed by
«разрешение не подтверждено». The retained native logs only show trusted Dipilot clients and the
queue remains unknown. No target Binder approval or signed target shell is reported. The message
combines a different last fingerprint with an unavailable one, so these photos cannot distinguish
an unidentified earlier key from a dump-parser failure. They also cannot prove an empty or blocked
native queue. The photo timestamps are 2026-10-10; the head unit's log timestamps read 10-09 18:48.

### Autonomous target recovery (0.5.0, 2026-10-10)

The owner cannot perform further diagnostic round trips. One explicit press now runs the recovery
attempt and the acceptance check itself. No target private key is returned to the probe, copied
to a temporary file or exported: a short-lived `app_process` helper loads the probe's installed
APK through `CLASSPATH` **inside `run-as dev.denza.apps`**, reads the existing pair there, signs
there and returns only its fingerprint and result codes. It neither starts Denza Apps nor creates,
migrates or replaces its identity. Canonical storage and its `AtomicFile` `.bak` take precedence;
legacy preferences are read with bounded literal base64 extraction, without XML entity expansion.

The target stage does the following:

1. Read the target public key, then run a passive signature check with its existing private key
   inside that UID. An accepted RSA challenge must lead to an actual shell command returning a
   control string; close that connection and repeat on a fresh TCP connection. An already working
   target returns success without another public submission or approval. Unauthenticated CNXN
   without an RSA challenge does not count as identity verification.
2. Parse both the vehicle corpus's `connected_to_adb=`, `last_key_received=`, `user_keys=` format
   and older `Connected to adbd:`, `Last key received:`, `User keys:` fields. If `dumpsys adb` does
   not contain recognized fields, try `dumpsys usb`. Show thread presence, the last fingerprint and
   saved target-key presence independently. Thread presence is only the framework's object flag;
   the last fingerprint is not a live queue query. Missing/denied/truncated data stays unknown.
3. If needed and the request latch is clear, submit the existing public key once and hold that
   socket. Honor the 0.4.0 persisted latch: the owner's earlier submission is not duplicated by
   an APK update. If the last system fingerprint identifies a preceding key, locate its exact
   public blob in the dumps/logs and approve it only after recomputing the matching fingerprint.
   A matching target fingerprint permits target approval. If the dump fingerprint is unavailable,
   make one exact-target approval attempt; the firmware itself enforces fingerprint equality.
   Never invent a public key from a fingerprint. Stop repeating an answered fingerprint without
   a distinct new request token. Allow at most the remaining portion of the shared five-call
   Binder budget, with a 45-second target loop deadline plus bounded shell/helper calls.
4. Recheck the actual signed target shell after target approval. Saved-key metadata and Binder
   success alone cannot set the result to success. If this path fails, append only the target
   public key to `/data/misc/adb/adb_keys` **only if that file already exists and is readable and
   writable to the trusted shell**. Preserve its existing contents and permissions, skip a
   duplicate, and never create a missing file or change permissions. A failed write is reported
   as unconfirmed. No `su`, trust-list clearing, daemon restart or bypass property is used.
5. Perform the two signed shell connections again. The pinned result is
   **«Denza Apps: shell и повторное подключение: ДА»** only when both succeed with the expected
   fingerprint. Otherwise the run reports the last system/key state and a failed signed check.
   The final passive Dipilot shell check still runs separately. An explicitly disabled global
   ADB switch may be enabled; there is no off/on toggle of the working daemon.

The older textual fields are corroborated by AOSP's
[UsbDebuggingManager](https://android.googlesource.com/platform/frameworks/base/+/eb437d4/services/usb/java/com/android/server/usb/UsbDebuggingManager.java).
This does not claim the owner car uses that format: its raw dump was not present in the photos.
The vehicle corpus's `AdbDebuggingManager` case 3 enforces the exact fingerprint and persists an
always-allowed key; case 10 records a key after real signature authentication, which can adopt a
public key appended to the existing writable list. The native queue may retain a public-only
request after that socket closes. Target access restored therefore remains separate from an
explicit native empty-queue marker. An earlier pending key absent from both dumps and logs cannot
be approved by this allow-only probe; an unwritable trust file supplies no alternative. Such a run
must finish with failure rather than claim universal queue recovery.

Local validation: 84 unit tests pass; debug APK builds; lint has no errors. Tests cover both dump
formats, exact preceding-key matching, no re-submission of a latched target, one target call with
unavailable dump fields, the combined Binder budget, public append preserving existing bytes and
permissions, missing-file preservation, canonical/backup/legacy pair reads and the real ADB
signature/shell protocol. Android emulator validation runs the helper under the Denza Apps UID
against a host fixture with a **synthetic** RSA key; the server validates RSA signatures and shell
commands on four fresh connections across canonical and legacy storage. A fifth connection verifies
the rejected-signature path: it submits no public key, opens no shell and does not pretend a second
check ran. The emulator caught Android's unsupported Xerces configuration
before delivery; the legacy reader was replaced and retested. These checks do not establish
reauthorization on the owner's head unit. Machine-readable local evidence is retained under the
ignored `captures/dipilot-adb-rescue-20261010/` directory, without private keys or public blobs.
The checked debug APK is versionCode 5 / 0.5.0, SHA-256
`9f93b68d0dec8a1c2f451f40777062fc7f4e145035813f25eec228c894badc82`.

## The persistent shell is a terminal (live v31, 2026-08-26)

Feature clients do not run one command per ADB stream. `LocalAdbClient.openPersistentShell()`
opens the legacy `shell:sh` service once and writes command lines into it for the life of the
session, framed by two markers so each answer can be told apart from the next.

On this adbd that service hands back a **PTY**, so `/system/bin/sh` — mksh — starts its line
editor on the stream. Two consequences follow, and both have now cost a release:

- The shell **echoes** what is written to it. The frame reader has tolerated that echo since
  2026-08, which is the standing evidence that a terminal is there.
- The line editor **consumes raw control bytes as key presses**. A frame that carries `0x1E`
  or `0x1F` as literal bytes inside the command line loses them: the marker never comes back,
  `findFramedResult` never matches, and every read waits out `READ_TIMEOUT_MS` and fails with
  `Read timed out`. Live on v31 this took down every ADB-dependent feature at once — split,
  Simulcast, navigation, mirrors, telemetry, the FSE installer — while ADB Rescue still read
  *ADB-доступ подтверждён*, because the one-shot `shell:<command>` path was unaffected.

Markers therefore travel as escape text that the shell itself expands, never as bytes on the
command line.

**A frame is only proven on the channel the product opens.** Neither of the two channels that
are convenient to test on has a line editor: a unit test against `/bin/sh` under a pipe, and
`adb shell <command>` from the host, which is the one-shot service. Both accepted the frame that
the car rejected. Any change to the frame owes a run through an interactive `shell:sh` with a
terminal attached, over the same cases the unit tests cover: quotes, `$`, newlines, unicode,
backslashes, nested quotes, a non-zero status, and an output large enough to span several ADB
messages.
