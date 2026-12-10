package com.filehost.app;

import android.app.Activity;
import android.content.Intent;
import android.net.Uri;
import android.os.Bundle;
import android.provider.OpenableColumns;
import android.widget.*;
import java.io.*;
import java.util.*;

public class Main extends Activity {
    private static final int PICK_FILE = 1;
    private LinearLayout listContainer;
    private List<String> files = new ArrayList<>();
    private File dir;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        ScrollView scroll = new ScrollView(this);
        LinearLayout root = new LinearLayout(this);
        root.setOrientation(LinearLayout.VERTICAL);
        root.setPadding(24, 24, 24, 24);
        root.setBackgroundColor(0xFF0F2027);

        TextView title = new TextView(this);
        title.setText("🐍 استضافة ملفات Python");
        title.setTextSize(24);
        title.setTextColor(0xFFFFFFFF);
        title.setPadding(0,0,0,4);
        root.addView(title);

        TextView sub = new TextView(this);
        sub.setText("رفع · تحميل · تشغيل · تثبيت مكاتب تلقائي");
        sub.setTextSize(12);
        sub.setTextColor(0x99FFFFFF);
        sub.setPadding(0,0,0,16);
        root.addView(sub);

        Button uploadBtn = new Button(this);
        uploadBtn.setText("⬆ رفع ملف .py");
        uploadBtn.setBackgroundColor(0xFF306998);
        uploadBtn.setTextColor(0xFFFFFFFF);
        root.addView(uploadBtn);

        TextView hdr = new TextView(this);
        hdr.setText("الملفات المستضافة");
        hdr.setTextSize(16);
        hdr.setTextColor(0xFFFFFFFF);
        hdr.setPadding(0,16,0,8);
        root.addView(hdr);

        listContainer = new LinearLayout(this);
        listContainer.setOrientation(LinearLayout.VERTICAL);
        root.addView(listContainer);

        TextView footer = new TextView(this);
        footer.setText("تطوير: فيصل سعيدي · Python File Host v2.0");
        footer.setTextSize(12);
        footer.setTextColor(0x66FFFFFF);
        footer.setPadding(0,24,0,0);
        footer.setGravity(android.view.Gravity.CENTER);
        root.addView(footer);

        scroll.addView(root);
        setContentView(scroll);

        dir = new File(getFilesDir(), "uploads");
        dir.mkdirs();
        refresh();

        uploadBtn.setOnClickListener(v -> {
            Intent intent = new Intent(Intent.ACTION_GET_CONTENT);
            intent.setType("*/*");
            startActivityForResult(intent, PICK_FILE);
        });
    }

    @Override
    protected void onActivityResult(int requestCode, int resultCode, Intent data) {
        super.onActivityResult(requestCode, resultCode, data);
        if (requestCode == PICK_FILE && resultCode == RESULT_OK && data != null) {
            Uri uri = data.getData();
            String name = getFileName(uri);
            if (name == null || !name.toLowerCase().endsWith(".py")) {
                Toast.makeText(this, "فقط ملفات .py مسموحة", Toast.LENGTH_SHORT).show();
                return;
            }
            File dest = new File(dir, name);
            try (InputStream in = getContentResolver().openInputStream(uri);
                 FileOutputStream out = new FileOutputStream(dest)) {
                byte[] buf = new byte[8192];
                int n;
                long total = 0;
                while ((n = in.read(buf)) != -1) {
                    total += n;
                    if (total > 10 * 1024 * 1024) {
                        dest.delete();
                        Toast.makeText(this, "الملف أكبر من 10MB", Toast.LENGTH_SHORT).show();
                        return;
                    }
                    out.write(buf, 0, n);
                }
                Toast.makeText(this, "تم الرفع: " + name, Toast.LENGTH_SHORT).show();
                refresh();
            } catch (Exception e) {
                Toast.makeText(this, "خطأ: " + e.getMessage(), Toast.LENGTH_SHORT).show();
            }
        }
    }

    private String getFileName(Uri uri) {
        String result = null;
        if ("content".equals(uri.getScheme())) {
            try (android.database.Cursor c = getContentResolver().query(uri, null, null, null, null)) {
                if (c != null && c.moveToFirst()) {
                    int idx = c.getColumnIndex(OpenableColumns.DISPLAY_NAME);
                    if (idx >= 0) result = c.getString(idx);
                }
            }
        }
        if (result == null) {
            result = uri.getPath();
            int cut = result.lastIndexOf('/');
            if (cut != -1) result = result.substring(cut + 1);
        }
        return result;
    }

    private void refresh() {
        files.clear();
        listContainer.removeAllViews();
        File[] list = dir.listFiles();
        if (list != null) for (File f : list) if (f.isFile()) files.add(f.getName());
        Collections.sort(files);
        for (String name : files) {
            LinearLayout row = new LinearLayout(this);
            row.setOrientation(LinearLayout.HORIZONTAL);
            row.setPadding(8,8,8,8);
            row.setBackgroundColor(0x22FFFFFF);

            TextView tv = new TextView(this);
            tv.setText("📄 " + name);
            tv.setTextColor(0xFFFFFFFF);
            tv.setLayoutParams(new LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f));
            row.addView(tv);

            Button shareBtn = new Button(this);
            shareBtn.setText("مشاركة");
            shareBtn.setOnClickListener(v -> {
                File f = new File(dir, name);
                Intent share = new Intent(Intent.ACTION_SEND);
                share.setType("text/x-python");
                share.putExtra(Intent.EXTRA_STREAM, Uri.fromFile(f));
                startActivity(Intent.createChooser(share, "مشاركة"));
            });
            row.addView(shareBtn);

            Button delBtn = new Button(this);
            delBtn.setText("حذف");
            delBtn.setOnClickListener(v -> {
                new File(dir, name).delete();
                Toast.makeText(this, "تم حذف: " + name, Toast.LENGTH_SHORT).show();
                refresh();
            });
            row.addView(delBtn);

            listContainer.addView(row);
        }
    }
}