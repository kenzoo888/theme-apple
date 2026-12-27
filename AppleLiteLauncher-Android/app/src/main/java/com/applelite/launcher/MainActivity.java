package com.applelite.launcher;

import android.app.Activity;
import android.content.BroadcastReceiver;
import android.content.Context;
import android.content.Intent;
import android.content.IntentFilter;
import android.content.pm.PackageManager;
import android.content.pm.ResolveInfo;
import android.graphics.Color;
import android.graphics.drawable.Drawable;
import android.net.Uri;
import android.os.BatteryManager;
import android.os.Build;
import android.os.Bundle;
import android.provider.AlarmClock;
import android.provider.Settings;
import android.text.Editable;
import android.text.TextWatcher;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.BaseAdapter;
import android.widget.EditText;
import android.widget.FrameLayout;
import android.widget.GridView;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.ProgressBar;
import android.widget.TextView;
import android.widget.Toast;

import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Collections;
import java.util.Date;
import java.util.List;
import java.util.Locale;

public class MainActivity extends Activity {

    private static class AppEntry {
        final String label;
        final String packageName;
        final Drawable icon;

        AppEntry(String label, String packageName, Drawable icon) {
            this.label = label;
            this.packageName = packageName;
            this.icon = icon;
        }
    }

    private final List<AppEntry> allApps = new ArrayList<>();
    private final List<AppEntry> filteredApps = new ArrayList<>();
    private AppGridAdapter adapter;

    private TextView pillTimeText;
    private TextView pillBatteryText;
    private TextView widgetBatteryPercent;
    private ProgressBar widgetBatteryBar;
    private FrameLayout controlCenterOverlay;
    private LinearLayout iosDock;
    private EditText searchInput;

