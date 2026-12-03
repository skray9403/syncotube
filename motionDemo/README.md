# Pear Motion Demo

Standalone Android Compose demo module added to `skray9403/syncotube` on branch `demo/pear-material-motion`.

It combines:

- The Syncotube Home / Library morphing dock: responsive 180–280dp capsule, 60dp height, separate 60dp Search FAB, outer bounce spring (0.55 / 520), gliding indicator spring (0.78 / 460), and selected tint spring (0.85 / 700).
- Pear Music player motion: shared album-art bounds morph (0.86 / 360), artwork and panel transitions, active lyric opacity (350ms), inactive line scale spring, estimated karaoke fill, 3-second auto-follow pause after manual scroll, and swipe-down dismissal threshold (150dp / 1800px/s).
- Native Material 3 controls: tonal icon buttons, filled play/pause button, Material sliders, segmented player-mode controls, Material cards and a Material FAB.
- Dummy track, queue, lyrics, translations and procedural sunset album artwork. No network or media backend is used.

## Build

```bash
./gradlew :motionDemo:assembleDebug
```

APK: `motionDemo/build/outputs/apk/debug/motionDemo-debug.apk`
