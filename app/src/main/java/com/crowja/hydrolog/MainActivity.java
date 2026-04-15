package com.crowja.hydrolog;

import android.content.Context;
import android.content.Intent;
import android.content.SharedPreferences;
import android.os.Bundle;
import android.view.Menu;
import android.view.MenuItem;

import androidx.annotation.NonNull;
import androidx.appcompat.app.AppCompatActivity;

import com.crowja.hydrolog.databinding.ActivityMainBinding;
import com.google.android.gms.ads.AdRequest;
import com.google.android.gms.ads.MobileAds;
import com.google.android.gms.ads.RequestConfiguration;

import java.text.SimpleDateFormat;
import java.util.Collections;
import java.util.Date;
import java.util.Locale;

/**
 * HydroLog — count glasses of water per day.
 * State keyed by local date so it auto-resets at midnight.
 */
public class MainActivity extends AppCompatActivity {

    private static final int GLASS_ML = 250;
    private static final int TARGET_GLASSES = 8;

    private ActivityMainBinding binding;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        binding = ActivityMainBinding.inflate(getLayoutInflater());
        setContentView(binding.getRoot());
        setSupportActionBar(binding.toolbar);

        MobileAds.setRequestConfiguration(
                new RequestConfiguration.Builder()
                        .setTestDeviceIds(Collections.singletonList(AdRequest.DEVICE_ID_EMULATOR))
                        .build());
        MobileAds.initialize(this, s -> {});
        binding.adView.loadAd(new AdRequest.Builder().build());

        binding.btnDrink.setOnClickListener(v -> { setCount(getCount() + 1); render(); });
        binding.btnReset.setOnClickListener(v -> { setCount(0); render(); });
        render();
    }

    @Override
    public boolean onCreateOptionsMenu(Menu menu) {
        getMenuInflater().inflate(R.menu.menu_main, menu);
        return true;
    }

    @Override
    public boolean onOptionsItemSelected(@NonNull MenuItem item) {
        if (item.getItemId() == R.id.action_privacy) {
            startActivity(new Intent(this, PrivacyActivity.class));
            return true;
        }
        return super.onOptionsItemSelected(item);
    }

    private String todayKey() {
        return "count_" + new SimpleDateFormat("yyyyMMdd", Locale.US).format(new Date());
    }

    private SharedPreferences prefs() {
        return getSharedPreferences("hydrolog", Context.MODE_PRIVATE);
    }

    private int getCount() { return prefs().getInt(todayKey(), 0); }
    private void setCount(int v) { prefs().edit().putInt(todayKey(), v).apply(); }

    private void render() {
        int c = getCount();
        binding.tvCount.setText(getString(R.string.count_fmt, c, TARGET_GLASSES));
        binding.tvMl.setText(getString(R.string.ml_fmt, c * GLASS_ML));
        binding.progress.setMax(TARGET_GLASSES);
        binding.progress.setProgress(Math.min(c, TARGET_GLASSES));
        binding.tvStatus.setText(c >= TARGET_GLASSES
                ? R.string.status_done
                : R.string.status_go);
    }
}
