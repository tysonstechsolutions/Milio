# Milio

AI-powered Android voice assistant built with Claude API. Features wake word detection, hands-free device control, and personalized life management.

## Features

- Wake word activation ("Hey Milio")
- Claude AI integration for natural conversation
- ElevenLabs text-to-speech
- 50+ local voice commands (no network latency)
- Accessibility service for device automation
- ADHD-focused task management
- Spark delivery offer analysis
- Receipt scanning with AI

## Tech Stack

- **Language**: Kotlin
- **UI**: Jetpack Compose, Material Design 3
- **Database**: Room (SQLite)
- **DI**: Hilt
- **AI**: Claude API (Anthropic)
- **TTS**: ElevenLabs
- **Architecture**: MVVM + Repository pattern

## Prerequisites

- Android Studio Hedgehog or later
- Android SDK 34
- Anthropic API Key

## Setup

1. Clone the repo
2. Open in Android Studio
3. Add your Claude API key in Settings after first launch
4. Build and run on device/emulator

## Permissions

- Accessibility Service (device automation)
- Microphone (voice commands)
- Overlay (floating assistant)
- Internet (AI queries)

## Architecture

```
app/
  src/main/java/com/tyson/milio/
    ai/           # Claude client, prompts
    data/         # Room database, DAOs, entities
    di/           # Hilt modules
    features/     # UI screens (chat, schedule, etc.)
    overlay/      # Floating overlay service
    services/     # Background services
```

## License

MIT
