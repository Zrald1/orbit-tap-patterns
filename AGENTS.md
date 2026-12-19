# Orbit Tap Patterns agent notes

- Builds require `JAVA_HOME=C:\Program Files\Android\Android Studio\jbr`; the system Java 25 installation breaks Gradle builds.
- PICO emulator serial is normally `emulator-5554`; Android emulator serial is normally `emulator-5556`.
- The production realtime endpoint is `wss://phil.reviewerforyou.online/orbit-ws`; deployment secrets must remain in environment variables and never be committed.
- PICO Spatial SDK can load `.glb`/glTF models and prefers USD/USDZ for controlled asset pipelines. AI-generated GLB/USDZ assets from tools such as Tripo can therefore be integrated into the PICO flavor, while photo editors such as VSCO do not produce usable 3D game assets.
- PowerShell in this environment does not handle Bash-style heredocs; write Python patch/test scripts to files instead of using `python - <<'PY'` or Git heredoc commit syntax.

## PICO Space Program hackathon constraints

- The valid track is Best Android Track Submission because the project uses the PICO Spatial SDK with Kotlin/Android Studio.
- Best Use of Agentic Workflow is plausible because Devin is being used as the coding agent, but the final Devpost text and demo video must explicitly explain the AI tools/models/workflow; prompt/chat logs may be requested.
- Best Use of Frontier Models is not currently plausible: that category requires frontier AI models integrated into the spatial experience itself, not merely used as coding assistance.
- The submission APK and repository must remain available and unchanged after submission until winners are announced, so do not final-submit until the final release artifact and repository state are frozen.
- Hackathon APK submission is separate from Google Play distribution: the hackathon requires an installable PICO APK release, while Google Play requires an Android AAB and current target API compliance.
## Emulator verification workflow

- PICO visual verification can be automated with pico-cli emulator input tap; a controller tap followed by an eye-hand tap has successfully entered gameplay when a single tap only hovered.
- Debug-theme state can be seeded on emulator-5554 with 
un-as com.orbittap.pattern writes to /data/data/com.orbittap.pattern/shared_prefs/orbittap_scores.xml; force-stop and relaunch afterward.
- The standard Android emulator may fail to boot when the host disk is low; check the emulator process output for hasSufficientDiskSpace before treating the app as broken.
