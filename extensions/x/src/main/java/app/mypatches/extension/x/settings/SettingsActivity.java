// SPDX-License-Identifier: GPL-3.0-or-later
package app.mypatches.extension.x.settings;

import android.app.Activity;
import android.content.Intent;
import android.content.res.Configuration;
import android.graphics.Color;
import android.graphics.Typeface;
import android.os.Build;
import android.os.Bundle;
import android.util.TypedValue;
import android.view.Gravity;
import android.view.View;
import android.view.ViewGroup;
import android.view.Window;
import android.view.WindowInsetsController;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.Switch;
import android.widget.TextView;

/** Settings screen of My Patches, built in code so it needs no resources in the patched app. */
public final class SettingsActivity extends Activity {
    private boolean dark;
    private int background;
    private int primaryText;
    private int secondaryText;
    private int accent;
    private TextView restartButton;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        dark = (getResources().getConfiguration().uiMode & Configuration.UI_MODE_NIGHT_MASK)
                == Configuration.UI_MODE_NIGHT_YES;
        setTheme(dark ? android.R.style.Theme_DeviceDefault_NoActionBar
                : android.R.style.Theme_DeviceDefault_Light_NoActionBar);
        super.onCreate(savedInstanceState);
        Setting.init(getApplicationContext());

        background = dark ? Color.BLACK : Color.WHITE;
        primaryText = dark ? 0xFFE7E9EA : 0xFF0F1419;
        secondaryText = dark ? 0xFF8B98A5 : 0xFF536471;
        accent = 0xFF1D9BF0;
        styleSystemBars();

        LinearLayout content = new LinearLayout(this);
        content.setOrientation(LinearLayout.VERTICAL);
        content.setPadding(0, 0, 0, dp(24));

        Setting.Group group = null;
        for (Setting setting : Setting.values()) {
            if (!setting.isIncluded()) continue;
            if (setting.group != group) {
                group = setting.group;
                content.addView(sectionTitle(group.title));
            }
            content.addView(switchRow(setting));
        }
        if (group == null) {
            TextView empty = text("No patches with settings are included.", 15, secondaryText);
            empty.setPadding(dp(16), dp(24), dp(16), dp(24));
            content.addView(empty);
        }

        ScrollView scroll = new ScrollView(this);
        scroll.addView(content);

        restartButton = text("Restart X to apply", 16, Color.WHITE);
        restartButton.setTypeface(Typeface.DEFAULT_BOLD);
        restartButton.setGravity(Gravity.CENTER);
        restartButton.setBackgroundColor(accent);
        restartButton.setMinHeight(dp(56));
        restartButton.setVisibility(View.GONE);
        restartButton.setOnClickListener(view -> restart());

        LinearLayout root = new LinearLayout(this);
        root.setOrientation(LinearLayout.VERTICAL);
        root.setBackgroundColor(background);
        root.setFitsSystemWindows(true);
        root.addView(header());
        root.addView(scroll, new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, 0, 1));
        root.addView(restartButton, matchWidth());
        setContentView(root);
    }

    private View header() {
        TextView back = text("\u2190", 24, primaryText);
        back.setGravity(Gravity.CENTER);
        back.setContentDescription("Back");
        back.setBackgroundResource(themeResource(android.R.attr.selectableItemBackgroundBorderless));
        back.setOnClickListener(view -> finish());

        TextView title = text("My Patches", 20, primaryText);
        title.setTypeface(Typeface.DEFAULT_BOLD);
        title.setPadding(dp(8), 0, 0, 0);

        LinearLayout header = new LinearLayout(this);
        header.setGravity(Gravity.CENTER_VERTICAL);
        header.setPadding(dp(4), dp(4), dp(16), dp(4));
        header.addView(back, new LinearLayout.LayoutParams(dp(48), dp(48)));
        header.addView(title);
        return header;
    }

    private View sectionTitle(String title) {
        TextView view = text(title, 14, accent);
        view.setTypeface(Typeface.DEFAULT_BOLD);
        view.setPadding(dp(16), dp(20), dp(16), dp(4));
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) view.setAccessibilityHeading(true);
        return view;
    }

    private View switchRow(Setting setting) {
        TextView title = text(setting.title, 16, primaryText);
        TextView summary = text(setting.summary, 14, secondaryText);
        summary.setPadding(0, dp(2), 0, 0);

        LinearLayout labels = new LinearLayout(this);
        labels.setOrientation(LinearLayout.VERTICAL);
        labels.addView(title);
        labels.addView(summary);

        Switch toggle = new Switch(this);
        toggle.setChecked(setting.get());
        toggle.setContentDescription(setting.title);
        toggle.setPadding(dp(16), 0, 0, 0);
        toggle.setOnCheckedChangeListener((button, checked) -> {
            setting.set(checked);
            if (setting.needsRestart) restartButton.setVisibility(View.VISIBLE);
        });

        LinearLayout row = new LinearLayout(this);
        row.setGravity(Gravity.CENTER_VERTICAL);
        row.setMinimumHeight(dp(64));
        row.setPadding(dp(16), dp(12), dp(16), dp(12));
        row.setBackgroundResource(themeResource(android.R.attr.selectableItemBackground));
        row.setOnClickListener(view -> toggle.toggle());
        row.addView(labels, new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1));
        row.addView(toggle);
        return row;
    }

    private void restart() {
        Intent launch = getPackageManager().getLaunchIntentForPackage(getPackageName());
        if (launch == null || launch.getComponent() == null) return;
        startActivity(Intent.makeRestartActivityTask(launch.getComponent()));
        Setting.flush();
        Runtime.getRuntime().exit(0);
    }

    private void styleSystemBars() {
        Window window = getWindow();
        window.setStatusBarColor(background);
        window.setNavigationBarColor(background);
        window.getDecorView().setBackgroundColor(background);
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
            WindowInsetsController controller = window.getInsetsController();
            int light = WindowInsetsController.APPEARANCE_LIGHT_STATUS_BARS
                    | WindowInsetsController.APPEARANCE_LIGHT_NAVIGATION_BARS;
            if (controller != null) controller.setSystemBarsAppearance(dark ? 0 : light, light);
        } else if (!dark) {
            window.getDecorView().setSystemUiVisibility(View.SYSTEM_UI_FLAG_LIGHT_STATUS_BAR
                    | View.SYSTEM_UI_FLAG_LIGHT_NAVIGATION_BAR);
        }
    }

    private TextView text(String value, int sizeSp, int color) {
        TextView view = new TextView(this);
        view.setText(value);
        view.setTextSize(TypedValue.COMPLEX_UNIT_SP, sizeSp);
        view.setTextColor(color);
        return view;
    }

    private int themeResource(int attribute) {
        TypedValue value = new TypedValue();
        getTheme().resolveAttribute(attribute, value, true);
        return value.resourceId;
    }

    private static ViewGroup.LayoutParams matchWidth() {
        return new ViewGroup.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
    }

    private int dp(int value) {
        return Math.round(value * getResources().getDisplayMetrics().density);
    }
}
