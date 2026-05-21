# Screenshots

Drop the screenshot images here. The top-level [`README.md`](../../README.md) references the following filenames:

| File | What to capture |
|---|---|
| `detail.png` | Movie detail screen (portrait) — Play / Download buttons + cast row |
| `player_landscape.png` | Full-screen player (landscape) with controls visible |
| `track_sheet.png` | Audio / Subtitles / Quality bottom sheet open over the player |
| `gestures.png` | Player showing the brightness or volume swipe indicator pill |
| `pip.png` | App in Picture-in-Picture mode |
| `ad_cues.png` | Seekbar with yellow ad cue dots visible |

## How to capture

```bash
# Connect device via ADB, then:
adb shell screencap -p /sdcard/shot.png
adb pull /sdcard/shot.png docs/screenshots/detail.png
adb shell rm /sdcard/shot.png
```

Recommended resolution: device-native (e.g. 1080 × 2400 portrait, 2400 × 1080 landscape). The README renders them at full markdown width, so don't crop too aggressively.
