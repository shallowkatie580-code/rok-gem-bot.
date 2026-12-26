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
    private TextView status;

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

        TextView subtitle = new TextView(this);
        subtitle.setText("مساعد البحث عن مناجم الجواهر");
        subtitle.setTextSize(17);
        subtitle.setTextColor(0xFF475569);
        subtitle.setGravity(Gravity.CENTER);
        subtitle.setPadding(0, 8, 0, 20);
        root.addView(subtitle);

        status = new TextView(this);
        status.setText("الحالة: نسخة تجريبية قيد التطوير\n\nمحرك ترتيب المناجم يعمل على بيانات الاختبار فقط. لم يتم بعد تفعيل التقاط شاشة اللعبة أو اكتشاف المناجم تلقائياً أو إرسال المسيرات.");
        status.setTextSize(16);
        status.setTextColor(0xFF263238);
        status.setPadding(0, 18, 0, 24);
        root.addView(status);

        Button settings = new Button(this);
        settings.setText("إعدادات إمكانية الوصول");
        settings.setOnClickListener(v -> startActivity(new Intent(Settings.ACTION_ACCESSIBILITY_SETTINGS)));
        root.addView(settings);

        TextView footer = new TextView(this);
        footer.setText("\nلا تدخل كلمة مرور اللعبة أو بيانات حسابك داخل GemScout.");
        footer.setTextSize(13);
        footer.setTextColor(0xFF64748B);
        root.addView(footer);
        setContentView(root);
    }
}
