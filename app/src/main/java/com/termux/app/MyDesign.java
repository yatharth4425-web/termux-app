package com.termux.app;

import android.app.AlertDialog;
import android.graphics.Color;
import android.graphics.Typeface;
import android.graphics.drawable.GradientDrawable;
import android.text.InputType;
import android.view.Gravity;
import android.view.View;
import android.view.ViewGroup;
import android.view.inputmethod.EditorInfo;
import android.widget.EditText;
import android.widget.LinearLayout;
import android.widget.TextView;

import com.termux.R;
import com.termux.terminal.TerminalSession;

import java.io.File;
import java.util.ArrayList;
import java.util.Collections;

/** "My Terminal" design around the real Termux terminal. */
public class MyDesign {

    public static void attach(final TermuxActivity a) {
        final LinearLayout root = a.findViewById(R.id.activity_termux_root_view);
        root.setBackgroundColor(Color.parseColor("#0D0F17"));
        final View extraKeys = a.findViewById(R.id.terminal_toolbar_view_pager);
root.post(() -> extraKeys.setVisibility(View.GONE));

        // Header
        LinearLayout header = column(a);
        TextView title = text(a, "My Terminal", 28, "#FFFFFF");
        title.setTypeface(Typeface.DEFAULT_BOLD);
        final TextView path = text(a, "📍 Home", 15, "#8A93B2");
        header.addView(title);
        header.addView(path);
        root.addView(header, 0);

        // Bottom: chips, input, run
        LinearLayout bottom = column(a);
        LinearLayout chips = new LinearLayout(a);
        chip(a, chips, "📁 Files", v -> send(a, "ls\r"));
        chip(a, chips, "📂 Open", v -> openFolder(a));
        chip(a, chips, "⬅ Back", v -> send(a, "cd ..\r"));
        chip(a, chips, "🧹 Clear", v -> send(a, "clear\r"));
        bottom.addView(chips);

        final EditText input = new EditText(a);
        input.setHint("Type a command");
        input.setTextColor(Color.WHITE);
        input.setHintTextColor(Color.parseColor("#8A93B2"));
        input.setSingleLine(true);
        input.setInputType(InputType.TYPE_CLASS_TEXT | InputType.TYPE_TEXT_FLAG_NO_SUGGESTIONS);
        input.setImeOptions(EditorInfo.IME_ACTION_GO);
        input.setBackground(box(a, "#12141E"));
        input.setPadding(dp(a, 18), dp(a, 14), dp(a, 18), dp(a, 14));
        bottom.addView(input, params(a, ViewGroup.LayoutParams.WRAP_CONTENT));

        final Runnable run = () -> {
            send(a, input.getText().toString() + "\r");
            input.setText("");
        };
        input.setOnEditorActionListener((v, id, event) -> {
            if (event == null || event.getAction() == android.view.KeyEvent.ACTION_DOWN) run.run();
            return true;
        });

        TextView runButton = text(a, "▶ Run   (hold to Stop)", 18, "#FFFFFF");
        runButton.setGravity(Gravity.CENTER);
        GradientDrawable gradient = new GradientDrawable(
            GradientDrawable.Orientation.LEFT_RIGHT,
            new int[]{Color.parseColor("#4F8CFF"), Color.parseColor("#A855F7")});
        gradient.setCornerRadius(dp(a, 16));
        runButton.setBackground(gradient);
        runButton.setOnClickListener(v -> run.run());
        runButton.setOnLongClickListener(v -> {
            send(a, "\u0003"); // Ctrl+C
            return true;
        });
        bottom.addView(runButton, params(a, dp(a, 56)));

        // Keep Termux's bottom spacer last
        root.addView(bottom, root.getChildCount() - 1);

        // Update the path every second
        path.post(new Runnable() {
            @Override
            public void run() {
                if (a.isFinishing() || a.isDestroyed()) return;
                TerminalSession s = a.getCurrentSession();
                String cwd = s == null ? null : s.getCwd();
                if (cwd != null)
                    path.setText("📍 " + cwd.replace("/data/data/com.termux/files/home", "Home"));
                path.postDelayed(this, 1000);
            }
        });
    }

    private static void send(TermuxActivity a, String data) {
        TerminalSession s = a.getCurrentSession();
        if (s != null) s.write(data);
    }

    private static void openFolder(TermuxActivity a) {
        TerminalSession s = a.getCurrentSession();
        String cwd = s == null ? null : s.getCwd();
        if (cwd == null) return;
        ArrayList<String> names = new ArrayList<>();
        File[] files = new File(cwd).listFiles();
        if (files != null)
            for (File f : files)
                if (f.isDirectory()) names.add(f.getName());
        Collections.sort(names);
        if (names.isEmpty()) names.add("(no folders)");
        final String[] items = names.toArray(new String[0]);
        new AlertDialog.Builder(a)
            .setTitle("Open folder")
            .setItems(items, (d, i) -> {
                if (!items[i].equals("(no folders)"))
                    send(a, "cd '" + items[i].replace("'", "'\\''") + "'\r");
            })
            .show();
    }

    private static LinearLayout column(TermuxActivity a) {
        LinearLayout l = new LinearLayout(a);
        l.setOrientation(LinearLayout.VERTICAL);
        l.setPadding(dp(a, 16), dp(a, 8), dp(a, 16), dp(a, 8));
        return l;
    }

    private static TextView text(TermuxActivity a, String value, int size, String color) {
        TextView t = new TextView(a);
        t.setText(value);
        t.setTextSize(size);
        t.setTextColor(Color.parseColor(color));
        return t;
    }

    private static void chip(TermuxActivity a, LinearLayout row, String value, View.OnClickListener click) {
        TextView t = text(a, value, 15, "#FFFFFF");
        t.setTypeface(Typeface.DEFAULT_BOLD);
        t.setGravity(Gravity.CENTER);
        t.setBackground(box(a, "#232632"));
        t.setOnClickListener(click);
        LinearLayout.LayoutParams p = new LinearLayout.LayoutParams(0, dp(a, 48), 1);
        if (row.getChildCount() > 0) p.leftMargin = dp(a, 8);
        row.addView(t, p);
    }

    private static LinearLayout.LayoutParams params(TermuxActivity a, int height) {
        LinearLayout.LayoutParams p =
            new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, height);
        p.topMargin = dp(a, 10);
        return p;
    }

    private static GradientDrawable box(TermuxActivity a, String color) {
        GradientDrawable g = new GradientDrawable();
        g.setColor(Color.parseColor(color));
        g.setCornerRadius(dp(a, 16));
        g.setStroke(dp(a, 1), Color.parseColor("#353A4A"));
        return g;
    }

    private static int dp(TermuxActivity a, int v) {
        return (int) (v * a.getResources().getDisplayMetrics().density);
    }
}
