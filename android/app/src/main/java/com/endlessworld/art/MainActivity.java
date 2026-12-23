package com.endlessworld.art;

import android.app.Activity;
import android.app.AlertDialog;
import android.graphics.Color;
import android.os.Bundle;
import android.view.Gravity;
import android.view.View;
import android.widget.Button;
import android.widget.LinearLayout;
import android.widget.TextView;
import android.widget.Toast;

public class MainActivity extends Activity {
    private DrawingView drawingView;
    private LinearLayout root;
    private boolean dark = false;
    private final int[] palette = {
        Color.BLACK, Color.WHITE, Color.RED, 0xffff9800, Color.YELLOW,
        Color.GREEN, Color.CYAN, Color.BLUE, 0xff9c27b0, 0xffff4081
    };

    @Override public void onCreate(Bundle state) {
        super.onCreate(state);
        buildUi();
    }

    private void buildUi() {
        root = new LinearLayout(this);
        root.setOrientation(LinearLayout.VERTICAL);
        root.setBackgroundColor(dark ? 0xff17191f : 0xfff4f5f8);

        TextView title = new TextView(this);
        title.setText("  Endless World  ·  1.1");
        title.setTextSize(19);
        title.setTextColor(dark ? Color.WHITE : 0xff20242c);
        title.setGravity(Gravity.CENTER_VERTICAL);
        title.setPadding(8, 8, 8, 8);
        root.addView(title, new LinearLayout.LayoutParams(-1, dp(48)));

        drawingView = new DrawingView(this);
        drawingView.setDarkBackground(dark);
        root.addView(drawingView, new LinearLayout.LayoutParams(-1, 0, 1));

        LinearLayout tools = new LinearLayout(this);
        tools.setGravity(Gravity.CENTER);
        tools.setOrientation(LinearLayout.HORIZONTAL);
        tools.setPadding(dp(4), dp(6), dp(4), dp(6));
        tools.setBackgroundColor(dark ? 0xff252a33 : Color.WHITE);
        addButton(tools, "رنگ", v -> chooseColor());
        addButton(tools, "برگشت", v -> drawingView.undo());
        addButton(tools, "＋", v -> drawingView.zoomBy(1.25f));
        addButton(tools, "－", v -> drawingView.zoomBy(0.8f));
        addButton(tools, dark ? "روشن" : "تیره", v -> {
            dark = !dark;
            drawingView.saveNow();
            buildUi();
            drawingView.loadIfPresent();
        });
        root.addView(tools, new LinearLayout.LayoutParams(-1, dp(58)));
        setContentView(root);
    }

    private void addButton(LinearLayout row, String label, View.OnClickListener click) {
        Button b = new Button(this);
        b.setText(label);
        b.setTextSize(12);
        b.setAllCaps(false);
        b.setOnClickListener(click);
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(0, dp(48), 1);
        lp.setMargins(dp(2), 0, dp(2), 0);
        row.addView(b, lp);
    }

    private void chooseColor() {
        String[] names = {"مشکی", "سفید", "قرمز", "نارنجی", "زرد", "سبز", "فیروزه‌ای", "آبی", "بنفش", "صورتی"};
        new AlertDialog.Builder(this).setTitle("انتخاب رنگ")
            .setItems(names, (dialog, which) -> drawingView.setPaintColor(palette[which])).show();
    }

    private int dp(int value) { return (int)(value * getResources().getDisplayMetrics().density + 0.5f); }

    @Override protected void onPause() {
        if (drawingView != null) drawingView.saveNow();
        super.onPause();
    }

    @Override protected void onResume() {
        super.onResume();
        if (drawingView != null) drawingView.loadIfPresent();
    }
}
