package com.example.oratelemetry;

import android.app.Activity;
import android.app.Dialog;
import android.graphics.Color;
import android.graphics.Typeface;
import android.graphics.drawable.ColorDrawable;
import android.graphics.drawable.GradientDrawable;
import android.view.Gravity;
import android.view.Window;
import android.view.WindowManager;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;
import java.util.function.Consumer;

/** App-owned dialogs. Android's Bluetooth permission prompt keeps its system appearance. */
final class UiDialogs {
    private UiDialogs() { }

    static void choices(Activity activity, String title, String subtitle, String[] labels,
                        int selected, Consumer<Integer> onSelect, String footer, Runnable onFooter) {
        Dialog dialog = new Dialog(activity);
        LinearLayout content = container(activity, title, subtitle);
        ScrollView scroll = new ScrollView(activity);
        scroll.setFillViewport(false);
        LinearLayout list = new LinearLayout(activity);
        list.setOrientation(LinearLayout.VERTICAL);
        scroll.addView(list);
        for (int i = 0; i < labels.length; i++) {
            final int index = i;
            LinearLayout row = new LinearLayout(activity);
            row.setGravity(Gravity.CENTER_VERTICAL);
            row.setPadding(dp(activity, 16), dp(activity, 14), dp(activity, 14), dp(activity, 14));
            row.setBackground(shape(activity, i == selected ? 0xffdff3f0 : 0xfff2f6f7, 14));
            String[] parts = labels[i].split("\\n", 2);
            LinearLayout words = new LinearLayout(activity);
            words.setOrientation(LinearLayout.VERTICAL);
            TextView name = text(activity, parts[0], 16, 0xff153640, true);
            words.addView(name);
            if (parts.length > 1) {
                TextView detail = text(activity, parts[1], 12, 0xff718991, false);
                LinearLayout.LayoutParams detailParams = new LinearLayout.LayoutParams(-1, -2);
                detailParams.topMargin = dp(activity, 3);
                words.addView(detail, detailParams);
            }
            row.addView(words, new LinearLayout.LayoutParams(0, -2, 1));
            TextView marker = text(activity, i == selected ? "✓" : "›", 23,
                    i == selected ? 0xff008782 : 0xff8aa0a6, true);
            marker.setGravity(Gravity.CENTER);
            row.addView(marker, new LinearLayout.LayoutParams(dp(activity, 32), dp(activity, 32)));
            row.setOnClickListener(v -> { dialog.dismiss(); onSelect.accept(index); });
            LinearLayout.LayoutParams rowParams = new LinearLayout.LayoutParams(-1, -2);
            rowParams.bottomMargin = dp(activity, 8);
            list.addView(row, rowParams);
        }
        int height = Math.min(dp(activity, 450), (int) (activity.getResources().getDisplayMetrics().heightPixels * .55f));
        content.addView(scroll, new LinearLayout.LayoutParams(-1, Math.min(height, dp(activity, labels.length * 70))));
        actions(activity, dialog, content, footer, onFooter);
        show(activity, dialog, content);
    }

    static void message(Activity activity, String title, String subtitle, String body,
                        boolean monospace, String actionLabel, Runnable onAction) {
        Dialog dialog = new Dialog(activity);
        LinearLayout content = container(activity, title, subtitle);
        ScrollView scroll = new ScrollView(activity);
        TextView message = text(activity, body, monospace ? 12 : 15, 0xff31545d, false);
        message.setTextIsSelectable(true);
        if (monospace) message.setTypeface(Typeface.MONOSPACE);
        message.setPadding(dp(activity, 14), dp(activity, 14), dp(activity, 14), dp(activity, 14));
        message.setBackground(shape(activity, 0xfff2f6f7, 14));
        scroll.addView(message);
        LinearLayout.LayoutParams scrollParams = new LinearLayout.LayoutParams(-1, -2);
        int lineCount = Math.max(body.split("\\n", -1).length, (body.length() + 34) / 35);
        int contentHeight = Math.max(dp(activity, 72), dp(activity, lineCount * (monospace ? 19 : 27) + 16));
        scrollParams.height = Math.min(contentHeight, Math.min(dp(activity, monospace ? 390 : 300),
                (int) (activity.getResources().getDisplayMetrics().heightPixels * .5f)));
        content.addView(scroll, scrollParams);
        actions(activity, dialog, content, actionLabel, onAction);
        show(activity, dialog, content);
    }

