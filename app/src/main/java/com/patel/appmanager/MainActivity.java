package com.patel.appmanager;

import android.app.Activity;
import android.app.AlertDialog;
import android.content.Intent;
import android.content.pm.ApplicationInfo;
import android.content.pm.PackageManager;
import android.graphics.Color;
import android.graphics.Typeface;
import android.graphics.drawable.GradientDrawable;
import android.net.Uri;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.provider.Settings;
import android.text.Editable;
import android.text.TextWatcher;
import android.view.Gravity;
import android.view.View;
import android.view.ViewGroup;
import android.widget.Button;
import android.widget.EditText;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;
import java.util.ArrayList;
import java.util.Collections;
import java.util.Comparator;
import java.util.List;
import java.util.Locale;

public class MainActivity extends Activity {
    private final List<ApplicationInfo> apps = new ArrayList<>();
    private LinearLayout appList;
    private TextView countLabel;
    private EditText searchBox;
    private int filterMode = 0;
    private boolean loadingApps = false;
    private final Handler mainHandler = new Handler(Looper.getMainLooper());
    private static final int UNINSTALL_REQUEST = 42;
    private int background = Color.rgb(14, 18, 30);
    private int surface = Color.rgb(27, 34, 51);
    private int accent = Color.rgb(92, 135, 255);

    @Override public void onCreate(Bundle state) {
        super.onCreate(state);
        getWindow().setStatusBarColor(background);
        getWindow().setNavigationBarColor(background);
        getWindow().getDecorView().setSystemUiVisibility(0);
        buildScreen();
        appList.post(this::loadApps);
    }

    private void buildScreen() {
        LinearLayout root = new LinearLayout(this);
        root.setOrientation(LinearLayout.VERTICAL);
        root.setPadding(dp(20), dp(18), dp(20), dp(8));
        root.setBackgroundColor(background);

        TextView title = new TextView(this);
        title.setText("App Manager"); title.setTextColor(Color.WHITE);
        title.setTextSize(28); title.setTypeface(null, Typeface.BOLD);
        root.addView(title);

        TextView subtitle = new TextView(this);
        subtitle.setText("Your installed apps, all in one place");
        subtitle.setTextColor(Color.LTGRAY); subtitle.setTextSize(14);
        LinearLayout.LayoutParams subParams = new LinearLayout.LayoutParams(-1, -2);
        subParams.topMargin = dp(4); subParams.bottomMargin = dp(18);
        root.addView(subtitle, subParams);

        searchBox = new EditText(this);
        searchBox.setSingleLine(true); searchBox.setTextSize(15);
        searchBox.setHint("Search apps"); searchBox.setHintTextColor(Color.GRAY);
        searchBox.setTextColor(Color.WHITE); searchBox.setPadding(dp(14), 0, dp(14), 0);
        searchBox.setBackground(roundRect(surface, 14));
        root.addView(searchBox, new LinearLayout.LayoutParams(-1, dp(50)));

        LinearLayout filters = new LinearLayout(this);
        filters.setGravity(Gravity.CENTER_VERTICAL);
        filters.setPadding(0, dp(15), 0, dp(12));
        countLabel = new TextView(this);
        countLabel.setTextColor(Color.LTGRAY); countLabel.setTextSize(13);
        filters.addView(countLabel, new LinearLayout.LayoutParams(0, -2, 1));
        Button filter = new Button(this);
        filter.setText("All apps ▾"); filter.setTextSize(12);
        filter.setTextColor(Color.WHITE); filter.setAllCaps(false);
        filter.setBackground(roundRect(surface, 18));
        filter.setOnClickListener(v -> {
            String[] choices = {"All apps", "User apps", "System apps"};
            new AlertDialog.Builder(this).setTitle("Show apps")
                .setItems(choices, (d, which) -> {
                    filterMode = which;
                    filter.setText(choices[which] + " ▾");
                    renderApps();
                }).show();
        });
        filters.addView(filter);
        root.addView(filters);

        ScrollView scroll = new ScrollView(this);
        scroll.setFillViewport(true);
        appList = new LinearLayout(this); appList.setOrientation(LinearLayout.VERTICAL);
        scroll.addView(appList);
        root.addView(scroll, new LinearLayout.LayoutParams(-1, 0, 1));
        setContentView(root);

        searchBox.addTextChangedListener(new TextWatcher() {
            public void beforeTextChanged(CharSequence s, int st, int c, int a) {}
            public void onTextChanged(CharSequence s, int st, int before, int count) { renderApps(); }
            public void afterTextChanged(Editable e) {}
        });
    }

    private void loadApps() {
        if (loadingApps || isFinishing()) return;
        loadingApps = true;
        countLabel.setText("Loading apps...");
        new Thread(() -> {
            try {
                PackageManager pm = getPackageManager();
                List<ApplicationInfo> found = pm.getInstalledApplications(0);
                Collections.sort(found, Comparator.comparing(
                    a -> pm.getApplicationLabel(a).toString().toLowerCase(Locale.ROOT)
                ));
                mainHandler.post(() -> {
                    apps.clear();
                    apps.addAll(found);
                    loadingApps = false;
                    renderApps();
                });
            } catch (Exception error) {
                mainHandler.post(() -> {
                    loadingApps = false;
                    showLoadError(error);
                });
            }
        }, "AppManager-loader").start();
    }

