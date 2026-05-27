# Screenshots

Drop the screenshot images here. The top-level [`README.md`](../../README.md) references the following filenames:

## Player walkthrough
| File | What to capture |
|---|---|
| `detail.jpg` | Movie detail screen (portrait) — Cast row + Audio/Subtitles + More Like This |
| `player_landscape.png` | Full-screen player (landscape) with controls visible |
| `track_sheet.png` | Audio / Subtitles / Quality bottom sheet open over the player |
| `gestures.png` | Player showing the brightness or volume swipe indicator pill |
| `pip.png` | App in Picture-in-Picture mode |
| `ad_cues.png` | Seekbar with yellow ad cue dots visible |

## Authentication
| File | What to capture |
|---|---|
| `login.png` | Login screen with email/password fields and the red Sign In button |
| `signup.png` | Sign-up screen |

## Profile
| File | What to capture |
|---|---|
| `profile.jpg` | "Who's watching?" avatar picker with the cycling movie backdrop |

## Dashboard
| File | What to capture |
|---|---|
| `dashboard.jpg` | Home screen with hero banner + first rail |
| `dashboard_rails.jpg` | Scrolled further, multiple rails visible |

## Clips
| File | What to capture |
|---|---|
| `clips.png` | A clip filling the screen with the side action column visible |
| `clip_overlay.png` | Clip with like/mute icons highlighted |

## How to capture

```bash
# Connect device via ADB, then:
adb shell screencap -p /sdcard/shot.png
adb pull /sdcard/shot.png docs/screenshots/dashboard.png
adb shell rm /sdcard/shot.png
```

Recommended resolution: device-native (e.g. 1080 × 2400 portrait, 2400 × 1080 landscape). The README renders them at full markdown width, so don't crop too aggressively.