    private static LinearLayout container(Activity activity, String title, String subtitle) {
        LinearLayout root = new LinearLayout(activity);
        root.setOrientation(LinearLayout.VERTICAL);
        root.setPadding(dp(activity, 22), dp(activity, 22), dp(activity, 22), dp(activity, 14));
        root.setBackground(shape(activity, Color.WHITE, 24));
        root.addView(text(activity, title, 21, 0xff102f3a, true));
        if (subtitle != null && !subtitle.isEmpty()) {
            TextView caption = text(activity, subtitle, 13, 0xff6b828b, false);
            LinearLayout.LayoutParams captionParams = new LinearLayout.LayoutParams(-1, -2);
            captionParams.topMargin = dp(activity, 4);
            captionParams.bottomMargin = dp(activity, 18);
            root.addView(caption, captionParams);
        } else {
            root.setPadding(dp(activity, 22), dp(activity, 22), dp(activity, 22), dp(activity, 14));
            LinearLayout.LayoutParams spacer = new LinearLayout.LayoutParams(1, dp(activity, 16));
            root.addView(new android.view.View(activity), spacer);
        }
        return root;
    }

    private static void actions(Activity activity, Dialog dialog, LinearLayout root,
                                String actionLabel, Runnable onAction) {
        LinearLayout row = new LinearLayout(activity);
        row.setGravity(Gravity.END | Gravity.CENTER_VERTICAL);
        TextView close = text(activity, "ปิด", 15, 0xff58727b, true);
        close.setGravity(Gravity.CENTER);
        close.setPadding(dp(activity, 14), dp(activity, 12), dp(activity, 14), dp(activity, 12));
        close.setOnClickListener(v -> dialog.dismiss());
        row.addView(close);
        if (actionLabel != null && onAction != null) {
            TextView action = text(activity, actionLabel, 15, Color.WHITE, true);
            action.setGravity(Gravity.CENTER);
            action.setPadding(dp(activity, 18), dp(activity, 12), dp(activity, 18), dp(activity, 12));
            action.setBackground(shape(activity, 0xff007e83, 12));
            action.setOnClickListener(v -> { dialog.dismiss(); onAction.run(); });
            row.addView(action);
        }
        LinearLayout.LayoutParams params = new LinearLayout.LayoutParams(-1, -2);
        params.topMargin = dp(activity, 14);
        root.addView(row, params);
    }

    private static void show(Activity activity, Dialog dialog, LinearLayout content) {
        dialog.requestWindowFeature(Window.FEATURE_NO_TITLE);
        dialog.setContentView(content);
        Window window = dialog.getWindow();
        if (window != null) {
            window.setBackgroundDrawable(new ColorDrawable(Color.TRANSPARENT));
            window.addFlags(WindowManager.LayoutParams.FLAG_DIM_BEHIND);
            window.setDimAmount(.45f);
        }
        dialog.show();
        if (window != null) window.setLayout((int) (activity.getResources().getDisplayMetrics().widthPixels * .90f),
                WindowManager.LayoutParams.WRAP_CONTENT);
    }

    private static TextView text(Activity activity, String value, int size, int color, boolean bold) {
        TextView result = new TextView(activity);
        result.setText(value);
        result.setTextSize(size);
        result.setTextColor(color);
        if (bold) result.setTypeface(null, Typeface.BOLD);
        return result;
    }

    private static GradientDrawable shape(Activity activity, int color, int radius) {
        GradientDrawable result = new GradientDrawable();
        result.setColor(color);
        result.setCornerRadius(dp(activity, radius));
        return result;
    }

    private static int dp(Activity activity, int value) {
        return (int) (activity.getResources().getDisplayMetrics().density * value + .5f);
    }
}
