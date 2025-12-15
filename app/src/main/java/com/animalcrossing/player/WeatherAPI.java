package com.animalcrossing.player;

import android.content.Context;
import android.net.ConnectivityManager;
import android.net.NetworkInfo;
import android.os.Handler;
import android.os.Looper;
import android.util.Log;

import com.google.gson.JsonObject;
import com.google.gson.JsonParser;

import java.io.IOException;

import okhttp3.Call;
import okhttp3.Callback;
import okhttp3.OkHttpClient;
import okhttp3.Request;
import okhttp3.Response;

public class WeatherAPI {
    private static final String TAG = "WeatherAPI";
    // Using OpenWeatherMap free tier - user needs to sign up at openweathermap.org
    // For testing without API key, you can use wttr.in which doesn't require an API key
    private static final String API_KEY = "YOUR_API_KEY_HERE"; // Replace with your OpenWeatherMap API key
    private static final String BASE_URL = "https://api.openweathermap.org/data/2.5/weather";
    private static final String FALLBACK_URL = "https://wttr.in/"; // Free alternative, no API key needed
    
    private Context context;
    private OkHttpClient client;
    
    public interface WeatherCallback {
        void onSuccess(String weather);
        void onError(String error);
    }
    
    public WeatherAPI(Context context) {
        this.context = context;
        this.client = new OkHttpClient.Builder()
            .connectTimeout(10, java.util.concurrent.TimeUnit.SECONDS)
            .readTimeout(10, java.util.concurrent.TimeUnit.SECONDS)
            .build();
    }
    
    public void getWeather(String location, WeatherCallback callback) {
        if (!isNetworkAvailable()) {
            callback.onError("Network unavailable");
            return;
        }
        
        // Try OpenWeatherMap first if API key is set
        if (!API_KEY.equals("YOUR_API_KEY_HERE") && !API_KEY.isEmpty()) {
            getWeatherFromOpenWeatherMap(location, callback);
        } else {
            // Use free alternative
            getWeatherFromWttrIn(location, callback);
        }
    }
    
    private void getWeatherFromOpenWeatherMap(String location, WeatherCallback callback) {
        // Parse location (e.g., "Cambridge, MA 02141" -> "Cambridge,MA,US")
        String query = parseLocation(location);
        String url = BASE_URL + "?q=" + query + "&appid=" + API_KEY + "&units=metric";
        
        Request request = new Request.Builder()
            .url(url)
            .build();
        
        client.newCall(request).enqueue(new Callback() {
            @Override
            public void onFailure(Call call, IOException e) {
                Log.e(TAG, "OpenWeatherMap API request failed", e);
                // Fallback to wttr.in
                getWeatherFromWttrIn(location, callback);
            }
            
            @Override
            public void onResponse(Call call, Response response) throws IOException {
                if (!response.isSuccessful()) {
                    Log.w(TAG, "OpenWeatherMap API error: " + response.code());
                    // Fallback to wttr.in
                    getWeatherFromWttrIn(location, callback);
                    return;
                }
                
                String responseBody = response.body().string();
                String weather = parseWeather(responseBody);
                
                new Handler(Looper.getMainLooper()).post(() -> {
                    if (weather != null) {
                        callback.onSuccess(weather);
                    } else {
                        // Fallback to wttr.in
                        getWeatherFromWttrIn(location, callback);
                    }
                });
            }
        });
    }
    