    private final BroadcastReceiver statusReceiver = new BroadcastReceiver() {
        @Override
        public void onReceive(Context context, Intent intent) {
            if (intent == null) return;
            String action = intent.getAction();
            if (Intent.ACTION_BATTERY_CHANGED.equals(action)) {
                updateBattery(intent);
            } else if (Intent.ACTION_TIME_TICK.equals(action)) {
                updateClockPill();
            }
        }
    };

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_main);

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.LOLLIPOP) {
            getWindow().setStatusBarColor(Color.TRANSPARENT);
            getWindow().setNavigationBarColor(Color.TRANSPARENT);
        }

        pillTimeText = findViewById(R.id.pillTimeText);
        pillBatteryText = findViewById(R.id.pillBatteryText);
        widgetBatteryPercent = findViewById(R.id.widgetBatteryPercent);
        widgetBatteryBar = findViewById(R.id.widgetBatteryBar);
        controlCenterOverlay = findViewById(R.id.controlCenterOverlay);
        iosDock = findViewById(R.id.iosDock);
        searchInput = findViewById(R.id.searchInput);
        GridView appsGrid = findViewById(R.id.appsGrid);

        adapter = new AppGridAdapter();
        appsGrid.setAdapter(adapter);

        appsGrid.setOnItemClickListener((parent, view, position, id) -> {
            if (position >= 0 && position < filteredApps.size()) {
                launchPackage(filteredApps.get(position).packageName);
            }
        });

        appsGrid.setOnItemLongClickListener((parent, view, position, id) -> {
            if (position >= 0 && position < filteredApps.size()) {
                openAppInfo(filteredApps.get(position).packageName);
                return true;
            }
            return false;
        });

        setupSearch();
        setupControlCenter();
        setupWidgets();

        loadAppsAsync();
        updateClockPill();
    }

    @Override
    protected void onResume() {
        super.onResume();
        IntentFilter filter = new IntentFilter();
        filter.addAction(Intent.ACTION_BATTERY_CHANGED);
        filter.addAction(Intent.ACTION_TIME_TICK);
        Intent sticky = registerReceiver(statusReceiver, filter);
        if (sticky != null) {
            updateBattery(sticky);
        }
        updateClockPill();
    }

    @Override
    protected void onPause() {
        super.onPause();
        try {
            unregisterReceiver(statusReceiver);
        } catch (IllegalArgumentException ignored) {
        }
    }

    @Override
    public void onBackPressed() {
        if (controlCenterOverlay.getVisibility() == View.VISIBLE) {
            controlCenterOverlay.setVisibility(View.GONE);
        } else if (searchInput.getText().length() > 0) {
            searchInput.setText("");
        }
        // Do nothing else — home launchers stay on the home screen
    }

    private void updateClockPill() {
        SimpleDateFormat sdf = new SimpleDateFormat("HH:mm", Locale.getDefault());
        pillTimeText.setText(sdf.format(new Date()));
    }

    private void updateBattery(Intent intent) {
        int level = intent.getIntExtra(BatteryManager.EXTRA_LEVEL, -1);
        int scale = intent.getIntExtra(BatteryManager.EXTRA_SCALE, 100);
        int status = intent.getIntExtra(BatteryManager.EXTRA_STATUS, -1);
        boolean charging = status == BatteryManager.BATTERY_STATUS_CHARGING
                || status == BatteryManager.BATTERY_STATUS_FULL;

        if (level >= 0 && scale > 0) {
            int pct = (int) ((level * 100f) / scale);
            String label = pct + "%" + (charging ? " ⚡" : "");
            pillBatteryText.setText(label);
            widgetBatteryPercent.setText(label);
            widgetBatteryBar.setProgress(pct);
        }
    }

    private void setupSearch() {
        searchInput.addTextChangedListener(new TextWatcher() {
            @Override
            public void beforeTextChanged(CharSequence s, int start, int count, int after) { }

            @Override
            public void onTextChanged(CharSequence s, int start, int before, int count) {
                filterApps(s == null ? "" : s.toString());
            }

            @Override
            public void afterTextChanged(Editable s) { }
        });
    }

    private void filterApps(String query) {
        filteredApps.clear();
        String q = query.trim().toLowerCase(Locale.getDefault());
        for (AppEntry entry : allApps) {
            if (q.isEmpty() || entry.label.toLowerCase(Locale.getDefault()).contains(q)) {
                filteredApps.add(entry);
            }
        }
        adapter.notifyDataSetChanged();
    }

    private void setupWidgets() {
        findViewById(R.id.clockWidget).setOnClickListener(v -> {
            Intent alarm = new Intent(AlarmClock.ACTION_SHOW_ALARMS);
            safeStart(alarm);
        });

        findViewById(R.id.batteryWidget).setOnClickListener(v ->
                controlCenterOverlay.setVisibility(View.VISIBLE)
        );
    }

    private void setupControlCenter() {
        findViewById(R.id.dynamicPill).setOnClickListener(v -> {
            if (controlCenterOverlay.getVisibility() == View.VISIBLE) {
                controlCenterOverlay.setVisibility(View.GONE);
            } else {
                controlCenterOverlay.setVisibility(View.VISIBLE);
            }
        });

        controlCenterOverlay.setOnClickListener(v -> controlCenterOverlay.setVisibility(View.GONE));
        findViewById(R.id.btnCloseControl).setOnClickListener(v -> controlCenterOverlay.setVisibility(View.GONE));

        findViewById(R.id.tileWifi).setOnClickListener(v -> safeStart(new Intent(Settings.ACTION_WIFI_SETTINGS)));
        findViewById(R.id.tileBluetooth).setOnClickListener(v -> safeStart(new Intent(Settings.ACTION_BLUETOOTH_SETTINGS)));
        findViewById(R.id.tileDisplay).setOnClickListener(v -> safeStart(new Intent(Settings.ACTION_DISPLAY_SETTINGS)));
        findViewById(R.id.tileSound).setOnClickListener(v -> safeStart(new Intent(Settings.ACTION_SOUND_SETTINGS)));
        findViewById(R.id.tileWallpaper).setOnClickListener(v -> {
            Intent wallpaper = new Intent(Intent.ACTION_SET_WALLPAPER);
            safeStart(Intent.createChooser(wallpaper, "Pilih Wallpaper Ala iPhone"));
        });
        findViewById(R.id.tileSettings).setOnClickListener(v -> safeStart(new Intent(Settings.ACTION_SETTINGS)));
    }

    private void loadAppsAsync() {
        new Thread(() -> {
            PackageManager pm = getPackageManager();
            Intent mainIntent = new Intent(Intent.ACTION_MAIN, null);
            mainIntent.addCategory(Intent.CATEGORY_LAUNCHER);

            List<ResolveInfo> resolved = pm.queryIntentActivities(mainIntent, 0);
            List<AppEntry> temp = new ArrayList<>();
            String selfPkg = getPackageName();

            for (ResolveInfo ri : resolved) {
                String pkg = ri.activityInfo.packageName;
                if (selfPkg.equals(pkg)) continue;
                String label = ri.loadLabel(pm).toString();
                Drawable icon = ri.loadIcon(pm);
                temp.add(new AppEntry(label, pkg, icon));
            }

            Collections.sort(temp, (a, b) -> a.label.compareToIgnoreCase(b.label));

            runOnUiThread(() -> {
                allApps.clear();
                allApps.addAll(temp);
                filterApps(searchInput.getText().toString());
                populateDock();
            });
        }).start();
    }

    private void populateDock() {
        iosDock.removeAllViews();
        // Prioritize Phone, Messages/WhatsApp, Browser/Chrome, Camera
        String[] preferredKeywords = new String[]{
                "dialer", "telecom", "phone",
                "whatsapp", "mms", "messaging", "messages",
                "chrome", "browser", "safari",
                "camera"
        };

        List<AppEntry> dockItems = new ArrayList<>();
        for (String kw : preferredKeywords) {
            if (dockItems.size() >= 4) break;
            for (AppEntry app : allApps) {
                String p = app.packageName.toLowerCase(Locale.getDefault());
                String l = app.label.toLowerCase(Locale.getDefault());
                if ((p.contains(kw) || l.contains(kw)) && !dockItems.contains(app)) {
                    dockItems.add(app);
                    break;
                }
            }
        }

        // Fill remaining dock slots if needed
        for (AppEntry app : allApps) {
            if (dockItems.size() >= 4) break;
            if (!dockItems.contains(app)) {
                dockItems.add(app);
            }
        }

        int sizePx = dpToPx(56);
        int padPx = dpToPx(4);
        for (AppEntry app : dockItems) {
            ImageView iconView = new ImageView(this);
            LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(0, sizePx, 1f);
            lp.setMargins(dpToPx(6), 0, dpToPx(6), 0);
            iconView.setLayoutParams(lp);
            iconView.setBackgroundResource(R.drawable.bg_icon_squircle);
            iconView.setClipToOutline(true);
            iconView.setPadding(padPx, padPx, padPx, padPx);
            iconView.setScaleType(ImageView.ScaleType.FIT_CENTER);
            iconView.setImageDrawable(app.icon);
            iconView.setContentDescription(app.label);
            iconView.setOnClickListener(v -> launchPackage(app.packageName));
            iosDock.addView(iconView);
        }
    }

    private void launchPackage(String packageName) {
        Intent launch = getPackageManager().getLaunchIntentForPackage(packageName);
        if (launch != null) {
            safeStart(launch);
        } else {
            Toast.makeText(this, "Tidak dapat membuka aplikasi", Toast.LENGTH_SHORT).show();
        }
    }

    private void openAppInfo(String packageName) {
        Intent info = new Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS);
        info.setData(Uri.parse("package:" + packageName));
        safeStart(info);
    }

    private void safeStart(Intent intent) {
        try {
            startActivity(intent);
        } catch (Exception e) {
            Toast.makeText(this, "Fitur tidak tersedia di perangkat ini", Toast.LENGTH_SHORT).show();
        }
    }

    private int dpToPx(int dp) {
        return Math.round(dp * getResources().getDisplayMetrics().density);
    }

    private class AppGridAdapter extends BaseAdapter {
        private final LayoutInflater inflater = LayoutInflater.from(MainActivity.this);

        @Override
        public int getCount() {
            return filteredApps.size();
        }

        @Override
        public Object getItem(int position) {
            return filteredApps.get(position);
        }

        @Override
        public long getItemId(int position) {
            return position;
        }

        @Override
        public View getView(int position, View convertView, ViewGroup parent) {
            ViewHolder vh;
            if (convertView == null) {
                convertView = inflater.inflate(R.layout.item_app, parent, false);
                vh = new ViewHolder();
                vh.icon = convertView.findViewById(R.id.appIcon);
                vh.label = convertView.findViewById(R.id.appLabel);
                convertView.setTag(vh);
            } else {
                vh = (ViewHolder) convertView.getTag();
            }

            AppEntry item = filteredApps.get(position);
            vh.icon.setImageDrawable(item.icon);
            vh.label.setText(item.label);
            return convertView;
        }
    }

    private static class ViewHolder {
        ImageView icon;
        TextView label;
    }
}
