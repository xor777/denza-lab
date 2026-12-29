"""YandexHUD identity. Increment BUILD_NUMBER for each new distributed build.

Rebuilding the same revision keeps its number; this is not a local build counter.
The base version belongs to the SHA-pinned upstream APK.
Builds 5 to 29 were the ADAS bridge's, distributed from the branch stock-sender-parity;
build 30 was the first 31.1.4 rebase. Build 31 replaces its defective split merge,
which omitted every resource value supplied by config.xxhdpi.
Build 31 was built with the `current` renderer profile and never distributed; build 32
carries the car's profile, RENDERER_PROFILE below. Build 33 carries the fixes of the
2026-11-19 pre-release review (docs/hud-output-architecture.md, section 14); build 34 those
of its second round (section 14.2). Build 35 uses 31.7.1 with the flat map’s forward reach.
"""

# Reviewed upstream APK. Recheck the factory wrapper when rebasing (see the module README,
# "New upstream version"). build.py checks this block against the APK's own manifest.
APK = 'captures/yandex-hud-36-20261229/navigator-32.1.3-arm64-merged.apk'
PIN = '0689fd1fc29b28dee416d3c5cc1f3d502355ef62009d82464339b1ad7d0f2a1b'
BASE_VERSION_NAME = '32.1.3'
BASE_VERSION_CODE = 739757570

# The release signer: every YandexHUD since the first was signed with this certificate, so an
# install over an earlier build needs it, and Denza Apps hosts only it (HudHostGate). The key lives
# in the main checkout's captures/yandex-hud-signing/experiment.p12, never in git; build.py refuses
# a release signed by anything else (review 2026-11-19, round 2, finding 10).
SIGNER_SHA256 = 'df4100bda2c4f581c6bb5251746f1b2bdee2f7662ead31a46ef01ae25f9d39c6'

LABEL = 'YandexHUD'
BUILD_NUMBER = 36
# The map the car drives with since 29.8.1-YandexHUD.4: the stock HUD camera, the old map
# framing from build 35, our colours. build.py's default, so a release cannot fall back to `current`.
RENDERER_PROFILE = 'stock-prototype'
VERSION_NAME = f'{BASE_VERSION_NAME}-{LABEL}.{BUILD_NUMBER}'
VERSION_CODE = BASE_VERSION_CODE + BUILD_NUMBER