    private void getWeatherFromWttrIn(String location, WeatherCallback callback) {
        // wttr.in is a free weather service, no API key needed
        // Format: wttr.in/Cambridge,MA?format=j1
        String query = parseLocationForWttr(location);
        String url = FALLBACK_URL + query + "?format=j1";
        
        Request request = new Request.Builder()
            .url(url)
            .addHeader("User-Agent", "AnimalCrossingPlayer/1.0")
            .build();
        
        client.newCall(request).enqueue(new Callback() {
            @Override
            public void onFailure(Call call, IOException e) {
                Log.e(TAG, "wttr.in API request failed", e);
                new Handler(Looper.getMainLooper()).post(() -> {
                    callback.onError(e.getMessage());
                });
            }
            
            @Override
            public void onResponse(Call call, Response response) throws IOException {
                if (!response.isSuccessful()) {
                    new Handler(Looper.getMainLooper()).post(() -> {
                        callback.onError("API error: " + response.code());
                    });
                    return;
                }
                
                String responseBody = response.body().string();
                String weather = parseWeatherFromWttr(responseBody);
                
                new Handler(Looper.getMainLooper()).post(() -> {
                    if (weather != null) {
                        callback.onSuccess(weather);
                    } else {
                        callback.onError("Failed to parse weather");
                    }
                });
            }
        });
    }
    
    private String parseLocation(String location) {
        // Parse for OpenWeatherMap: "Cambridge, MA 02141" -> "Cambridge,MA,US"
        String[] parts = location.split(",");
        if (parts.length >= 2) {
            String city = parts[0].trim();
            String state = parts[1].trim().split("\\s+")[0]; // Get state abbreviation
            return city + "," + state + ",US";
        }
        return location.replace(" ", ",") + ",US";
    }
    
    private String parseLocationForWttr(String location) {
        // Parse for wttr.in: "Cambridge, MA 02141" -> "Cambridge,MA"
        String[] parts = location.split(",");
        if (parts.length >= 2) {
            String city = parts[0].trim();
            String state = parts[1].trim().split("\\s+")[0];
            return city + "," + state;
        }
        // Remove zip code if present
        return location.replaceAll("\\s+\\d{5}", "").replace(" ", ",");
    }
    
    private String parseWeather(String jsonResponse) {
        try {
            JsonObject json = JsonParser.parseString(jsonResponse).getAsJsonObject();
            
            // Get weather condition
            String mainCondition = json.getAsJsonArray("weather")
                .get(0).getAsJsonObject()
                .get("main").getAsString();
            
            // Map to our weather types
            String weather = mapWeatherCondition(mainCondition);
            
            // Check for snow (can be in snow object or weather condition)
            if (json.has("snow")) {
                JsonObject snowObj = json.getAsJsonObject("snow");
                if (snowObj.has("1h") && snowObj.get("1h").getAsDouble() > 0) {
                    weather = "Snowy Weather";
                }
            }
            
            return weather;
        } catch (Exception e) {
            Log.e(TAG, "Error parsing weather JSON", e);
            return null;
        }
    }
    
    private String parseWeatherFromWttr(String jsonResponse) {
        try {
            JsonObject json = JsonParser.parseString(jsonResponse).getAsJsonObject();
            
            // wttr.in format: current_condition[0].weatherDesc[0].value
            JsonObject currentCondition = json.getAsJsonArray("current_condition")
                .get(0).getAsJsonObject();
            
            String condition = currentCondition.getAsJsonArray("weatherDesc")
                .get(0).getAsJsonObject()
                .get("value").getAsString();
            
            // Map to our weather types
            return mapWeatherCondition(condition);
        } catch (Exception e) {
            Log.e(TAG, "Error parsing wttr.in JSON", e);
            return null;
        }
    }
    
    private String mapWeatherCondition(String condition) {
        condition = condition.toLowerCase();
        if (condition.contains("rain") || condition.contains("drizzle") || condition.contains("thunderstorm")) {
            return "Rainy Weather";
        } else if (condition.contains("snow")) {
            return "Snowy Weather";
        } else {
            return "Sunny Weather";
        }
    }
    
    private boolean isNetworkAvailable() {
        ConnectivityManager connectivityManager = 
            (ConnectivityManager) context.getSystemService(Context.CONNECTIVITY_SERVICE);
        NetworkInfo activeNetworkInfo = connectivityManager.getActiveNetworkInfo();
        return activeNetworkInfo != null && activeNetworkInfo.isConnected();
    }
}

