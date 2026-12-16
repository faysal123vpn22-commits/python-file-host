package com.calc.app;

import android.app.Activity;
import android.os.Bundle;
import android.view.Gravity;
import android.widget.Button;
import android.widget.LinearLayout;
import android.widget.TextView;

public class Main extends Activity {
    private TextView display;
    private String current = "0";
    private String accumulator = "";
    private String pendingOp = "";
    private boolean startNew = true;

    private final String[] keys = {
        "C", "⌫", "%", "÷",
        "7", "8", "9", "×",
        "4", "5", "6", "−",
        "1", "2", "3", "+",
        "0", ".", "=", "±"
    };

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);

        LinearLayout root = new LinearLayout(this);
        root.setOrientation(LinearLayout.VERTICAL);
        root.setPadding(24, 48, 24, 24);
        root.setBackgroundColor(0xFF121212);

        display = new TextView(this);
        display.setText("0");
        display.setTextSize(48);
        display.setTextColor(0xFFFFFFFF);
        display.setGravity(Gravity.END);
        display.setPadding(0, 0, 0, 24);
        root.addView(display);

        LinearLayout grid = new LinearLayout(this);
        grid.setOrientation(LinearLayout.VERTICAL);
        LinearLayout.LayoutParams gridLp = new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, 0, 1f);
        grid.addView(new View(this), gridLp);
        root.addView(grid, gridLp);

        for (int r = 0; r < 5; r++) {
            LinearLayout row = new LinearLayout(this);
            row.setOrientation(LinearLayout.HORIZONTAL);
            LinearLayout.LayoutParams rowLp = new LinearLayout.LayoutParams(
                    LinearLayout.LayoutParams.MATCH_PARENT, 0, 1f);
            for (int c = 0; c < 4; c++) {
                String label = keys[r * 4 + c];
                Button btn = new Button(this);
                btn.setText(label);
                btn.setTextSize(22);
                btn.setAllCaps(false);
                btn.setBackgroundColor(bgFor(label));
                btn.setTextColor(0xFFFFFFFF);
                btn.setLayoutParams(new LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.MATCH_PARENT, 1f));
                final String key = label;
                btn.setOnClickListener(v -> press(key));
                row.addView(btn);
            }
            grid.addView(row, rowLp);
        }

        TextView footer = new TextView(this);
        footer.setText("تطوير: فيصل سعيدي · Calculator v1.0");
        footer.setTextSize(12);
        footer.setTextColor(0x66FFFFFF);
        footer.setGravity(Gravity.CENTER);
        footer.setPadding(0, 16, 0, 0);
        root.addView(footer);

        setContentView(root);
    }

    private int bgFor(String label) {
        if (label.equals("C") || label.equals("⌫") || label.equals("%")) return 0xFFB71C1C;
        if (label.equals("=")) return 0xFF306998;
        if ("+-×÷".contains(label)) return 0xFF455A64;
        return 0xFF263238;
    }

    private void press(String key) {
        if (key.equals("C")) {
            current = "0";
            accumulator = "";
            pendingOp = "";
            startNew = true;
        } else if (key.equals("⌫")) {
            if (current.length() > 1) current = current.substring(0, current.length() - 1);
            else current = "0";
        } else if (key.equals("±")) {
            if (current.startsWith("-")) current = current.substring(1);
            else if (!current.equals("0")) current = "-" + current;
        } else if (key.equals("%")) {
            try {
                current = String.valueOf(Double.parseDouble(current) / 100);
            } catch (Exception ignored) {}
        } else if ("+-×÷".contains(key)) {
            if (!pendingOp.isEmpty() && !startNew) {
                calculate();
            } else {
                accumulator = current;
            }
            pendingOp = key;
            startNew = true;
        } else if (key.equals("=")) {
            if (!pendingOp.isEmpty()) {
                calculate();
                pendingOp = "";
                accumulator = "";
            }
            startNew = true;
        } else {
            if (startNew) {
                current = key.equals(".") ? "0." : key;
                startNew = false;
            } else {
                if (key.equals(".") && current.contains(".")) return;
                current = current.equals("0") && !key.equals(".") ? key : current + key;
            }
        }
        display.setText(current);
    }

    private void calculate() {
        try {
            double a = Double.parseDouble(accumulator);
            double b = Double.parseDouble(current);
            double res;
            switch (pendingOp) {
                case "+": res = a + b; break;
                case "−": res = a - b; break;
                case "×": res = a * b; break;
                case "÷":
                    if (b == 0) { current = "خطأ"; return; }
                    res = a / b; break;
                default: return;
            }
            current = trim(res);
        } catch (Exception e) {
            current = "خطأ";
        }
    }

    private String trim(double v) {
        if (v == Math.floor(v) && !Double.isInfinite(v)) return String.valueOf((long) v);
        return String.valueOf(v);
    }
}