    private void showLoadError(Exception error) {
        if (appList == null) return;
        appList.removeAllViews();
        TextView message = new TextView(this);
        message.setText("Unable to load installed apps.\\n\\n" +
            error.getClass().getSimpleName() + ": " + String.valueOf(error.getMessage()));
        message.setTextColor(Color.WHITE);
        message.setTextSize(15);
        message.setPadding(dp(12), dp(24), dp(12), dp(24));
        appList.addView(message);
    }

    private void renderApps() {
        if (appList == null) return;
        appList.removeAllViews();
        String query = searchBox.getText().toString().trim().toLowerCase(Locale.ROOT);
        int shown = 0;
        PackageManager pm = getPackageManager();
        for (ApplicationInfo info : apps) {
            boolean system = (info.flags & ApplicationInfo.FLAG_SYSTEM) != 0;
            if (filterMode == 1 && system) continue;
            if (filterMode == 2 && !system) continue;
            String name = pm.getApplicationLabel(info).toString();
            if (!name.toLowerCase(Locale.ROOT).contains(query) && !info.packageName.toLowerCase(Locale.ROOT).contains(query)) continue;
            appList.addView(makeAppRow(info, name, system));
            shown++;
        }
        countLabel.setText(shown + " apps");
        if (shown == 0) {
            TextView empty = new TextView(this); empty.setText("No apps found");
            empty.setTextColor(Color.LTGRAY); empty.setGravity(Gravity.CENTER);
            empty.setPadding(0, dp(40), 0, dp(40)); appList.addView(empty);
        }
    }

    private View makeAppRow(ApplicationInfo info, String name, boolean system) {
        LinearLayout card = new LinearLayout(this);
        card.setGravity(Gravity.CENTER_VERTICAL); card.setPadding(dp(12), dp(10), dp(10), dp(10));
        card.setBackground(roundRect(surface, 16));
        LinearLayout.LayoutParams cp = new LinearLayout.LayoutParams(-1, -2);
        cp.bottomMargin = dp(9); card.setLayoutParams(cp);

        ImageView icon = new ImageView(this);
        try { icon.setImageDrawable(getPackageManager().getApplicationIcon(info)); }
        catch (Exception ignored) { icon.setImageResource(android.R.drawable.sym_def_app_icon); }
        card.addView(icon, new LinearLayout.LayoutParams(dp(42), dp(42)));

        LinearLayout labels = new LinearLayout(this); labels.setOrientation(LinearLayout.VERTICAL);
        labels.setPadding(dp(11), 0, dp(6), 0);
        TextView appName = new TextView(this); appName.setText(name);
        appName.setTextColor(Color.WHITE); appName.setTextSize(15); appName.setTypeface(null, Typeface.BOLD);
        TextView detail = new TextView(this); detail.setText(system ? "System app" : "Installed app");
        detail.setTextColor(Color.LTGRAY); detail.setTextSize(11);
        labels.addView(appName); labels.addView(detail);
        card.addView(labels, new LinearLayout.LayoutParams(0, -2, 1));

        Button action = new Button(this); action.setAllCaps(false); action.setTextSize(11);
        action.setText(system ? "Manage" : "Uninstall"); action.setTextColor(Color.WHITE);
        action.setBackground(roundRect(system ? Color.rgb(67, 78, 101) : accent, 12));
        card.addView(action, new LinearLayout.LayoutParams(-2, dp(42)));
        action.setOnClickListener(v -> {
            if (system) openAppSettings(info.packageName);
            else confirmUninstall(name, info.packageName);
        });
        card.setOnClickListener(v -> openAppSettings(info.packageName));
        return card;
    }

    private void confirmUninstall(String name, String packageName) {
        new AlertDialog.Builder(this).setTitle("Uninstall " + name + "?")
            .setMessage("Android will ask you to confirm the uninstall.")
            .setNegativeButton("Cancel", null)
            .setPositiveButton("Continue", (d, w) -> {
                try {
                    Intent intent = new Intent(Intent.ACTION_UNINSTALL_PACKAGE,
                        Uri.parse("package:" + packageName));
                    intent.putExtra(Intent.EXTRA_RETURN_RESULT, true);
                    startActivityForResult(intent, UNINSTALL_REQUEST);
                } catch (Exception e) {
                    openAppSettings(packageName);
                }
            }).show();
    }

    private void openAppSettings(String packageName) {
        try { startActivity(new Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS, Uri.parse("package:" + packageName))); }
        catch (Exception ignored) {}
    }

    private GradientDrawable roundRect(int color, int radius) {
        GradientDrawable d = new GradientDrawable(); d.setColor(color); d.setCornerRadius(dp(radius)); return d;
    }
    private int dp(int value) { return (int)(value * getResources().getDisplayMetrics().density + 0.5f); }

    @Override protected void onResume() {
        super.onResume();
        if (appList != null && apps.isEmpty() && !loadingApps) {
            appList.post(this::loadApps);
        }
    }

    @Override protected void onActivityResult(int requestCode, int resultCode, Intent data) {
        super.onActivityResult(requestCode, resultCode, data);
        if (requestCode == UNINSTALL_REQUEST) {
            apps.clear();
            renderApps();
            loadApps();
        }
    }
}
