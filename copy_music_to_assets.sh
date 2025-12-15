#!/bin/bash
# Script to copy music files to Android assets directory

ASSETS_DIR="app/src/main/assets/Music"
SOURCE_DIR="Music"

echo "Copying music files to Android assets directory..."

# Create assets directory if it doesn't exist
mkdir -p "$ASSETS_DIR"

# Copy all MP3 files
if [ -d "$SOURCE_DIR" ]; then
    echo "Copying MP3 files from $SOURCE_DIR to $ASSETS_DIR..."
    cp "$SOURCE_DIR"/*.mp3 "$ASSETS_DIR/" 2>/dev/null
    
    COUNT=$(ls -1 "$ASSETS_DIR"/*.mp3 2>/dev/null | wc -l)
    echo "Done! Copied $COUNT music files to assets."
    echo "The music files will be bundled with the app."
else
    echo "Error: $SOURCE_DIR directory not found!"
    exit 1
fi



