#!/bin/bash
# Script to copy music files to Android device

DEVICE_PATH="/sdcard/Music"

echo "Copying music files to Android device..."
echo "Make sure your device is connected via USB and USB debugging is enabled."

# Check if adb is available
if ! command -v adb &> /dev/null; then
    echo "Error: adb not found. Please install Android SDK Platform Tools."
    exit 1
fi

# Check if device is connected
if ! adb devices | grep -q "device$"; then
    echo "Error: No Android device found. Please connect your device and enable USB debugging."
    exit 1
fi

# Create Music directory on device
adb shell mkdir -p "$DEVICE_PATH"

# Copy music files
echo "Copying files from Music/ to $DEVICE_PATH..."
adb push Music/*.mp3 "$DEVICE_PATH/"

echo "Done! Music files copied to $DEVICE_PATH"
echo "You can now run the app and it should find the music files."

