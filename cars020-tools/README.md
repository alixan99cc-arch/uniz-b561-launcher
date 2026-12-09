# CARS020 UNI-Z Tools

Development status: specification only; no compiled APK.

Target: Android phone, UNI-Z B561 multimedia, USB ADB and Fastboot subject to hardware compatibility.

UI order: VIN Generator (empty on launch, no clipboard), USB connection, folder selection, ROOT, automatic system installation, MASTER, Face Assistant.

Folder sources: external general folder, EVS, TTS, SOFT; optional embedded assets for Full build. Lite build uses external folders. Verify all required files before writes. Explicit confirmation before destructive operations. Stop on errors, log results and verify device identity. System package interval 15 seconds; MASTER interval 20 seconds.

Original BAT files must be reviewed before implementing command execution. Vehicle testing required while parked. No firmware payloads or personal VIN included.
