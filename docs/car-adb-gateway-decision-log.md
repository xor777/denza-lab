# Car ADB Gateway Decision Log

This is an ADR-lite log of product and architecture decisions. Accepted entries
are never deleted: when direction changes, mark an entry `Superseded` and link
to the replacement. The normative current design lives in
[car-adb-gateway-architecture.md](car-adb-gateway-architecture.md).

<a id="cag-001"></a>
## CAG-001 — Relay Only, No LAN Mode

- **Status / date:** Accepted — 2026-07-18.
- **Context:** The new app is intended for reliable remote diagnostics; the LAN workflow already belongs to Denza Gateway.
- **Decision:** The new APK has no LAN listener, LAN UI, or local connection workflow.
- **Rationale:** A single network path gives the user one mental model and makes recovery and access control testable.
- **Alternatives:** Hybrid LAN/cloud; extend the existing app.
- **Consequences and risks:** Relay availability becomes a product dependency; local emergency access stays outside this APK.
- **Evidence:** `InnerGatewayServer` binds only to `127.0.0.1`; the Wi-Fi permission is absent; the APK builds.
- **Revisit if:** A separately authorized offline workflow can be clearly isolated from the relay path.

<a id="cag-002"></a>
## CAG-002 — Separate Vehicle-Agnostic App

- **Status / date:** Accepted — 2026-07-18.
- **Context:** Denza Gateway is a branded LAN product, while the new mechanism applies to any Android head unit with local ADB.
- **Decision:** Use the `:car-adb-gateway` module and application ID `ru.adbgw.gateway`; the old APK can remain installed alongside it.
- **Rationale:** This avoids a risky migration and keeps Denza-specific legacy code out of the generic product.
- **Alternatives:** Rename or replace `denza-gateway`; add cloud access to it.
- **Consequences and risks:** Two gateway APKs must be distinguished clearly; no compatibility shim connects them.
- **Evidence:** Separate Gradle module, manifest, package, launcher, and `car-adb-gateway.apk`.
- **Revisit if:** The legacy LAN app is formally retired.

<a id="cag-003"></a>
## CAG-003 — Fixed Relay and Pinning

