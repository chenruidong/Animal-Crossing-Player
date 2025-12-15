# Animal Crossing Player Android App

An Android app that plays Animal Crossing music based on the current time and weather conditions in a selected location.

## Features

- **Time-based music selection**: Automatically selects music based on the current hour
- **Weather-based music selection**: Matches music to current weather conditions (Sunny, Rainy, Snowy)
- **Location selection**: Defaults to Cambridge, MA 02141, but allows custom location input
- **Offline fallback**: When network is unavailable, uses random weather from available music files
- **Background playback**: Music continues playing in the background via a service

## Setup Instructions

### 1. Weather API Setup (Optional)

The app uses a free weather service (wttr.in) by default, which doesn't require an API key. However, for better reliability, you can optionally set up OpenWeatherMap:

1. Sign up for a free account at https://openweathermap.org/api
2. Get your API key from the dashboard
3. Replace `YOUR_API_KEY_HERE` in `app/src/main/java/com/animalcrossing/player/WeatherAPI.java` with your actual API key

**Note**: The app will automatically fall back to wttr.in if no API key is configured or if OpenWeatherMap fails.

### 2. Add Music Files

You have two options for adding music files:

**Option A: Bundle with App (Recommended for distribution)**
```bash
./copy_music_to_assets.sh
```
This copies music files to `app/src/main/assets/Music/` so they're bundled with the app. The app will automatically load them from assets.

**Option B: Copy to Device Storage**
Copy your music files to one of these locations on your Android device:

1. **Using ADB (Recommended)**
   ```bash
   ./copy_music.sh
   ```
   Or manually:
   ```bash
   adb push Music /sdcard/Music
   ```

2. **Manual Transfer**
   - Connect your device via USB
   - Copy the `Music` folder to `/sdcard/Music/` on your device

3. **App-specific directory**
   - The app will also check `/sdcard/Android/data/com.animalcrossing.player/files/Music/`

### 3. Build and Install

```bash
./gradlew assembleDebug
adb install app/build/outputs/apk/debug/app-debug.apk
```

Or open the project in Android Studio and run it directly.

## File Naming Convention

The app expects music files to be named in this format:
- `1-01. 1 a.m. (~Sunny Weather~).mp3`
- `1-02. 2 a.m. (~Sunny Weather~).mp3`
- `2-01. 1 p.m. (~Rainy Weather~).mp3`
- etc.

The app matches files based on:
- Time: "1 a.m.", "2 a.m.", ..., "11 a.m.", "Noon", "1 p.m.", ..., "11 p.m.", "Midnight"
- Weather: "Sunny Weather", "Rainy Weather", "Snowy Weather"

## Permissions

The app requires:
- `INTERNET` - To fetch weather data
- `ACCESS_NETWORK_STATE` - To check network availability
- `READ_EXTERNAL_STORAGE` (Android 12 and below) or `READ_MEDIA_AUDIO` (Android 13+) - To read music files

## Usage

1. Launch the app
2. The app will automatically fetch weather for the default location (Cambridge, MA 02141)
3. Tap "Change Location" to enter a different location
4. Tap "Play" to start playing music matching the current time and weather
5. Use "Pause" and "Stop" to control playback

## Weather Mapping

The app maps OpenWeatherMap conditions to Animal Crossing weather types:
- **Sunny Weather**: Clear, Clouds, etc.
- **Rainy Weather**: Rain, Drizzle, Thunderstorm
- **Snowy Weather**: Snow

When network is unavailable, the app randomly selects one of the three weather types.

## Troubleshooting

- **Music not playing**: Check that music files are in the correct location and have the expected naming format
- **Weather not loading**: Verify your OpenWeatherMap API key is correct and you have internet connectivity
- **File not found errors**: Check the logcat output to see which paths the app tried

## License

This project is provided as-is for personal use.

