# Orbit Tap Patterns agent notes

- Builds require `JAVA_HOME=C:\Program Files\Android\Android Studio\jbr`; the system Java 25 installation breaks Gradle builds.
- PICO emulator serial is normally `emulator-5554`; Android emulator serial is normally `emulator-5556`.
- The production realtime endpoint is `wss://phil.reviewerforyou.online/orbit-ws`; deployment secrets must remain in environment variables and never be committed.
- PICO Spatial SDK can load `.glb`/glTF models and prefers USD/USDZ for controlled asset pipelines. AI-generated GLB/USDZ assets from tools such as Tripo can therefore be integrated into the PICO flavor, while photo editors such as VSCO do not produce usable 3D game assets.
- PowerShell in this environment does not handle Bash-style heredocs; write Python patch/test scripts to files instead of using `python - <<'PY'` or Git heredoc commit syntax.
