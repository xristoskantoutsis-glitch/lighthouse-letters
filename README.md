# LIGHTHOUSE LETTERS — v1.0.0

[![Download Windows x64](https://img.shields.io/badge/DOWNLOAD-WINDOWS%20X64-0078D4?style=for-the-badge&logo=windows&logoColor=white)](https://github.com/xristoskantoutsis-glitch/lighthouse-letters/releases/latest/download/Lighthouse-Letters-Standalone.exe)

## Project Overview

Lighthouse Letters is a nautical word-guessing game developed in Java 21 using Swing.

Guess an English word before the six lighthouse lights go out. Each incorrect letter brings the boat closer to a shipwreck as the weather changes.

## Key Features

- Nautical word-guessing gameplay
- Six chances to discover each word
- Animated storm and shipwreck effects
- 3D perspective rendering and adjustable viewing angle
- On-screen keyboard and physical keyboard support
- Win counter for the current session
- Voice, sound effects and background music
- Mute functionality
- Standalone Windows executable

## Technologies Used

- Java 21
- Java Swing and Java 2D
- Java Sound API
- WAV audio resources
- Java Application Packaging (jpackage)
- C# launcher and .NET Framework

## Running the Application

### Option 1 — Standalone Windows Application

Download and run [Lighthouse-Letters-Standalone.exe](https://github.com/xristoskantoutsis-glitch/lighthouse-letters/releases/latest/download/Lighthouse-Letters-Standalone.exe).

The executable includes the game, audio and Java runtime. Java does not need to be installed separately. It requires a compatible 64-bit Windows system and .NET Framework 4.5 or later.

The game extracts temporary files while running. Windows may display a security warning because the executable is not digitally signed.

### Option 2 — Portable ZIP

Download [Lighthouse-Letters-Portable.zip](https://github.com/xristoskantoutsis-glitch/lighthouse-letters/releases/latest/download/Lighthouse-Letters-Portable.zip), extract the whole folder and run `Lighthouse-Letters.exe` inside it.

### Option 3 — Run with Java

With Java 21 or newer installed, run `Play.bat` on Windows or execute:

```powershell
java -jar Lighthouse.jar
```

## Game Controls

- Mouse click or keyboard letters: Choose a letter.
- Enter or Space: Start a round.
- Left / Right arrows: Change the viewing angle.
- F2: Mute or unmute audio.

## Audio System

Voice narration, sound effects and background music were created with the assistance of [ElevenLabs](https://elevenlabs.io/). The standalone and portable releases include the audio files; no separate audio download is required.

The `audio` folder contains files for the introduction, music, correct and wrong guesses, victory and defeat. WAV files are preferred. If using MP3 files instead, FFmpeg must be available in `PATH`. If an audio file is missing, the game generates a simple fallback tone.

## Build and Test

Requires JDK 21:

```powershell
javac -encoding UTF-8 Lighthouse.java Test.java
java -ea -cp ".;Lighthouse.jar" Lighthouse --test
java -ea -cp ".;Lighthouse.jar" Test
```

The JAR contains the image assets used during development. To update it after changing the source and build a portable Windows application:

```powershell
jar uf Lighthouse.jar Lighthouse.class 'Lighthouse$1.class' 'Lighthouse$2.class' 'Lighthouse$Face.class'
New-Item -ItemType Directory -Force package-input | Out-Null
Copy-Item Lighthouse.jar package-input
Copy-Item audio package-input -Recurse
jpackage --type app-image --input package-input --main-jar Lighthouse.jar --main-class Lighthouse --name Lighthouse-Letters --dest dist
```

To build the single-file launcher from that folder on Windows:

```powershell
Compress-Archive -Path 'dist\Lighthouse-Letters' -DestinationPath game-package.zip
& "$env:WINDIR\Microsoft.NET\Framework64\v4.0.30319\csc.exe" /target:winexe /out:Lighthouse-Letters-Standalone.exe /resource:game-package.zip,game.zip /reference:System.IO.Compression.dll /reference:System.IO.Compression.FileSystem.dll /reference:System.Windows.Forms.dll packaging\Launcher.cs
```

## Project Structure

- `Lighthouse.java` — Game logic, interface and rendering
- `Lighthouse.jar` — Runnable game and image assets
- `audio/` — Voice, music and sound effects
- `packaging/Launcher.cs` — Standalone Windows launcher
- `Test.java` — Game stage tests
- `Play.bat` — Windows launch script
- `docs/gameplay.png` — Introduction screen
- `docs/architecture.svg` — System architecture diagram

## Language

The application interface and documentation are in English.

## Additional Notes

The game can be played offline after downloading. The win counter is maintained during the current application session.

## Version

Lighthouse Letters — Version 1.0.0

## Introduction Screen

![Lighthouse Letters introduction screen](docs/gameplay.png)

## System Architecture

The standalone launcher starts the packaged Java application, which combines
game logic, Swing graphics, user input and audio resources.

![Lighthouse Letters architecture](docs/architecture.svg)
