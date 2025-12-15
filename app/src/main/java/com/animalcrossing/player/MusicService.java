package com.animalcrossing.player;

import android.app.Service;
import android.content.Intent;
import android.media.MediaPlayer;
import android.os.Binder;
import android.os.Handler;
import android.os.IBinder;
import android.os.Looper;
import android.util.Log;

import java.io.File;
import java.io.IOException;
import java.util.ArrayList;
import java.util.List;
import java.util.Random;

public class MusicService extends Service {
    private static final String TAG = "MusicService";
    private final IBinder binder = new LocalBinder();
    private MediaPlayer mediaPlayer;
    private String currentLocation = "Cambridge, MA 02141";
    private String currentWeather = "Loading...";
    private String nowPlaying = "";
    private String status = "Ready";
    private boolean isPlaying = false;
    private boolean isPaused = false;
    private Handler handler = new Handler(Looper.getMainLooper());
    private WeatherAPI weatherAPI;
    private MusicFileMatcher musicMatcher;

    public enum EndOfSongBehavior {
        LOOP,
        SHUFFLE
    }

    private EndOfSongBehavior endOfSongBehavior = EndOfSongBehavior.LOOP;

    public class LocalBinder extends Binder {
        MusicService getService() {
            return MusicService.this;
        }
    }

    @Override
    public IBinder onBind(Intent intent) {
        return binder;
    }

    @Override
    public void onCreate() {
        super.onCreate();
        weatherAPI = new WeatherAPI(this);
        musicMatcher = new MusicFileMatcher(this);
        updateWeatherAndMusic();
    }

    @Override
    public int onStartCommand(Intent intent, int flags, int startId) {
        return START_STICKY;
    }

    public void updateLocation(String location) {
        currentLocation = location;
        updateWeatherAndMusic();
    }

    private void updateWeatherAndMusic() {
        handler.post(() -> {
            status = "Loading weather...";
            weatherAPI.getWeather(currentLocation, new WeatherAPI.WeatherCallback() {
                @Override
                public void onSuccess(String weather) {
                    currentWeather = weather;
                    status = "Weather loaded";
                    if (isPlaying) {
                        playMusic(currentLocation);
                    }
                }

                @Override
                public void onError(String error) {
                    currentWeather = getRandomWeather();
                    status = "Network unavailable. Using random weather.";
                    if (isPlaying) {
                        playMusic(currentLocation);
                    }
                }
            });
        });
    }

    private String getRandomWeather() {
        List<String> availableWeathers = musicMatcher.getAvailableWeatherTypes();
        if (availableWeathers.isEmpty()) {
            String[] defaultWeathers = {"Sunny Weather", "Rainy Weather", "Snowy Weather"};
            return defaultWeathers[new Random().nextInt(defaultWeathers.length)];
        }
        return availableWeathers.get(new Random().nextInt(availableWeathers.size()));
    }

    public void playMusic(String location) {
        if (isPaused) {
            resumeMusic();
            return;
        }
        stopMusic();

        try {
            String musicFile = musicMatcher.findMusicFile(currentWeather);
            if (musicFile == null) {
                status = "Music file not found";
                Log.e(TAG, "No music file found for weather: " + currentWeather);
                return;
            }

            startPlaying(musicFile);
        } catch (IOException e) {
            Log.e(TAG, "Error playing music", e);
            status = "Error: " + e.getMessage();
            isPlaying = false;
        }
    }

    public void playRandomSong() {
        stopMusic();
        String musicFile = musicMatcher.getRandomMusicFile();
        if (musicFile == null) {
            status = "No music files available";
            return;
        }
        try {
            startPlaying(musicFile);
        } catch (IOException e) {
            Log.e(TAG, "Error playing random song", e);
            status = "Error: " + e.getMessage();
            isPlaying = false;
        }
    }

    private void startPlaying(String musicFile) throws IOException {
        if (musicMatcher.isUsingAssets()) {
            android.content.res.AssetFileDescriptor afd = getAssets().openFd("Music/" + musicFile);
            mediaPlayer = new MediaPlayer();
            mediaPlayer.setDataSource(afd.getFileDescriptor(), afd.getStartOffset(), afd.getLength());
            afd.close();
        } else {
            File file = new File(musicMatcher.getMusicDirectory(), musicFile);
            if (!file.exists()) {
                status = "File not found: " + musicFile;
                Log.e(TAG, "Music file not found in " + musicMatcher.getMusicDirectory());
                return;
            }
            mediaPlayer = new MediaPlayer();
            mediaPlayer.setDataSource(file.getAbsolutePath());
        }

        mediaPlayer.prepare();
        mediaPlayer.setLooping(endOfSongBehavior == EndOfSongBehavior.LOOP);
        mediaPlayer.start();

        isPlaying = true;
        isPaused = false;
        nowPlaying = musicFile;
        status = "Playing";

        setupMediaPlayerListeners();
    }

    private void setupMediaPlayerListeners() {
        mediaPlayer.setOnCompletionListener(mp -> {
            if (endOfSongBehavior == EndOfSongBehavior.SHUFFLE) {
                playRandomSong();
            } else {
                isPlaying = false;
                status = "Finished";
            }
        });

        mediaPlayer.setOnErrorListener((mp, what, extra) -> {
            Log.e(TAG, "MediaPlayer error: " + what + ", " + extra);
            isPlaying = false;
            status = "Error playing music";
            return true;
        });
    }

    public void pauseMusic() {
        if (mediaPlayer != null && isPlaying) {
            mediaPlayer.pause();
            isPlaying = false;
            isPaused = true;
            status = "Paused";
        }
    }

    public void resumeMusic() {
        if (mediaPlayer != null && isPaused) {
            mediaPlayer.start();
            isPlaying = true;
            isPaused = false;
            status = "Playing";
        }
    }

    public void stopMusic() {
        if (mediaPlayer != null) {
            if (isPlaying || isPaused) {
                mediaPlayer.stop();
            }
            mediaPlayer.release();
            mediaPlayer = null;
            isPlaying = false;
            isPaused = false;
            nowPlaying = "";
            status = "Stopped";
        }
    }

    public void seekTo(int position) {
        if (mediaPlayer != null) {
            mediaPlayer.seekTo(position);
        }
    }

    public void setEndOfSongBehavior(EndOfSongBehavior behavior) {
        this.endOfSongBehavior = behavior;
        if (mediaPlayer != null) {
            mediaPlayer.setLooping(behavior == EndOfSongBehavior.LOOP);
        }
    }

    public List<String> getAvailableWeatherTypes() {
        return musicMatcher.getAvailableWeatherTypes();
    }

    public void setCurrentWeather(String weather) {
        this.currentWeather = weather;
    }

    public boolean isPlaying() {
        return isPlaying;
    }

    public boolean isPaused() {
        return isPaused;
    }

    public int getCurrentPosition() {
        if (mediaPlayer != null && (isPlaying || isPaused)) {
            return mediaPlayer.getCurrentPosition();
        }
        return 0;
    }

    public int getDuration() {
        if (mediaPlayer != null) {
            return mediaPlayer.getDuration();
        }
        return 0;
    }

    public String getCurrentWeather() {
        return currentWeather;
    }

    public String getNowPlaying() {
        return nowPlaying;
    }

    public String getStatus() {
        return status;
    }

    @Override
    public void onDestroy() {
        stopMusic();
        super.onDestroy();
    }
}
