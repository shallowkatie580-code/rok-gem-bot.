package com.gemscout.rok;

import android.app.Activity;
import android.content.Intent;
import android.media.projection.MediaProjectionManager;
import android.net.Uri;
import android.os.Build;
import android.os.Bundle;
import android.provider.Settings;
import android.view.Gravity;
import android.widget.Button;
import android.widget.LinearLayout;
import android.widget.TextView;
import com.google.mlkit.vision.common.InputImage;
import com.google.mlkit.vision.text.TextRecognition;
import com.google.mlkit.vision.text.latin.TextRecognizerOptions;
import java.io.File;

public class MainActivity extends Activity {
    private static final int REQUEST_CAPTURE = 41;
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
        status.setText("الحالة: التقاط الشاشة وتحليل نص نافذة المنجم متاحان. افتح نافذة منجم الجواهر داخل اللعبة ثم التقط الشاشة وحللها.");
        status.setTextSize(16);
        status.setTextColor(0xFF263238);
        status.setPadding(0, 18, 0, 24);
        root.addView(status);

        Button capture = new Button(this);
        capture.setText("التقاط صورة الشاشة بموافقتي");
        capture.setOnClickListener(v -> requestScreenCapture());
        root.addView(capture);

        Button analyze = new Button(this);
        analyze.setText("تحليل آخر صورة والتعرف على المنجم");
        analyze.setOnClickListener(v -> analyzeLastCapture());
        root.addView(analyze);

        Button settings = new Button(this);
        settings.setText("إعدادات إمكانية الوصول");
        settings.setOnClickListener(v -> startActivity(new Intent(Settings.ACTION_ACCESSIBILITY_SETTINGS)));
        root.addView(settings);

        TextView footer = new TextView(this);
        footer.setText("\nالتحليل محلي على الهاتف. لا تُرسل الصور إلى خادم ولا نطلب كلمة مرور اللعبة.");
        footer.setTextSize(13);
        footer.setTextColor(0xFF64748B);
        root.addView(footer);
        setContentView(root);
    }

    private void requestScreenCapture() {
        MediaProjectionManager manager = (MediaProjectionManager) getSystemService(MEDIA_PROJECTION_SERVICE);
        startActivityForResult(manager.createScreenCaptureIntent(), REQUEST_CAPTURE);
    }

    @Override protected void onActivityResult(int requestCode, int resultCode, Intent data) {
        super.onActivityResult(requestCode, resultCode, data);
        if (requestCode != REQUEST_CAPTURE) return;
        if (resultCode != RESULT_OK || data == null) {
            status.setText("لم تتم الموافقة على التقاط الشاشة.");
            return;
        }
        Intent service = new Intent(this, ScreenCaptureService.class);
        service.putExtra(ScreenCaptureService.EXTRA_RESULT_CODE, resultCode);
        service.putExtra(ScreenCaptureService.EXTRA_RESULT_DATA, data);
        if (Build.VERSION.SDK_INT >= 26) startForegroundService(service);
        else startService(service);
        status.setText("تمت الموافقة على التقاط الشاشة. انتظر لحظة ثم اضغط تحليل آخر صورة.");
    }

    private void analyzeLastCapture() {
        File capture = new File(getFilesDir(), "latest_capture.jpg");
        if (!capture.exists()) {
            status.setText("ما كايناش صورة محفوظة. افتح نافذة المنجم واضغط أولاً على التقاط صورة الشاشة.");
            return;
        }
        status.setText("كنقرا النصوص من الصورة محلياً...");
        try {
            InputImage image = InputImage.fromFilePath(this, Uri.fromFile(capture));
            com.google.mlkit.vision.text.TextRecognizer recognizer =
                    TextRecognition.getClient(TextRecognizerOptions.DEFAULT_OPTIONS);
            recognizer.process(image)
                    .addOnSuccessListener(result -> {
                        String raw = result.getText();
                        GemMineOcrAnalyzer.Observation observation = GemMineOcrAnalyzer.parse(raw);
                        status.setText(observation.toDisplayText(raw));
                        recognizer.close();
                    })
                    .addOnFailureListener(error -> {
                        status.setText("فشل تحليل الصورة: " + error.getMessage());
                        recognizer.close();
                    });
        } catch (Exception error) {
            status.setText("تعذر فتح الصورة: " + error.getMessage());
        }
    }
}
