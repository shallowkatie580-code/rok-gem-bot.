package com.gemscout.rok;

import android.app.Activity;
import android.content.Intent;
import android.os.Bundle;
import android.provider.Settings;
import android.view.Gravity;
import android.widget.Button;
import android.widget.LinearLayout;
import android.widget.TextView;

public class MainActivity extends Activity {
    @Override public void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        LinearLayout root = new LinearLayout(this);
        root.setOrientation(LinearLayout.VERTICAL);
        root.setPadding(28, 36, 28, 28);
        root.setGravity(Gravity.CENTER_HORIZONTAL);
        root.setBackgroundColor(0xFFF5F7FA);

        TextView title = new TextView(this);
        title.setText("GemScout");
        title.setTextSize(30);
        title.setTextColor(0xFF172554);
        title.setGravity(Gravity.CENTER);
        root.addView(title);

        TextView status = new TextView(this);
        status.setText("نسخة أولية 0.1.0\n\nهذا التطبيق ما زال في مرحلة التأسيس. لا يرسل المسيرات تلقائياً ولا يتعرف بعد على مناجم الجواهر من خريطة اللعبة.\n\nيمكنك تفعيل خدمة المساعدة يدوياً من إعدادات إمكانية الوصول.");
        status.setTextSize(16);
        status.setTextColor(0xFF263238);
        status.setPadding(0, 28, 0, 28);
        root.addView(status);

        Button settings = new Button(this);
        settings.setText("فتح إعدادات إمكانية الوصول");
        settings.setOnClickListener(v -> startActivity(new Intent(Settings.ACTION_ACCESSIBILITY_SETTINGS)));
        root.addView(settings);

        TextView footer = new TextView(this);
        footer.setText("\nGemScout لا يطلب كلمة مرور اللعبة أو بيانات حسابك.");
        footer.setTextSize(13);
        footer.setTextColor(0xFF64748B);
        root.addView(footer);
        setContentView(root);
    }
}
