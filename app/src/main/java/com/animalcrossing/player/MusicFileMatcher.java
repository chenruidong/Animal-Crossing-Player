package com.animalcrossing.player;

import android.content.Context;
import android.content.res.AssetManager;
import android.util.Log;

import java.io.File;
import java.io.IOException;
import java.util.ArrayList;
import java.util.Calendar;
import java.util.List;
import java.util.Random;

public class MusicFileMatcher {
    private static final String TAG = "MusicFileMatcher";
    private Context context;
    private List<String> musicFiles;
    private File musicDirectory;

    public MusicFileMatcher(Context context) {
        this.context = context;
        loadMusicFiles();
    }

    private void loadMusicFiles() {
        musicFiles = new ArrayList<>();

        // Try multiple possible locations for music files
        File[] possibleDirs = {
            new File(context.getExternalFilesDir(null), "Music"),
            new File(context.getFilesDir(), "Music"),
            new File("/sdcard/Music"),
            new File("/storage/emulated/0/Music")
        };

        for (File dir : possibleDirs) {
            if (dir.exists() && dir.isDirectory()) {
                File[] files = dir.listFiles((d, name) -> name.toLowerCase().endsWith(".mp3"));
                if (files != null && files.length > 0) {
                    musicDirectory = dir;
                    for (File file : files) {
                        musicFiles.add(file.getName());
                    }
                    Log.d(TAG, "Loaded " + musicFiles.size() + " music files from " + dir.getAbsolutePath());
                    break;
                }
            }
        }

        // Also try assets folder
        if (musicFiles.isEmpty()) {
            try {
                AssetManager assetManager = context.getAssets();
                String[] assetFiles = assetManager.list("Music");
                if (assetFiles != null) {
                    for (String file : assetFiles) {
                        if (file.toLowerCase().endsWith(".mp3")) {
                            musicFiles.add(file);
                        }
                    }
                    Log.d(TAG, "Loaded " + musicFiles.size() + " music files from assets");
                }
            } catch (IOException e) {
                Log.e(TAG, "Error loading assets", e);
            }
        }

        Log.d(TAG, "Total music files loaded: " + musicFiles.size());
    }

    public String findMusicFile(String weather) {
        Calendar calendar = Calendar.getInstance();
        int hour = calendar.get(Calendar.HOUR_OF_DAY);

        // Determine time period based on file naming pattern
        String timePattern = getTimePattern(hour);

        // Find matching file
        List<String> matches = new ArrayList<>();
        String weatherPattern = weather.replace(" Weather", "").toLowerCase();

        Log.d(TAG, "Searching for time: " + timePattern + ", weather: " + weatherPattern);

        for (String file : musicFiles) {
            String lowerFile = file.toLowerCase();
            // Check if file matches both time and weather
            // Files are named like "1-01. 1 a.m. (~Sunny Weather~).mp3"
            boolean timeMatch = lowerFile.contains(timePattern.toLowerCase());
            boolean weatherMatch = lowerFile.contains("~" + weatherPattern + " weather~") ||
                                  lowerFile.contains("(" + weatherPattern + " weather)");

            if (timeMatch && weatherMatch) {
                matches.add(file);
                Log.d(TAG, "Found match: " + file);
            }
        }

        if (matches.isEmpty()) {
            Log.w(TAG, "No exact match found for time: " + timePattern + ", weather: " + weather);
            // Fallback: return any file with matching weather
            for (String file : musicFiles) {
                String lowerFile = file.toLowerCase();
                if (lowerFile.contains("~" + weatherPattern + " weather~") ||
                    lowerFile.contains("(" + weatherPattern + " weather)")) {
                    matches.add(file);
                }
            }
        }

        if (matches.isEmpty()) {
            Log.e(TAG, "No music files found for weather: " + weather);
            // Last resort: return random file
            if (!musicFiles.isEmpty()) {
                return musicFiles.get(new Random().nextInt(musicFiles.size()));
            }
            return null;
        }

        // Return first match (or random if multiple)
        if (matches.size() > 1) {
            return matches.get(new Random().nextInt(matches.size()));
        }

        return matches.get(0);
    }

    public String getRandomMusicFile() {
        if (musicFiles.isEmpty()) {
            return null;
        }
        return musicFiles.get(new Random().nextInt(musicFiles.size()));
    }

    private String getTimePattern(int hour) {
        // Map hour to file naming pattern
        // Files are named like "1-01. 1 a.m. (~Sunny Weather~).mp3"
        // or "1-12 Noon (~Sunny Weather~).mp3"
        // or "2-12 Midnight (~Sunny Weather~).mp3"
        if (hour == 0) {
            return "midnight";
        } else if (hour == 12) {
            return "noon";
        } else if (hour < 12) {
            return hour + " a.m.";
        } else {
            int pmHour = hour - 12;
            if (pmHour == 0) {
                return "midnight";
            }
            return pmHour + " p.m.";
        }
    }

    public File getMusicDirectory() {
        return musicDirectory;
    }

    public boolean isUsingAssets() {
        return musicDirectory == null;
    }

    public List<String> getAllMusicFiles() {
        return new ArrayList<>(musicFiles);
    }

    public List<String> getAvailableWeatherTypes() {
        List<String> weathers = new ArrayList<>();
        for (String file : musicFiles) {
            String lowerFile = file.toLowerCase();
            if (lowerFile.contains("sunny weather") && !weathers.contains("Sunny Weather")) {
                weathers.add("Sunny Weather");
            } else if (lowerFile.contains("rainy weather") && !weathers.contains("Rainy Weather")) {
                weathers.add("Rainy Weather");
            } else if (lowerFile.contains("snowy weather") && !weathers.contains("Snowy Weather")) {
                weathers.add("Snowy Weather");
            }
        }
        return weathers;
    }
}
