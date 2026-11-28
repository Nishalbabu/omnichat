# Known Issues

Track active environment issues, hardware/emulator limitations, and bugs discovered during development.

## Environment Issues
1. **Emulator Blocked: BIOS Virtualization Disabled + AEHD Not Installed (Resolved via Physical Phone)**
   - *Observed:*
     - `Win32_Processor` reports `Intel(R) Core(TM) i7-6560U CPU @ 2.20GHz` with `VirtualizationFirmwareEnabled: False`.
     - Running `emulator.exe -avd Medium_Phone_API_37.0` failed with missing AEHD.
   - *Status:* Physical device testing is now working via USB debugging on **CPH2341 (Android 13 / SDK 33)**. Emulator still requires enabling VT-x in BIOS + installing AEHD if PC-only emulation is needed later.

2. **Legacy Oracle Java 8 JRE in Machine `PATH`**
   - *Observed:* `C:\ProgramData\Oracle\Java\javapath\java.exe` (`1.8.0_51`) is in Machine `PATH`.
   - *Mitigation:* Eclipse Temurin JDK 21 LTS (`21.0.13.1`) is installed and `JAVA_HOME` (User) points to it, so Gradle builds cleanly with JDK 21.
