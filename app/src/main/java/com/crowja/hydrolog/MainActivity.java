package com.crowja.hydrolog;

import android.content.Context;
import android.content.Intent;
import android.content.SharedPreferences;
import android.os.Bundle;
import android.text.Editable;
import android.text.TextWatcher;
import android.util.TypedValue;
import android.view.Gravity;
import android.view.Menu;
import android.view.MenuItem;
import android.view.View;
import android.widget.LinearLayout;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.appcompat.app.AppCompatActivity;
import androidx.core.content.ContextCompat;

import com.crowja.hydrolog.databinding.ActivityMainBinding;
import com.google.android.gms.ads.AdRequest;
import com.google.android.gms.ads.MobileAds;
import com.google.android.gms.ads.RequestConfiguration;

import java.text.SimpleDateFormat;
import java.util.Calendar;
import java.util.Collections;
import java.util.Date;
import java.util.Locale;

/**
 * HydroLog — hydration tracker.
 * Feature additions:
 *  - Personalized daily goal based on body weight (30 ml × kg, clamped 1500–4000)
 *  - Quick-add volumes (200/300/500 ml) in addition to glass (+250 ml)
 *  - Streak counter for consecutive days meeting goal (no background work — computed on demand)
 *  - State keyed by local date, resets at midnight automatically.
 */
public class MainActivity extends AppCompatActivity {

    private static final int GLASS_ML = 250;
    private static final int DEFAULT_GOAL = 2000;
    private static final String PREFS = "hydrolog";
    private static final String KEY_WEIGHT = "weight_kg";

    private ActivityMainBinding binding;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        binding = ActivityMainBinding.inflate(getLayoutInflater());
        setContentView(binding.getRoot());
        setSupportActionBar(binding.toolbar);

        MobileAds.setRequestConfiguration(new RequestConfiguration.Builder()
                .setTestDeviceIds(Collections.singletonList(AdRequest.DEVICE_ID_EMULATOR))
                .build());
        MobileAds.initialize(this, s -> {});
        binding.adView.loadAd(new AdRequest.Builder().build());

        float savedWeight = prefs().getFloat(KEY_WEIGHT, 0f);
        if (savedWeight > 0) {
            binding.etWeight.setText(String.format(Locale.getDefault(), "%.0f", savedWeight));
        }
        binding.etWeight.addTextChangedListener(new SimpleWatcher() {
            @Override public void afterTextChanged(Editable s) {
                float w = parse(s.toString());
                prefs().edit().putFloat(KEY_WEIGHT, w).apply();
                render();
            }
        });

        binding.btnDrink.setOnClickListener(v -> addMl(GLASS_ML));
        binding.btn200.setOnClickListener(v -> addMl(200));
        binding.btn300.setOnClickListener(v -> addMl(300));
        binding.btn500.setOnClickListener(v -> addMl(500));
        binding.btnReset.setOnClickListener(v -> { setMl(0); render(); });
        binding.btnCustom.setOnClickListener(v -> {
            String txt = binding.etCustomMl.getText() != null
                    ? binding.etCustomMl.getText().toString().trim() : "";
            int amount = 0;
            try { amount = Integer.parseInt(txt); } catch (NumberFormatException ignored) {}
            if (amount > 0) {
                addMl(amount);
                binding.etCustomMl.setText("");
            }
        });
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

    private void addMl(int amount) {
        setMl(getMl() + amount);
        render();
    }

    private int goalMl() {
        float w = prefs().getFloat(KEY_WEIGHT, 0f);
        if (w <= 0) return DEFAULT_GOAL;
        int g = Math.round(w * 30f);
        return Math.max(1500, Math.min(4000, g));
    }

    private String todayKey() {
        return "ml_" + new SimpleDateFormat("yyyyMMdd", Locale.US).format(new Date());
    }

    private SharedPreferences prefs() {
        return getSharedPreferences(PREFS, Context.MODE_PRIVATE);
    }

    private int getMl() { return prefs().getInt(todayKey(), 0); }
    private void setMl(int v) { prefs().edit().putInt(todayKey(), v).apply(); }

