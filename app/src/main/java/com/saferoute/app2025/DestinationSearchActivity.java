package com.saferoute.app2025;

import android.Manifest;
import android.content.Intent;
import android.content.SharedPreferences;
import android.content.pm.PackageManager;
import android.os.Bundle;
import android.text.Editable;
import android.text.TextWatcher;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.EditText;
import android.widget.ImageView;
import android.widget.ProgressBar;
import android.widget.TextView;
import android.widget.Toast;
import androidx.annotation.NonNull;
import androidx.appcompat.app.AppCompatActivity;
import androidx.core.app.ActivityCompat;
import androidx.core.content.ContextCompat;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;
import com.google.android.gms.location.FusedLocationProviderClient;
import com.google.android.gms.location.LocationServices;
import com.google.gson.Gson;
import com.google.gson.JsonArray;
import com.google.gson.JsonObject;
import okhttp3.Call;
import okhttp3.Callback;
import okhttp3.OkHttpClient;
import okhttp3.Request;
import okhttp3.Response;
import java.io.IOException;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

public class DestinationSearchActivity extends AppCompatActivity {

    private EditText etSearch;
    private ImageView btnClear, btnCurrentLocation;
    private RecyclerView recyclerViewResults;
    private ProgressBar progressBar;
    private View noResultsView, recentSearchesView;
    private SearchAdapter adapter;
    private FusedLocationProviderClient fusedLocationClient;
    private double currentLat = 0;
    private double currentLon = 0;
    private SharedPreferences prefs;
    private static final String RECENT_SEARCHES_KEY = "recent_searches";
    private static final int LOCATION_PERMISSION_REQUEST = 101;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_destination_search);

        initializeViews();
        setupRecyclerView();
        fusedLocationClient = LocationServices.getFusedLocationProviderClient(this);
        prefs = getSharedPreferences("app_prefs", MODE_PRIVATE);

        checkLocationPermission();
        loadRecentSearches();
    }

    private void initializeViews() {
        etSearch = findViewById(R.id.etSearch);
        btnClear = findViewById(R.id.btnClear);
        btnCurrentLocation = findViewById(R.id.btnCurrentLocation);
        recyclerViewResults = findViewById(R.id.recyclerViewResults);
        progressBar = findViewById(R.id.progressBar);
        noResultsView = findViewById(R.id.noResultsView);
        recentSearchesView = findViewById(R.id.recentSearchesView);

        findViewById(R.id.btnBack).setOnClickListener(v -> finish());

        etSearch.addTextChangedListener(new TextWatcher() {
            @Override
            public void beforeTextChanged(CharSequence s, int start, int count, int after) {}

            @Override
            public void onTextChanged(CharSequence s, int start, int before, int count) {
                btnClear.setVisibility(s.length() > 0 ? View.VISIBLE : View.GONE);
                if (s.length() > 2) {
                    searchPlaces(s.toString());
                } else {
                    showRecentSearches();
                }
            }

            @Override
            public void afterTextChanged(Editable s) {}
        });

        btnClear.setOnClickListener(v -> {
            etSearch.setText("");
            showRecentSearches();
        });

        btnCurrentLocation.setOnClickListener(v -> {
            if (currentLat != 0 && currentLon != 0) {
                selectCurrentLocation();
            } else {
                getCurrentLocation();
            }
        });

        etSearch.setOnEditorActionListener((v, actionId, event) -> {
            if (actionId == android.view.inputmethod.EditorInfo.IME_ACTION_SEARCH) {
                String query = etSearch.getText().toString().trim();
                if (!query.isEmpty()) {
                    searchPlaces(query);
                }
                return true;
            }
            return false;
        });
    }

    private void setupRecyclerView() {
        adapter = new SearchAdapter();
        recyclerViewResults.setLayoutManager(new LinearLayoutManager(this));
        recyclerViewResults.setAdapter(adapter);

        adapter.setOnItemClickListener((location, displayName) -> {
            saveToRecentSearches(displayName);
            navigateToMap(location, displayName);
        });
    }

    private void checkLocationPermission() {
        if (ContextCompat.checkSelfPermission(this, Manifest.permission.ACCESS_FINE_LOCATION)
                != PackageManager.PERMISSION_GRANTED) {
            ActivityCompat.requestPermissions(this,
                    new String[]{Manifest.permission.ACCESS_FINE_LOCATION},
                    LOCATION_PERMISSION_REQUEST);
        } else {
            getCurrentLocation();
        }
    }

    @Override
    public void onRequestPermissionsResult(int requestCode, @NonNull String[] permissions,
                                           @NonNull int[] grantResults) {
        super.onRequestPermissionsResult(requestCode, permissions, grantResults);
        if (requestCode == LOCATION_PERMISSION_REQUEST) {
            if (grantResults.length > 0 && grantResults[0] == PackageManager.PERMISSION_GRANTED) {
                getCurrentLocation();
            }
        }
    }

    private void getCurrentLocation() {
        if (ActivityCompat.checkSelfPermission(this, Manifest.permission.ACCESS_FINE_LOCATION)
                != PackageManager.PERMISSION_GRANTED) {
            return;
        }

        fusedLocationClient.getLastLocation()
                .addOnSuccessListener(this, location -> {
                    if (location != null) {
                        currentLat = location.getLatitude();
                        currentLon = location.getLongitude();
                        Toast.makeText(this, "Location updated", Toast.LENGTH_SHORT).show();
                    }
                });
    }

    private void selectCurrentLocation() {
        org.osmdroid.util.GeoPoint location = new org.osmdroid.util.GeoPoint(currentLat, currentLon);
        saveToRecentSearches("Current Location");
        navigateToMap(location, "Current Location");
    }

    private void searchPlaces(String query) {
        progressBar.setVisibility(View.VISIBLE);
        recyclerViewResults.setVisibility(View.GONE);
        noResultsView.setVisibility(View.GONE);
        recentSearchesView.setVisibility(View.GONE);

        String url = String.format("https://nominatim.openstreetmap.org/search?q=%s&format=json&limit=10&addressdetails=1",
                query.replace(" ", "%20"));

        OkHttpClient client = new OkHttpClient();
        Request request = new Request.Builder()
                .url(url)
                .addHeader("User-Agent", "SafeRouteApp/1.0")
                .build();

        client.newCall(request).enqueue(new Callback() {
            @Override
            public void onFailure(Call call, IOException e) {
                runOnUiThread(() -> {
                    progressBar.setVisibility(View.GONE);
                    showNoResults();
                    Toast.makeText(DestinationSearchActivity.this,
                            "Search failed. Check your connection.", Toast.LENGTH_SHORT).show();
                });
            }

            @Override
            public void onResponse(Call call, Response response) throws IOException {
                if (response.isSuccessful()) {
                    String jsonData = response.body().string();
                    JsonArray results = new Gson().fromJson(jsonData, JsonArray.class);

                    runOnUiThread(() -> {
                        progressBar.setVisibility(View.GONE);

                        if (results.size() > 0) {
                            List<SearchResult> searchResults = new ArrayList<>();

                            for (int i = 0; i < results.size(); i++) {
                                JsonObject result = results.get(i).getAsJsonObject();
                                String displayName = result.get("display_name").getAsString();
                                double lat = result.get("lat").getAsDouble();
                                double lon = result.get("lon").getAsDouble();

                                // Extract address components for better display
                                String primaryText = getPrimaryText(displayName);
                                String secondaryText = getSecondaryText(displayName);

                                searchResults.add(new SearchResult(
                                        new org.osmdroid.util.GeoPoint(lat, lon),
                                        primaryText,
                                        secondaryText,
                                        displayName
                                ));
                            }

                            adapter.setResults(searchResults);
                            recyclerViewResults.setVisibility(View.VISIBLE);
                            noResultsView.setVisibility(View.GONE);
                            recentSearchesView.setVisibility(View.GONE);
                        } else {
                            showNoResults();
                        }
                    });
                } else {
                    runOnUiThread(() -> {
                        progressBar.setVisibility(View.GONE);
                        showNoResults();
                    });
                }
            }
        });
    }

    private String getPrimaryText(String fullAddress) {
        // Extract first part of address (usually the most specific part)
        String[] parts = fullAddress.split(",");
        if (parts.length > 0) {
            return parts[0].trim();
        }
        return fullAddress;
    }

    private String getSecondaryText(String fullAddress) {
        // Extract remaining parts for context
        String[] parts = fullAddress.split(",");
        if (parts.length > 1) {
            StringBuilder secondary = new StringBuilder();
            for (int i = 1; i < Math.min(parts.length, 3); i++) {
                if (secondary.length() > 0) secondary.append(", ");
                secondary.append(parts[i].trim());
            }
            return secondary.toString();
        }
        return "";
    }

    private void showRecentSearches() {
        recyclerViewResults.setVisibility(View.GONE);
        noResultsView.setVisibility(View.GONE);
        recentSearchesView.setVisibility(View.VISIBLE);
    }

    private void showNoResults() {
        recyclerViewResults.setVisibility(View.GONE);
        noResultsView.setVisibility(View.VISIBLE);
        recentSearchesView.setVisibility(View.GONE);
    }

    private void loadRecentSearches() {
        // Load and display recent searches
        Set<String> recentSet = prefs.getStringSet(RECENT_SEARCHES_KEY, new HashSet<>());
        // You can display these in the recentSearchesView
    }

    private void saveToRecentSearches(String search) {
        Set<String> recentSet = new HashSet<>(prefs.getStringSet(RECENT_SEARCHES_KEY, new HashSet<>()));
        recentSet.add(search);

        // Keep only last 10 searches
        if (recentSet.size() > 10) {
            List<String> list = new ArrayList<>(recentSet);
            recentSet = new HashSet<>(list.subList(list.size() - 10, list.size()));
        }

        prefs.edit().putStringSet(RECENT_SEARCHES_KEY, recentSet).apply();
    }

    private void navigateToMap(org.osmdroid.util.GeoPoint location, String displayName) {
        Intent intent = new Intent(this, NavigationMapActivity.class);
        intent.putExtra("destination_lat", location.getLatitude());
        intent.putExtra("destination_lon", location.getLongitude());
        intent.putExtra("destination_name", displayName);
        startActivity(intent);
        finish();
    }

    // Search Result class
    private static class SearchResult {
        org.osmdroid.util.GeoPoint location;
        String primaryText;
        String secondaryText;
        String fullAddress;

        SearchResult(org.osmdroid.util.GeoPoint location, String primaryText,
                     String secondaryText, String fullAddress) {
            this.location = location;
            this.primaryText = primaryText;
            this.secondaryText = secondaryText;
            this.fullAddress = fullAddress;
        }
    }

    // RecyclerView Adapter
    private class SearchAdapter extends RecyclerView.Adapter<SearchAdapter.ViewHolder> {

        private List<SearchResult> results = new ArrayList<>();
        private OnItemClickListener listener;

        interface OnItemClickListener {
            void onItemClick(org.osmdroid.util.GeoPoint location, String displayName);
        }

        void setOnItemClickListener(OnItemClickListener listener) {
            this.listener = listener;
        }

        void setResults(List<SearchResult> results) {
            this.results = results;
            notifyDataSetChanged();
        }

        @NonNull
        @Override
        public ViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
            View view = LayoutInflater.from(parent.getContext())
                    .inflate(R.layout.layout_item_search_result, parent, false);
            return new ViewHolder(view);
        }

        @Override
        public void onBindViewHolder(@NonNull ViewHolder holder, int position) {
            SearchResult result = results.get(position);
            holder.tvPrimary.setText(result.primaryText);
            holder.tvSecondary.setText(result.secondaryText);

            holder.itemView.setOnClickListener(v -> {
                if (listener != null) {
                    listener.onItemClick(result.location, result.fullAddress);
                }
            });
        }

        @Override
        public int getItemCount() {
            return results.size();
        }

        class ViewHolder extends RecyclerView.ViewHolder {
            TextView tvPrimary, tvSecondary;

            ViewHolder(@NonNull View itemView) {
                super(itemView);
                tvPrimary = itemView.findViewById(R.id.tvPrimary);
                tvSecondary = itemView.findViewById(R.id.tvSecondary);
            }
        }
    }
}