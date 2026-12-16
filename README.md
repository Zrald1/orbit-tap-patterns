# Orbit Tap Patterns

Orbit Tap Patterns is a spatial memory game built in Kotlin for PICO OS, with a native Android companion flavor and a secure realtime multiplayer backend.

Players watch glowing color patterns, repeat them from memory under a visible countdown clock, use a one-time Focus Shield, and compete in simultaneous score-pressure duels.

## Project status

| Component | Status |
|---|---|
| PICO spatial memory game | Implemented |
| PICO solo progression and local/simulated duel | Implemented |
| Android realtime multiplayer client | Implemented |
| Python realtime multiplayer backend | Implemented and scale-tested |
| Shared realtime client library | Implemented |
| PICO realtime integration | In active integration |
| Release automation | Implemented through GitHub Actions |

This repository is intentionally transparent about current implementation state. The Android flavor and backend already support realtime matchmaking and live opponent progress; the PICO spatial flavor currently contains the complete VR memory game and simultaneous duel interface while realtime integration is being completed.

## Screenshots

### PICO simultaneous duel

![PICO simultaneous duel](docs/images/pico-simultaneous-duel.png)

### Android responsive duel

![Android responsive duel](docs/images/android-responsive-duel.png)

### Android matchmaking

![Android matchmaking](docs/images/android-matchmaking.png)

## Gameplay features

- randomized spatial color-pattern playback;
- memory input sequence with immediate visual and audio feedback;
- circular countdown clock at the top of gameplay;
- one-time Focus Shield recovery mechanic;
- solo orbital tile expansion through level 30;
- infinite pattern-length growth after the final tile layout is reached;
- fixed nine-tile duel boards for readable competitive play;
- simultaneous duel layout with opponent and player boards visible side by side;
- active-player highlighting to reduce accidental input on the wrong board;
- local practice opponent when no live opponent is available;
- friend/player-directory interface with username and country support;
- match result, rematch, new-match, and home-navigation flows.

## Realtime multiplayer features

The realtime system includes:

- secure WebSocket connectivity;
- player registration with username and country;
- roster and friend synchronization;
- quick matchmaking;
- friend challenge signaling;
- synchronized match-start timestamps;
- live opponent progress relay;
- elimination and winner propagation;
- 60-second reconnect grace period;
- match state restoration after reconnect;
- automatic client reconnection with queued outbound messages;
- persistent player best-score and best-level state.

The production client endpoint currently used by the application is:

```text
wss://phil.reviewerforyou.online/orbit-ws
```

## Architecture

```text
┌─────────────────────┐          secure websocket           ┌─────────────────────┐
│ PICO spatial client │ ◄──────────────────────────────────► │                     │
└─────────────────────┘                                      │ Python asyncio      │
                                                             │ websocket service   │
┌─────────────────────┐          secure websocket           │                     │
│ Android companion   │ ◄──────────────────────────────────► │ presence/friends/   │
└─────────────────────┘                                      │ matchmaking/results │
                                                             └─────────────────────┘
```

### Client

- Kotlin;
- Android Gradle product flavors:
  - `pico` for PICO OS spatial VR;
  - `android` for standard Android devices;
- PICO Spatial UI for VR;
- native Android Compose for phones;
- OkHttp WebSockets for realtime communication.

### Backend

- Python;
- asyncio;
- websockets;
- JSON websocket protocol;
- systemd service deployment;
- Nginx reverse proxy;
- Cloudflare HTTPS/WSS edge termination.

## Repository structure

```text
app/
  src/
    main/       shared resources, PICO spatial game UI, realtime client
    pico/       PICO launcher/application entry points
    android/    native Android launcher, Compose UI, compatibility shims
docs/
  images/     README screenshots
orbit_tap_server.py
test_orbit_scale.py
test_orbit_reconnect.py
test_orbit_wss_live.py
test_new_account_friends.py
simulate_orbit_progression.py
simulate_android_live_match.py
verify_android_responsive.py
.github/workflows/release.yml
```

## Build requirements

- JDK 17 or Android Studio's bundled JDK;
- Android SDK with API 35;
- PICO SDK dependencies are resolved through the configured Maven repositories;
- for local Windows builds, Android Studio's bundled JDK is recommended:

```powershell
$env:JAVA_HOME='C:\Program Files\Android\Android Studio\jbr'
```

## Build commands

### PICO debug

```powershell
.\gradlew.bat assemblePicoDebug
```

Output:

```text
app/build/outputs/apk/pico/debug/app-pico-debug.apk
```

### Android debug

```powershell
.\gradlew.bat assembleAndroidDebug
```

Output:

```text
app/build/outputs/apk/android/debug/app-android-debug.apk
```

### Signed release builds

```powershell
.\gradlew.bat assembleAndroidRelease assemblePicoRelease
```

Outputs:

```text
app/build/outputs/apk/android/release/app-android-release.apk
app/build/outputs/apk/pico/release/app-pico-release.apk
```

Release signing is configured through environment variables:

```text
RELEASE_KEYSTORE_FILE
RELEASE_KEYSTORE_PASSWORD
RELEASE_KEY_ALIAS
RELEASE_KEY_PASSWORD
```

If those variables are absent, local release builds fall back to the Android debug signing config for development convenience. Proper release builds should always use the release signing environment.

## GitHub Actions release automation

The repository includes `.github/workflows/release.yml`.

The workflow:

1. checks out the project;
2. installs Java and the Android SDK;
3. decodes the release keystore from GitHub secrets;
4. builds signed Android and PICO release APKs;
5. uploads both APKs as workflow artifacts;
6. attaches both APKs to a GitHub Release when the workflow is triggered by a `v*` tag.

Required repository secrets:

```text
RELEASE_KEYSTORE_BASE64
RELEASE_KEYSTORE_PASSWORD
RELEASE_KEY_ALIAS
RELEASE_KEY_PASSWORD
```

To produce a tagged release:

```powershell
git tag v0.1.0
git push origin v0.1.0
```

Then open:

```text
https://github.com/Zrald1/orbit-tap-patterns/actions
```

The generated release will appear under:

```text
https://github.com/Zrald1/orbit-tap-patterns/releases
```

## Verification and simulation scripts

### Secure websocket smoke test

```powershell
python test_orbit_wss.py
```

### Live two-client websocket test

```powershell
python test_orbit_wss_live.py
```

### Reconnect/resume verification

```powershell
python test_orbit_reconnect.py
```

### New-account empty-friends verification

```powershell
python test_new_account_friends.py
```

### Multi-user scale test

```powershell
python test_orbit_scale.py
```

The scale test covers concurrent users, simultaneous matches, opponent progress isolation, latency, friend adding, friend challenge acceptance, reconnection, match results, and cleanup.

### Progression simulation

```powershell
python simulate_orbit_progression.py --levels 100 --print-rows 100
```

This verifies that tile expansion stops at the intended final tile layout while pattern lengths continue growing indefinitely.

## Security notes

- No keystore, signing password, VPS password, or API token is committed to this repository.
- Infrastructure-operation scripts that expose private deployment details are intentionally excluded.
- Release signing secrets are stored in GitHub Actions secrets.
- The realtime endpoint uses secure `wss://` transport.

## Roadmap

- complete realtime matchmaking/progress integration in the PICO spatial flavor;
- capture final PICO gameplay demo video;
- publish final tagged release APKs;
- add richer account identity/authentication hardening before broad public deployment;
- remove test-player artifacts from the production backend store before public launch;
- evaluate a native Meta/OpenXR version separately if Meta Quest support is desired.

## License

This project is licensed under the [MIT License](LICENSE).
