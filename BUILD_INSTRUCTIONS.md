# Build Instructions

## Quick Start

1. **Copy music files to assets** (recommended for bundling with app):
   ```bash
   ./copy_music_to_assets.sh
   ```

2. **Build the app**:
   ```bash
   ./gradlew assembleDebug
   ```

3. **Install on device**:
   ```bash
   adb install app/build/outputs/apk/debug/app-debug.apk
   ```

## Alternative: Copy Music to Device Storage

If you prefer to keep music files separate from the app:

```bash
./copy_music.sh
```

This copies music files to `/sdcard/Music/` on your Android device.

## Weather API Setup (Optional)

The app works out of the box using the free wttr.in service. For better reliability, you can optionally:

1. Sign up at https://openweathermap.org/api
2. Get your free API key
3. Edit `app/src/main/java/com/animalcrossing/player/WeatherAPI.java`
4. Replace `YOUR_API_KEY_HERE` with your actual API key

## Testing

1. Launch the app
2. Default location is "Cambridge, MA 02141"
3. Tap "Change Location" to test with different locations
4. Tap "Play" to start music based on current time and weather
5. Turn off network to test offline mode (should use random weather)

## File Structure

```
app/
├── src/main/
│   ├── assets/
│   │   └── Music/          # Music files bundled with app (161 files)
│   ├── java/com/animalcrossing/player/
│   │   ├── MainActivity.java      # Main UI
│   │   ├── MusicService.java      # Background music service
│   │   ├── MusicFileMatcher.java  # Matches files to time/weather
│   │   └── WeatherAPI.java        # Weather fetching
│   └── res/
│       └── layout/
│           └── activity_main.xml   # UI layout
```

## Troubleshooting

- **Music not found**: Check logcat for paths the app tried. Ensure files are in assets or device storage.
- **Weather not loading**: Check internet connection. The app falls back to random weather if offline.
- **Build errors**: Ensure Android SDK is properly configured and Gradle syncs successfully.



