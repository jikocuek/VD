# CODE2VIDEO STUDIO

**Transform source code into animated visual videos**

A production-ready Android application that converts source code into professional animated presentations — similar to Claude's code rendering experience — with a premium dark interface, real-time preview, and reliable MP4 export.

## Features

### Code Editor
- Multi-language support: JavaScript, TypeScript, HTML, CSS, Python, Java, Kotlin, JSON, XML, C++
- Syntax highlighting, line numbers, multi-file tabs
- Auto-save and project persistence

### Code-to-Video Engine
- **Animated Typing** — typewriter effect with syntax colors
- **Code Presentation** — block-by-block slides with camera effects
- **Code Explanation** — line-by-line with captions
- **Terminal Simulation** — shell-style execution visualization
- Additional modes: HTML/CSS Live, JS Canvas, Tutorial

### Live Preview
- Real-time frame generation
- Play / pause / seek timeline
- Instant feedback without restarting the app

### Video Export
- MP4 via MediaCodec + MediaMuxer
- 720p / 1080p
- 30 / 60 FPS
- Aspect ratios: 16:9, 9:16, 1:1
- Progress reporting and storage export

### Project Management
- Create, save, rename, duplicate, delete
- Auto-save
- Room database persistence

## Tech Stack

- **Kotlin** + **Jetpack Compose** + **Material 3**
- **Room** for projects
- **MediaCodec / MediaMuxer** for video encoding
- **Media3** for playback readiness
- **Coroutines + Flow**
- Min SDK 29 (Android 10), Target SDK 35

## Build

### Requirements
- Android Studio Ladybug or newer
- JDK 17
- Android SDK 35

### Local build
```bash
./gradlew assembleDebug
```
APK output: `app/build/outputs/apk/debug/app-debug.apk`

### GitHub Actions
Push to `main`/`master` triggers automatic debug APK build and artifact upload.

## Project Structure

```
app/src/main/java/com/code2video/studio/
├── MainActivity.kt
├── MainViewModel.kt
├── data/           # Models, Room, Repository
├── engine/         # CodeAnalyzer, AnimationGenerator
├── export/         # VideoRenderer (MediaCodec)
├── ui/
│   ├── theme/
│   ├── components/
│   └── screens/    # Home, Editor, Preview, Projects, Settings
```

## License

MIT License — see [LICENSE](LICENSE)
