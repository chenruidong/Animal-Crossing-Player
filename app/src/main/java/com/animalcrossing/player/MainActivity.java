package com.animalcrossing.player;

import android.content.ComponentName;
import android.content.Context;
import android.content.DialogInterface;
import android.content.Intent;
import android.content.ServiceConnection;
import android.os.Bundle;
import android.os.Handler;
import android.os.IBinder;
import android.os.Looper;
import android.view.View;
import android.widget.AdapterView;
import android.widget.ArrayAdapter;
import android.widget.Button;
import android.widget.SeekBar;
import android.widget.Spinner;
import android.widget.TextView;
import android.widget.Toast;

import androidx.appcompat.app.AlertDialog;
import androidx.appcompat.app.AppCompatActivity;

import java.text.SimpleDateFormat;
import java.util.Date;
import java.util.List;
import java.util.Locale;

public class MainActivity extends AppCompatActivity {
    private TextView timeText;
    private TextView weatherText;
    private TextView nowPlayingText;
    private TextView statusText;
    private SeekBar songSeekBar;
    private TextView songProgressText;
    private Button playButton;
    private Button pauseButton;
    private Button shuffleButton;
    private Button changeWeatherButton;
    private Spinner endOfSongSpinner;

    private MusicService musicService;
    private boolean serviceBound = false;
    private String currentLocation = "Cambridge, MA 02141";
    private Handler handler = new Handler(Looper.getMainLooper());

    private ServiceConnection serviceConnection = new ServiceConnection() {
        @Override
        public void onServiceConnected(ComponentName name, IBinder service) {
            MusicService.LocalBinder binder = (MusicService.LocalBinder) service;
            musicService = binder.getService();
            serviceBound = true;
            updateUI();
        }

        @Override
        public void onServiceDisconnected(ComponentName name) {
            serviceBound = false;
        }
    };

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_main);

        initializeViews();
        setupButtons();
        setupSeekBar();
        startMusicService();
        startTimeUpdates();
    }

    private void initializeViews() {
        timeText = findViewById(R.id.timeText);
        weatherText = findViewById(R.id.weatherText);
        nowPlayingText = findViewById(R.id.nowPlayingText);
        statusText = findViewById(R.id.statusText);
        songSeekBar = findViewById(R.id.songSeekBar);
        songProgressText = findViewById(R.id.songProgressText);
        playButton = findViewById(R.id.playButton);
        pauseButton = findViewById(R.id.pauseButton);
        shuffleButton = findViewById(R.id.shuffleButton);
        changeWeatherButton = findViewById(R.id.changeWeatherButton);
        endOfSongSpinner = findViewById(R.id.endOfSongSpinner);
    }

    private void setupButtons() {
        playButton.setOnClickListener(v -> {
            if (serviceBound && musicService != null) {
                musicService.playMusic(currentLocation);
                updateUI();
            }
        });

        pauseButton.setOnClickListener(v -> {
            if (serviceBound && musicService != null) {
                musicService.pauseMusic();
                updateUI();
            }
        });

        shuffleButton.setOnClickListener(v -> {
            if (serviceBound && musicService != null) {
                musicService.playRandomSong();
            }
        });
        changeWeatherButton.setOnClickListener(v -> showWeatherDialog());

        endOfSongSpinner.setOnItemSelectedListener(new AdapterView.OnItemSelectedListener() {
            @Override
            public void onItemSelected(AdapterView<?> parent, View view, int position, long id) {
                if (serviceBound && musicService != null) {
                    String selectedMode = (String) parent.getItemAtPosition(position);
                    if ("Shuffle".equals(selectedMode)) {
                        musicService.setEndOfSongBehavior(MusicService.EndOfSongBehavior.SHUFFLE);
                    } else {
                        musicService.setEndOfSongBehavior(MusicService.EndOfSongBehavior.LOOP);
                    }
                }
            }

            @Override
            public void onNothingSelected(AdapterView<?> parent) {
            }
        });
    }

    private void setupSeekBar() {
        songSeekBar.setOnSeekBarChangeListener(new SeekBar.OnSeekBarChangeListener() {
            @Override
            public void onProgressChanged(SeekBar seekBar, int progress, boolean fromUser) {
                if (fromUser && serviceBound && musicService != null) {
                    // Update the time text as the user scrubs
                    songProgressText.setText(formatMillis(progress) + " / " + formatMillis(musicService.getDuration()));
                }
            }

            @Override
            public void onStartTrackingTouch(SeekBar seekBar) {
                // No specific action needed when starting to touch
            }

            @Override
            public void onStopTrackingTouch(SeekBar seekBar) {
                if (serviceBound && musicService != null) {
                    musicService.seekTo(seekBar.getProgress());
                }
            }
        });
    }

    private void showWeatherDialog() {
        if (serviceBound && musicService != null) {
            List<String> weatherTypes = musicService.getAvailableWeatherTypes();
            ArrayAdapter<String> adapter = new ArrayAdapter<>(this, android.R.layout.simple_spinner_item, weatherTypes);

            new AlertDialog.Builder(this)
                    .setTitle("Select Weather")
                    .setAdapter(adapter, new DialogInterface.OnClickListener() {
                        @Override
                        public void onClick(DialogInterface dialog, int which) {
                            String selectedWeather = weatherTypes.get(which);
                            musicService.setCurrentWeather(selectedWeather);
                            musicService.playMusic(currentLocation);
                        }
                    })
                    .setNegativeButton("Cancel", null)
                    .show();
        }
    }

    private void startMusicService() {
        Intent intent = new Intent(this, MusicService.class);
        bindService(intent, serviceConnection, Context.BIND_AUTO_CREATE);
        startService(intent);
    }

    private void startTimeUpdates() {
        handler.post(new Runnable() {
            @Override
            public void run() {
                updateTime();
                updateUI(); // Also update UI to reflect any changes
                handler.postDelayed(this, 1000); // Update every second
            }
        });
    }

    private void updateTime() {
        SimpleDateFormat sdf = new SimpleDateFormat("h:mm a", Locale.getDefault());
        timeText.setText(sdf.format(new Date()));
    }

    private String formatMillis(int millis) {
        int seconds = (millis / 1000) % 60;
        int minutes = (millis / (1000 * 60)) % 60;
        return String.format(Locale.getDefault(), "%d:%02d", minutes, seconds);
    }

    private void updateUI() {
        if (serviceBound && musicService != null) {
            weatherText.setText(musicService.getCurrentWeather());
            nowPlayingText.setText(musicService.getNowPlaying());
            statusText.setText(musicService.getStatus());

            boolean isPlaying = musicService.isPlaying();
            playButton.setEnabled(!isPlaying);
            pauseButton.setEnabled(isPlaying);

            int currentPosition = musicService.getCurrentPosition();
            int duration = musicService.getDuration();
            songSeekBar.setMax(duration > 0 ? duration : 100);
            songSeekBar.setProgress(currentPosition);

            songProgressText.setText(formatMillis(currentPosition) + " / " + formatMillis(duration));
        }
    }

    @Override
    protected void onResume() {
        super.onResume();
        updateUI();
    }

    @Override
    protected void onDestroy() {
        super.onDestroy();
        if (serviceBound) {
            unbindService(serviceConnection);
            serviceBound = false;
        }
    }
}
