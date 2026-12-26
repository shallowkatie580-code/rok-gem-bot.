package com.gemscout.rok;

import android.app.Activity;
import android.content.Intent;
import android.content.BroadcastReceiver;
import android.content.Context;
import android.content.IntentFilter;
import android.media.projection.MediaProjectionManager;
import android.net.Uri;
import android.os.Build;
import android.os.Bundle;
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
    private boolean receiverRegistered;
    private final BroadcastReceiver liveResults = new BroadcastReceiver() {
        @Override public void onReceive(Context context, Intent intent) {
            if ("com.gemscout.OCR_RESULT".equals(intent.getAction())) {
                String raw = intent.getStringExtra("ocr_text");
                GemMineOcrAnalyzer.Observation observation = GemMineOcrAnalyzer.parse(raw);
                status.setText(observation.toDisplayText(raw));
            }
        }
    };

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
        status.setText("الحالة: التحليل التلقائي المحلي كيتفعل أثناء جلسة مشاركة الشاشة. افتح اللعبة ووافق على مشاركة الشاشة.");
        status.setTextSize(16);
        status.setTextColor(0xFF263238);
        status.setPadding(0, 18, 0, 24);
        root.addView(status);

        Button capture = new Button(this);
        capture.setText("بدء المراقبة التلقائية بموافقة Android");
        capture.setOnClickListener(v -> requestScreenCapture());
        root.addView(capture);

        Button stop = new Button(this);
        stop.setText("إيقاف المراقبة");
        stop.setOnClickListener(v -> stopMonitoring());
        root.addView(stop);

        Button analyze = new Button(this);
        analyze.setText("إعادة تحليل آخر صورة محفوظة");
        analyze.setOnClickListener(v -> analyzeLastCapture());
        root.addView(analyze);

        TextView footer = new TextView(this);
        footer.setText("\nالمراقبة والتحليل محليان على الهاتف. لا تُرفع الصور إلى خادم. خاص موافقة Android فكل جلسة، وتقدر توقفها من إشعار النظام. هاد النسخة ما زالت ما كتقلبش تلقائياً فالخريطة وما كتحركش المسيرات.");
        footer.setTextSize(13);
        footer.setTextColor(0xFF64748B);
        root.addView(footer);
        setContentView(root);
    }

    @Override protected void onResume() {
        super.onResume();
        if (!receiverRegistered) {
            IntentFilter filter = new IntentFilter("com.gemscout.OCR_RESULT");
            if (Build.VERSION.SDK_INT >= 33) registerReceiver(liveResults, filter, Context.RECEIVER_NOT_EXPORTED);
            else registerReceiver(liveResults, filter);
            receiverRegistered = true;
        }
    }

    @Override protected void onPause() {
        if (receiverRegistered) {
            unregisterReceiver(liveResults);
            receiverRegistered = false;
        }
        super.onPause();
    }

    private void stopMonitoring() {
        Intent stop = new Intent(this, ScreenCaptureService.class);
        stop.setAction(ScreenCaptureService.ACTION_STOP);
        startService(stop);
        status.setText("طلبنا إيقاف المراقبة. تأكد من اختفاء إشعار GemScout ومؤشر مشاركة الشاشة.");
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
        status.setText("تمت الموافقة. رجع للعبة خلال 5 ثوانٍ. GemScout غادي ياخذ عينات كل 3 ثوانٍ ويحلل النص محلياً حتى توقف مشاركة الشاشة من إشعار Android.");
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