    private int streakDays() {
        int count = 0;
        Calendar cal = Calendar.getInstance();
        SimpleDateFormat fmt = new SimpleDateFormat("yyyyMMdd", Locale.US);
        int goal = goalMl();
        // Skip today — only count fully-completed prior days up to today if today met.
        // Include today if already met.
        if (getMl() >= goal) count++;
        cal.add(Calendar.DAY_OF_YEAR, -1);
        for (int i = 0; i < 365; i++) {
            int ml = prefs().getInt("ml_" + fmt.format(cal.getTime()), 0);
            if (ml >= goal) count++;
            else break;
            cal.add(Calendar.DAY_OF_YEAR, -1);
        }
        return count;
    }

    private void render() {
        int ml = getMl();
        int goal = goalMl();
        int pct = (int) Math.min(100, Math.round(ml * 100.0 / goal));
        binding.progress.setMax(goal);
        binding.progress.setProgress(Math.min(ml, goal));
        binding.tvPct.setText(pct + "%");
        binding.tvMl.setText(getString(R.string.ml_total_fmt, ml, goal));
        binding.tvStatus.setText(ml >= goal ? R.string.status_done : R.string.status_go);
        int streak = streakDays();
        binding.tvStreak.setText(streak > 0
                ? getString(R.string.streak_fmt, streak) : "");
        renderHistory(goal);
    }

    private void renderHistory(int goal) {
        binding.historyList.removeAllViews();
        SimpleDateFormat keyFmt = new SimpleDateFormat("yyyyMMdd", Locale.US);
        SimpleDateFormat dayFmt = new SimpleDateFormat("EEE", Locale.getDefault());

        int maxBarDp = 140;
        float density = getResources().getDisplayMetrics().density;
        int maxBarPx = Math.round(maxBarDp * density);
        int barHeightPx = Math.round(20 * density);
        int rowPaddingPx = Math.round(4 * density);

        int colorMet = ContextCompat.getColor(this, R.color.brand_primary);
        int colorNot = ContextCompat.getColor(this, R.color.divider);
        int colorText = ContextCompat.getColor(this, R.color.text_secondary);

        Calendar cal = Calendar.getInstance();
        for (int i = 6; i >= 0; i--) {
            Calendar day = (Calendar) cal.clone();
            day.add(Calendar.DAY_OF_YEAR, -i);

            int ml = prefs().getInt("ml_" + keyFmt.format(day.getTime()), 0);
            boolean met = ml >= goal;

            LinearLayout row = new LinearLayout(this);
            row.setOrientation(LinearLayout.HORIZONTAL);
            row.setGravity(Gravity.CENTER_VERTICAL);
            row.setPadding(0, rowPaddingPx, 0, rowPaddingPx);

            // Day label
            TextView tvDay = new TextView(this);
            tvDay.setText(dayFmt.format(day.getTime()));
            tvDay.setTextSize(TypedValue.COMPLEX_UNIT_SP, 12);
            tvDay.setTextColor(colorText);
            tvDay.setWidth(Math.round(40 * density));
            row.addView(tvDay);

            // Bar
            View bar = new View(this);
            int barWidth = goal > 0
                    ? Math.max(Math.round(4 * density),
                      (int) (Math.min(1f, (float) ml / goal) * maxBarPx))
                    : 0;
            LinearLayout.LayoutParams barLp = new LinearLayout.LayoutParams(barWidth, barHeightPx);
            barLp.setMarginStart(Math.round(8 * density));
            bar.setLayoutParams(barLp);
            bar.setBackgroundColor(met ? colorMet : colorNot);
            row.addView(bar);

            // ML label
            TextView tvMl = new TextView(this);
            tvMl.setText(ml + " ml");
            tvMl.setTextSize(TypedValue.COMPLEX_UNIT_SP, 11);
            tvMl.setTextColor(colorText);
            tvMl.setPadding(Math.round(8 * density), 0, 0, 0);
            row.addView(tvMl);

            binding.historyList.addView(row);
        }
    }

    private static float parse(String s) {
        try { return Float.parseFloat(s); } catch (NumberFormatException e) { return 0f; }
    }

    private abstract static class SimpleWatcher implements TextWatcher {
        @Override public void beforeTextChanged(CharSequence s, int start, int count, int after) {}
        @Override public void onTextChanged(CharSequence s, int start, int before, int count) {}
    }
}
