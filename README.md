# Lighthouse Letters

A 3D lighthouse hangman game built with Java 21 and Swing.

![Java](https://img.shields.io/badge/Java-21-orange)
![Platform](https://img.shields.io/badge/platform-Windows-blue)
![License](https://img.shields.io/badge/license-MIT-green)

## Play

Choose letters before the six lighthouse lights go out. Correct letters reveal the word; incorrect letters advance the storm.

### Windows

Run `Play.bat`, or launch:

```powershell
java -jar Lighthouse.jar
```

### Controls

- Mouse or keyboard letters: choose a letter
- Enter or Space: start a round
- Left/Right arrows: change the viewing angle
- F2: toggle sound

## Build

Requires JDK 21:

```powershell
javac -encoding UTF-8 Lighthouse.java Test.java
java -ea -cp ".;Lighthouse.jar" Lighthouse --test
java -ea -cp ".;Lighthouse.jar" Test
```

The JAR contains the image assets used during development. To update it after
changing the source and create a portable Windows application with `jpackage`:

```powershell
jar uf Lighthouse.jar Lighthouse.class 'Lighthouse$1.class' 'Lighthouse$2.class' 'Lighthouse$Face.class'
New-Item -ItemType Directory -Force package-input | Out-Null
Copy-Item Lighthouse.jar package-input
Copy-Item audio package-input -Recurse
jpackage --type app-image --input package-input --main-jar Lighthouse.jar --main-class Lighthouse --name Lighthouse-Letters --dest dist
```

Distribute the entire `dist\Lighthouse-Letters` folder, not only its executable.
It includes a Java runtime and does not require Java to be installed.

## Audio

Place optional PCM WAV or MP3 files in `audio/` using these names:

| Sound | Purpose |
|---|---|
| `intro` | Game introduction |
| `music` | Background music |
| `good` | Correct letter |
| `bad` | Wrong letter |
| `win` | Word completed |
| `lose` | Ship lost |
| `chime` | Correct-letter effect |
| `miss` | Wrong-letter effect |
| `victory` | Win effect |
| `defeat` | Loss effect |

WAV is recommended. MP3 playback requires FFmpeg in `PATH`.