- **Status / date:** Accepted — 2026-07-18.
- **Context:** A configurable or trust-on-first-use relay weakens one-code onboarding for a nontechnical user.
- **Decision:** Use only `adbgw.ru:443` and fingerprint `SHA256:w02E2cvN65HmjeC6h9aLY/6zovde3nvqorQPYtNRp6c` in Android and the CLI.
- **Rationale:** A copied code cannot silently direct the vehicle to an attacker's host.
- **Alternatives:** Self-hosted address in the UI; TOFU; host-certificate CA.
- **Consequences and risks:** Host-key rotation requires a coordinated update. A host migration that preserves the host keys and runtime state needs no client update ([CAG-019](#cag-019)). The configurable self-hosted relay from v2 is superseded.
- **Evidence:** Constants in Android and Go; Ansible verification checks DNS and the fingerprint.
- **Revisit if:** Signed key rotation or a separate enterprise build becomes available.

<a id="cag-004"></a>
## CAG-004 — One Trusted Computer

- **Status / date:** Accepted — 2026-07-18.
- **Context:** A vehicle user does not need a developer-key manager.
- **Decision:** Allow one trusted computer and one active inner SSH session per vehicle.
- **Rationale:** Connect or replace computer is understandable and revokes access unambiguously.
- **Alternatives:** A computer list; several concurrent developers; administrator grants only.
- **Consequences and risks:** Changing developers requires a new code; concurrent work is not supported.
- **Evidence:** One active grant per device; the inner server stores one key and closes old sessions.
- **Revisit if:** A verified need for concurrency outweighs the UX and security cost.

<a id="cag-005"></a>
## CAG-005 — Two-Phase Replacement

- **Status / date:** Accepted — 2026-07-18.
- **Context:** Revoking the old key before verifying the new one can leave the vehicle unreachable.
- **Decision:** Stage the new key as pending; commit only after inner authentication; expiry does not change the active grant.
- **Rationale:** A failed replacement is nondestructive and operations are idempotent.
- **Alternatives:** Revoke then add; keep two keys indefinitely; replace on the relay only.
- **Consequences and risks:** During the short pending window both keys can reach the vehicle port, but only the old key or the correct code passes inner authentication.
- **Evidence:** Relay replacement and expiry unit tests, plus the CLI failed-replacement test.
- **Revisit if:** The pairing protocol changes or state moves to an external transactional system.

<a id="cag-006"></a>
## CAG-006 — One-Code Bootstrap

- **Status / date:** Accepted — 2026-07-18.
- **Context:** Fingerprint comparison or a second secret makes pairing error-prone.
- **Decision:** One code stages the developer key and authorizes it on the vehicle; the fixed relay supplies the first inner host key, which the CLI then pins.
- **Rationale:** The target UX is one `cag pair CODE` command with no SSH knowledge required.
- **Alternatives:** Out-of-band fingerprint; two codes; QR mutual authentication; administrator bundle.
- **Consequences and risks:** A relay compromised during bootstrap can substitute the inner key; later mismatches fail closed.
- **Evidence:** The CLI uses temporary candidate known-hosts and stores the vehicle key only after `pair-complete`.
- **Revisit if:** A QR camera or hardware-backed vehicle identity becomes available.

<a id="cag-007"></a>
## CAG-007 — Standard ADB Authorization

- **Status / date:** Accepted — 2026-07-18. Amended 2026-10-26: the second desktop approval below is gone ([CAG-016](#cag-016)), and the key is offered only on request ([CAG-017](#cag-017)).
- **Context:** An ordinary APK cannot silently authorize its own ADB key.
- **Decision:** An app-private ADB RSA key and the standard Android authorization dialog are mandatory parts of onboarding.
- **Rationale:** This uses the real platform trust boundary without root or a system APK.
- **Alternatives:** Preinstalled keys; system signing; reuse the developer key; smart socket only.
- **Consequences and risks:** A person must be at the head unit once; raw desktop ADB may request a second approval.
- **Evidence:** `AdbProvisioner`, `LocalAdbClient`, and a distinct `AuthorizationRequired` state.
- **Revisit if:** Firmware provides a documented privileged enrollment API.

<a id="cag-008"></a>
## CAG-008 — Activity Without Command Inspection

- **Status / date:** Accepted — 2026-07-18.
- **Context:** Exact shell commands require parsing ADB and create privacy and maintenance risks.
- **Decision:** Observe only SSH session/channel events, duration, an activity pulse, and last-activity time.
- **Rationale:** These signals are reliable and give useful life to the large status display.
- **Alternatives:** Parse ADB shell traffic; keep a raw log; show no activity.
- **Consequences and risks:** The exact command is not visible; active means an ADB channel is open, not that traffic is continuous.
- **Evidence:** Listeners in `InnerGatewayServer`; the main screen's connection chain (`ConnectionChain`) pulses along both links while an ADB channel is open; no payload logger exists.
- **Revisit if:** A privacy-reviewed command-audit requirement appears.

<a id="cag-009"></a>
## CAG-009 — Persistent Manual Disconnect

- **Status / date:** Accepted — 2026-07-18.
- **Context:** The user must be able to stop access without fighting self-healing behavior.
- **Decision:** Close tunnels and sessions, persist the disabled state, and do not reconnect after boot until the user enables access manually.
- **Rationale:** Explicit user intent takes precedence over automatic recovery.
- **Alternatives:** Temporary disconnect; stop only the service; administrator revoke.
- **Consequences and risks:** Enabling requires the relay; a non-forwarding control key remains registered for this action.
- **Evidence:** Reducer test, state store, boot guard, and relay disable test.
- **Revisit if:** Timed or administrator-enforced access windows are required.

<a id="cag-010"></a>
## CAG-010 — Platforms and Distribution

- **Status / date:** Accepted — 2026-07-18.
- **Context:** Some target head units run Android 8, the APK is installed from USB, and developers use different desktop operating systems.
- **Decision:** Use minSdk 26, APK distribution, and one Go CLI for macOS/Linux; Windows is outside the first release.
- **Rationale:** This covers the target head unit without privileged installation, and the CLI does not depend on macOS-only tools.
- **Alternatives:** Play Store; Android 12+; shell script; Windows in the MVP.
- **Consequences and risks:** APK updates are manual; OEM background behavior requires live testing.
- **Evidence:** Gradle assembly, Darwin build, and Linux cross-build.
- **Revisit if:** A managed update channel or Windows demand appears.

<a id="cag-011"></a>
## CAG-011 — `specialUse` Foreground Service

- **Status / date:** Accepted — 2026-07-18.
- **Context:** Android 15 limits duration and boot behavior for `dataSync`; this tunnel is long-lived and user-visible.
- **Decision:** Use `specialUse` with a subtype, `START_STICKY`, boot/package receivers, and no permanent WakeLock.
- **Rationale:** The service type matches the function and avoids abusing a time-limited service category.
- **Alternatives:** `dataSync`; no foreground service; WakeLock; WorkManager polling.
- **Consequences and risks:** OEM software can still restrict the app; store review needs separate verification.
- **Evidence:** Manifest and `GatewayService`; `dataSync` and WakeLock permissions are absent.
- **Revisit if:** Android introduces a dedicated remote-diagnostics type or the APK becomes a privileged daemon.

<a id="cag-012"></a>
## CAG-012 — Self-Healing Boundaries

- **Status / date:** Accepted — 2026-07-18. Amended 2026-10-26: a relay rejection of the vehicle key no longer fails closed at once ([CAG-018](#cag-018)).
- **Context:** Network, relay, sleep, and adbd failures are normal, but identity and key errors must not retry forever.
- **Decision:** Supervise ADB/inner SSH independently from the relay; retry transient failures with bounded jitter; fail closed on mismatch, revocation, or corruption. Force Stop requires manual launch.
- **Rationale:** Healthy components remain available and security failures stay visible.
- **Alternatives:** Restart everything; uniform infinite retry; WakeLock; privileged watchdog.
- **Consequences and risks:** An ordinary APK cannot recover from Force Stop; OEM process killers require evidence.
- **Evidence:** Supervisor and backoff tests, heartbeat, network callback, boot receiver, and support text.
- **Revisit if:** The APK becomes system/privileged or soak testing discovers another failure class.

<a id="cag-013"></a>
## CAG-013 — Two Full-Access Warnings

- **Status / date:** Accepted — 2026-07-18.
- **Context:** Enrollment creates a remote capability, while a pairing code delegates that capability to a computer.
- **Decision:** Warn before enrollment and separately before every pairing code; identify the trusted source or person.
- **Rationale:** These are different high-impact actions involving different participants.
- **Alternatives:** One onboarding disclaimer; a footnote; no repeated warning.
- **Consequences and risks:** One additional tap in an infrequent, high-impact workflow.
- **Evidence:** Two independent warning dialogs in `GatewayScreens` (`GatewayOverlay.EnrollWarning`, `GatewayOverlay.PairWarning`), each confirmed before its action.
- **Revisit if:** Managed policy provides equivalent informed consent outside the APK.

<a id="cag-014"></a>
## CAG-014 — Download Page Shares Port 443 Through sslh

- **Status / date:** Superseded by [CAG-015](#cag-015) — 2026-10-20 (accepted 2026-10-18).
- **Context:** The owner wants `https://adbgw.ru` to serve a static page with the latest Denza Apps, Yandex HUD and HUD Speed APKs. Port 443 is the pinned relay SSH endpoint (CAG-003), so a web server cannot simply take it.
- **Decision:** `sslh-select` owns the public `0.0.0.0:443` and routes by the first bytes: SSH to the relay sshd on `127.0.0.1:922`, TLS to Caddy on `127.0.0.1:943`; plain SSH is also the on-timeout choice. sslh runs in transparent mode: an nft table (`ip cag_sslh`) marks sslh's backend connections and policy routing (fwmark 1 → table 100) returns the replies, so sshd and Caddy see the real client address. Caddy serves the page, terminates TLS with an ACME certificate and answers `:80` only for ACME and the redirect. APKs and `releases.json` are runtime content published by `platform/downloads/publish.py`, not Ansible variables.
- **Rationale:** No client, pin or port changes. Real source addresses keep `PerSourcePenalties`, `PerSourceMaxStartups` and fail2ban per attacker; a non-transparent multiplexer would show every car as `127.0.0.1`, so one failing source would penalise all of them. Backend ports are loopback-only and privileged, and every relay key already carries its own `permitlisten`/`permitopen`, so no relay account can take a backend over.
- **Alternatives:** Plain HTTP on 80 (browsers warn, APK downloads flagged); HTTPS on another port (awkward address); a non-transparent multiplexer (shared penalties, fail2ban blind); nginx `stream` with `ssl_preread` (same routing work, more configuration); a separate host or IP for the page.
- **Consequences and risks:** sslh is now on the relay's entry path: if it stops, cars cannot connect while admin port 22 keeps working. `route_localnet=1` is set only together with the nft drops for `127.0.0.0/8` on non-loopback interfaces. A static-file web server joins the public surface. A client that waits for the server banner (ssh-keyscan; the app and CLI speak first) connects after the probe timeout, about 4 s with `sslh-select`; `sslh-ev` 2.1.4 never fires that timeout, which the verify playbook's keyscan caught. `select()` caps sslh at about 500 concurrent connections. IPv4 only; the host has no global IPv6 and no AAAA record.
- **Evidence:** `ops/ansible/roles/relay_host` (sslh, tproxy, sshd backend) and `roles/downloads` (Caddy, page); `verify-relay-host.yml` checks the pinned fingerprint through public 443, the real client address on the sshd backend, HTTPS and the redirect; `platform/downloads/tests`.
- **Revisit if:** The relay moves to its own host or address, IPv6 is enabled, or the page needs anything beyond static files.

<a id="cag-015"></a>
## CAG-015 — The Download Page Leaves the Relay for GitHub

- **Status / date:** Accepted — 2026-10-20. Supersedes [CAG-014](#cag-014).
- **Context:** The owner chose GitHub for the download page and the APKs. GitHub releases hold files up to 2 GiB and cost nothing to serve. Pages hosts a static page. Neither needs the relay, which CAG-014 had given a second public service and a multiplexer on the cars' entry path.
- **Decision:** All three apps are GitHub releases of `xor777/denza-lab`: Denza Apps as `denza-apps-vX.Y.Z` (Latest), the adapted Navigator as `yandex-hud-<version>` and the adapted HUD Speed as `hud-speed-<version>`, each with its APK. The page `platform/downloads/www` is served by GitHub Pages from the `gh-pages` branch, published with `platform/downloads/deploy_pages.sh`. It reads the newest release per tag prefix through the GitHub API. The relay drops sslh, its return path, Caddy and port 80, and sshd takes public port 443 back.
- **Rationale:** The relay is back to one daemon on 443, with no web surface. Publishing a version is `gh release create`, with no server-side code. The download link and the hash come from GitHub itself.
- **Alternatives:** Keep CAG-014 and serve only a redirect from adbgw.ru (keeps sslh in the cars' path); a separate repository for the adapted apps (the owner judged them unproblematic); a GitHub Actions deploy of Pages (would need main pushed for every page change).
- **Consequences and risks:** `https://adbgw.ru` no longer answers in a browser; the page lives at `https://xor777.github.io/denza-lab/` until a custom domain's CNAME is added. GitHub handles complaints under its own DMCA process. The unauthenticated API allows 60 requests per hour per address; past that, the page links to the releases list. Downloads depend on GitHub reachability from the reader's network.
- **Evidence:** Releases `denza-apps-v0.7.1`, `yandex-hud-29.8.1-YandexHUD.2` and `hud-speed-79.0-mod.1`; Pages built from `gh-pages`. The `relay_host` role removes the CAG-014 pieces. `verify-relay-host.yml` (59 checks, 2026-10-20) requires sshd alone on 443 and port 80 closed, checks that no unit, nft table or fwmark rule of sslh remains, and checks the pinned key through public 443.
- **Revisit if:** GitHub becomes unreachable for the readers, or the page needs anything a static page cannot do.
- **Update 2026-12-23:** The project is discontinued. The page and the releases stay as they are; the page now opens with an end-of-support notice, and the donation block is removed from it and from the repository README.

<a id="cag-016"></a>
## CAG-016 — The Computer's ADB Goes Through the App's Key

- **Status / date:** Accepted — 2026-10-26. Replaces the raw-adbd consequence of [CAG-007](#cag-007) ("raw desktop ADB may request a second approval"); the app's own key and its one prompt stay.
- **Context:** In raw mode the computer's adb key reached adbd through the tunnel, so the car asked for that key on first use and again whenever it had not connected for `adb_allowed_connection_time` (a week by default). Nobody is at a remote car to tap Allow, so remote access depended on a key that silently expires.
- **Decision:** For a `direct-tcpip` channel to port 5555 the inner gateway ends the ADB handshake itself: it passes the computer's CNXN to adbd unchanged, answers adbd's AUTH by signing with the app's already approved key, passes adbd's CNXN back and then pipes bytes. It never offers a public key on this path. The proxy runs inside the SSH channel; no listener is added, because any app on the head unit could reach a loopback port. The requested host is ignored and the car connects to the endpoint it holds now; port 5037 stays a plain pass-through and any other port is refused.
- **Rationale:** One approval at onboarding by a person at the car. The app's key stays fresh because the supervisor uses it every 30 seconds.
- **Alternatives:** Keep the second prompt; a loopback ADB proxy port (gives every local app the app's trust); writing the desktop key into `adb_keys` (needs a privileged write).
- **Consequences and risks:** adbd sees every remote session as the app's key, so the computer's key is never presented to the car. The computer gets the authority the app already has; inner SSH authentication stays the gate. If the app's key is revoked, remote ADB stops until someone at the car approves it again, and the car's screen says so.
- **Evidence:** `AdbProxyChannel`, `LocalAdbClient.proxyAdbConnect`; `GatewayChainIntegrationTest` (a fake adbd verifies the app key's signature and never receives a public key) and `AdbProxyConnectTest`; live `adb shell` through `adbgw.ru` on an emulator and on the owner's DiLink 5.1 on 2026-10-26, where the computer's session was authorized with no dialog ([architecture, verification](car-adb-gateway-architecture.md#8-verification-status)).
- **Revisit if:** adbd requires TLS on the classic port, or an audit needs each computer's own key at adbd.

<a id="cag-017"></a>
## CAG-017 — The ADB Key Is Offered Only When the Person Asks

- **Status / date:** Accepted — 2026-10-26. Refines [CAG-007](#cag-007) and [CAG-012](#cag-012).
- **Context:** The supervisor retried a refused key every 10 seconds with the automatic policy, so the public key went out about every 20 seconds. Each offer takes a slot in the head unit's prompt queue, and a stuck queue is a known failure on DiLink ([ADB authorization recovery](adb-authorization-recovery.md)).
- **Decision:** Background checks are passive and never send the key. The key is offered once per explicit request: when the app opens without access, and when the person taps the retry button. After an offer the app checks passively every few seconds and moves on by itself once Allow is tapped.
- **Rationale:** One prompt per intention; the queue never fills behind the person's back.
- **Alternatives:** Timed automatic re-offers; no re-offer at all.
- **Consequences and risks:** A prompt that never appears, or was dismissed, needs the person to tap the retry button.
- **Evidence:** `AdbProvisioner` (passive by default, `requestAuthorization()` the one offer) and `GatewayRepository.prepareAdb()`; the supervisor builds only the passive client. On the owner's DiLink 5.1 on 2026-10-26 the first launch offered the key once, the dialog showed the app's own fingerprint, and the app went on by itself after Allow ([architecture, verification](car-adb-gateway-architecture.md#8-verification-status)).
- **Revisit if:** Firmware offers a documented way to read the prompt queue.

<a id="cag-018"></a>
## CAG-018 — A Relay Rejection Is Confirmed Before the Car Forgets Itself

- **Status / date:** Accepted — 2026-10-26. Amends [CAG-012](#cag-012).
- **Context:** On 2026-10-26 the owner's car wiped its registration and rotated its keys although the relay had rejected nothing. While the car changed networks, a reconnect reached the relay but did not finish key exchange within 12 seconds; the relay logged `Timeout before authentication`, and the app took any authentication failure for a rejected key. Recovery needed a new invite, a new pairing code and a trip to the car.
- **Decision:** Only MINA's definitive refusal - no authentication methods left (`SSH2_DISCONNECT_NO_MORE_AUTH_METHODS_AVAILABLE`) - counts as a rejection; timeouts, resets and sessions closed during authentication are transient and retried. Even a rejection is acted on only when confirmed: at least three, the first at least 15 minutes old, with no successful authentication in between. Until then the app keeps its registration and retries. Host-key mismatch and corrupt keys still fail closed at once.
- **Rationale:** A false wipe costs a person at the car; waiting a quarter of an hour on a genuinely removed registration costs nothing.
- **Alternatives:** Keep failing closed on the first failure; never wipe and leave removal to a person.
- **Consequences and risks:** A removed or expired car keeps trying for about 15 minutes before it shows the code screen.
- **Evidence:** `RelayAuthClassificationTest` (rejected key, stalled authentication, dropped connection, session closed during authentication) and `RegistrationRejectionGateTest`. Live: the fix was installed remotely on the owner's car, its Wi-Fi was switched off for two minutes and back on, and the car came back with the same keys, registration and trusted computer.
- **Revisit if:** The relay gains an explicit "unknown device" answer the app can read before authentication fails.

<a id="cag-019"></a>
## CAG-019 — Moscow Relay With the Existing Identity

- **Status / date:** Accepted — 2026-10-29. Clarifies the migration consequence of [CAG-003](#cag-003).
- **Context:** The owner requested moving adbgw from Vultr Amsterdam to VDSina Russia after the mobile-network failures recorded in the architecture's verification section. The cause of those failures remains unconfirmed.
- **Decision:** Run the relay on VDSina Moscow, `212.193.11.249`, with the original SSH host keys and schema-v3 registrations and grants. Keep `adbgw.ru:443` and the application pin unchanged. Configure the host only through Ansible, with key-only `dmitry` administration, passwordless sudo, no remote root, UFW and fail2ban. Freeze all state writers on the old Vultr host, `95.179.132.238`; during the old A record's 24-hour cache lifetime, let its port 443 forward TCP to the new relay. Only the replacement owns mutable runtime state.
- **Rationale:** Existing apps and computers keep their identity and pairing, and clients with cached DNS still reach the same authoritative relay.
- **Alternatives:** Change the pin and update every client; leave two independently writable relays during DNS convergence; drop clients with cached DNS.
- **Consequences and risks:** The temporary proxy hides original source addresses. Only the old host's IP is exempted from source penalties and fail2ban on the replacement; authentication and global connection limits remain. Remove those exceptions when the bridge is retired, after at least 24 hours of authoritative DNS convergence. During overlap administer the replacement by IP because source port 22 stays on the source. The owner's 20 RUB/day order excludes paid automatic backups; the private migration snapshot is manual. Moving the host does not establish mobile-network or live-car acceptance.
- **Evidence:** `ops/ansible/playbooks/relay-migration-{identity,source,proxy}.yml`, the updated inventory, and the private deployment logs in `captures/cag-migration-2026-10-29/`. Baseline 14 OK, relay 64 OK, final rollout 59 OK / 0 changed, full production-profile lint passed. The replacement accepts the original pinned host identity and reports one device, one client and one grant; its state hash matches the frozen source snapshot. Fresh SSH connections confirmed `dmitry` and passwordless sudo, with root and password-only authentication rejected.
- **Revisit if:** The DNS cache window is over, the source bridge is no longer needed, or the same mobile path still cannot connect to Moscow.

<a id="cag-020"></a>
## CAG-020 — Several Vehicles on One Computer

- **Status / date:** Accepted — 2026-11-19. Extends the desktop CLI under [CAG-004](#cag-004) and [CAG-006](#cag-006).
- **Context:** The owner needs two vehicles connected simultaneously, each on a stable ADB port. The existing relay grants one computer key access to one vehicle.
- **Decision:** Pair each vehicle through its existing on-screen code and create a separate desktop key for it. The CLI selects by local name or stable device ID. Names default to the vehicle label, support spaces and Unicode, and are unique on this computer. Keep the original pairing and socket in place. Reserve a separate local port per additional car and supervise enabled cars independently in one desktop service.
- **Rationale:** Names make the CLI usable by hand. The device ID stays available to scripts. Independent keys preserve the scope of each relay grant.
- **Consequences:** A desktop disconnect pauses only the selected vehicle until a new connect. Unpairing deletes its local key and requires a fresh vehicle code to pair again. Revocation at the vehicle or relay retains its existing authority and workflow.
- **Evidence:** The CLI tests cover independent keys and ports, local unpair and the original single-car layout. Two loopback fixtures passed simultaneous OpenSSH forwarding and supervisor recovery. The installed CLI reached the owner's Z9GT through its existing ADB transport. See [Developer CLI](car-adb-gateway-architecture.md#6-developer-cli).
