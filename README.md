# MUZO

Native Android music-player starter built from scratch with Kotlin, Jetpack Compose and Media3.

## Current foundation
- Original MUZO Android project structure.
- Dark Compose UI and language preference selection UI.
- Local device audio discovery through MediaStore.
- Internal local playback through Media3 ExoPlayer + MediaSessionService.
- GitHub Actions workflow to build a debug APK.

## Important current limitations
This is the first buildable foundation, not the complete promised product yet.
- Online provider discovery is not integrated yet.
- Language preferences are currently held in UI state and need persistent storage plus real track-language metadata/classification.
- Download manager, equalizer/DSP controls, lyrics, playlists, and advanced recommendation ranking remain to be implemented.
- No provider restrictions are bypassed. Downloads and streaming must follow each provider's rules.

## Build
Open in Android Studio or push to GitHub and run Actions → Build MUZO APK.
Requires JDK 17 and Android SDK.
