package com.gemscout.rok;

import android.app.Activity;
import android.content.BroadcastReceiver;
import android.content.Context;
import android.content.Intent;
import android.content.IntentFilter;
import android.media.projection.MediaProjectionManager;
import android.net.Uri;
import android.os.Build;
import android.os.Bundle;
import android.provider.Settings;
import android.view.Gravity;
import android.widget.Button;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.TextView;
import com.google.mlkit.vision.common.InputImage;
import com.google.mlkit.vision.text.TextRecognition;
import com.google.mlkit.vision.text.latin.TextRecognizerOptions;
import java.io.File;

/** User-enabled accessibility helper; capture and automation require explicit Android consent. */
public class MainActivity extends Activity {
    private static final int REQUEST_CAPTURE = 41;
    private TextView status;
    private TextView mapStatus;
    private TextView automationStatus;
    private boolean receiverRegistered;
    private final BroadcastReceiver liveResults = new BroadcastReceiver() {
        @Override public void onReceive(Context context, Intent intent) {
            if ("com.gemscout.OCR_RESULT".equals(intent.getAction())) {
                String raw = intent.getStringExtra("ocr_text");
                GemMineOcrAnalyzer.Observation observation = GemMineOcrAnalyzer.parse(raw);
                status.setText(observation.toDisplayText(raw));
            } else if ("com.gemscout.MAP_CANDIDATES".equals(intent.getAction())) {
                int count = intent.getIntExtra("candidate_count", 0);
                float confidence = intent.getFloatExtra("best_confidence", 0f);
                mapStatus.setText("اقتراحات بصرية تجريبية: " + count
                        + " نقاط حمراء مرشحة" + (count > 0
                        ? " — أعلى ثقة " + Math.round(confidence * 100f) + "%"
                        : "") + ". النقاط ليست مناجم مؤكدة.");
            } else if ("com.gemscout.MAP_SWEEP_STATUS".equals(intent.getAction())) {
                automationStatus.setText(intent.getStringExtra("status"));
            } else if ("com.gemscout.MARCH_FLEET_STATUS".equals(intent.getAction())) {
                automationStatus.setText(intent.getStringExtra("status"));
            }
        }
    };

    @Override public void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        LinearLayout root = new LinearLayout(this);
        root.setOrientation(LinearLayout.VERTICAL);
        root.setPadding(28, 24, 28, 28);
        root.setGravity(Gravity.CENTER_HORIZONTAL);
        root.setBackgroundColor(0xFFF5F7FA);

        ImageView emblem = new ImageView(this);
        emblem.setImageResource(R.drawable.ic_gemscout_suntzu);
        LinearLayout.LayoutParams emblemParams = new LinearLayout.LayoutParams(112, 112);
        emblemParams.bottomMargin = 8;
        root.addView(emblem, emblemParams);

        TextView title = new TextView(this);
        title.setText("GemScout");
        title.setTextSize(30);
        title.setTextColor(0xFF172554);
        title.setGravity(Gravity.CENTER);
        root.addView(title);

        TextView subtitle = new TextView(this);
        subtitle.setText("مساعد تحليل وتحكم اختياري في Rise of Kingdoms");
        subtitle.setTextSize(17);
        subtitle.setTextColor(0xFF475569);
        subtitle.setGravity(Gravity.CENTER);
        subtitle.setPadding(0, 8, 0, 16);
        root.addView(subtitle);

        status = new TextView(this);
        status.setText("التقاط الشاشة يحتاج موافقة Android.");
        status.setTextSize(15);
        status.setTextColor(0xFF263238);
        status.setPadding(0, 12, 0, 8);
        root.addView(status);

        mapStatus = new TextView(this);
        mapStatus.setText("اقتراحات الخريطة: في انتظار صورة اللعبة.");
        mapStatus.setTextSize(14);
        mapStatus.setTextColor(0xFF7C4A03);
        mapStatus.setPadding(0, 4, 0, 8);
        root.addView(mapStatus);

        automationStatus = new TextView(this);
        automationStatus.setText("التحكم الآلي متوقف حتى تفعّل خدمة GemScout من إعدادات إمكانية الوصول.");
        automationStatus.setTextSize(14);
        automationStatus.setTextColor(0xFF7C2D12);
        automationStatus.setPadding(0, 4, 0, 12);
        root.addView(automationStatus);

        addButton(root, "فتح إعدادات إمكانية الوصول", v ->
                startActivity(new Intent(Settings.ACTION_ACCESSIBILITY_SETTINGS)));
        addButton(root, "تشغيل التحكم الآلي", v -> {
            Intent arm = new Intent("com.gemscout.ARM_AUTOMATION");
            arm.setPackage(getPackageName());
            sendBroadcast(arm);
            automationStatus.setText("تم إرسال طلب تشغيل التحكم. تأكد أن خدمة GemScout مفعّلة وأن اللعبة في المقدمة.");
        });
        addButton(root, "بدء مسح الخريطة (تجريبي)", v -> {
            Intent sweep = new Intent("com.gemscout.START_MAP_SWEEP");
            sweep.setPackage(getPackageName());
            sendBroadcast(sweep);
            automationStatus.setText("طلبنا مسحاً محدوداً للخريطة. راقب اللعبة وأوقفه إذا تحركت الكاميرا بشكل غير متوقع.");
        });
        addButton(root, "إيقاف التحكم الآلي فوراً", v -> {
            Intent stop = new Intent("com.gemscout.STOP_AUTOMATION");
            stop.setPackage(getPackageName());
            sendBroadcast(stop);
            automationStatus.setText("تم إرسال طلب إيقاف التحكم الآلي.");
        });
        addButton(root, "بدء تحليل الشاشة بموافقة Android", v -> requestScreenCapture());
        addButton(root, "إيقاف تحليل الشاشة", v -> stopMonitoring());
        addButton(root, "إعادة تحليل آخر صورة محفوظة", v -> analyzeLastCapture());

        TextView footer = new TextView(this);
        footer.setText("\nمهم: خاصية Accessibility كتحتاج تفعيل يدوي من إعدادات Android. التقاط الشاشة كيحتاج موافقة مستقلة. التعرف على النقاط الحمراء تجريبي ولا يؤكد وجود منجم؛ لذلك لا تعتبر هذه النسخة مضمونة لجمع الجواهر أو لاختيار المستوى 2 قبل المستوى 1. أوقف التحكم فوراً إذا ظهرت نقرات غير متوقعة. لا يوجد تجاوز لـ Play Protect.");
        footer.setTextSize(12);
        footer.setTextColor(0xFF64748B);
        root.addView(footer);
        setContentView(root);
    }

    private void addButton(LinearLayout root, String label, android.view.View.OnClickListener listener) {
        Button button = new Button(this);
        button.setText(label);
        button.setOnClickListener(listener);
        root.addView(button);
    }

    @Override protected void onResume() {
        super.onResume();
        if (!receiverRegistered) {
            IntentFilter filter = new IntentFilter();
            filter.addAction("com.gemscout.OCR_RESULT");
            filter.addAction("com.gemscout.MAP_CANDIDATES");
            filter.addAction("com.gemscout.MAP_SWEEP_STATUS");
            filter.addAction("com.gemscout.MARCH_FLEET_STATUS");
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
        status.setText("طلبنا إيقاف تحليل الشاشة. تأكد من اختفاء إشعار GemScout ومؤشر مشاركة الشاشة.");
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
        status.setText("تمت الموافقة. رجع للعبة خلال 5 ثوانٍ.");
    }

    private void analyzeLastCapture() {
        File capture = new File(getFilesDir(), "latest_capture.jpg");
        if (!capture.exists()) {
            status.setText("ما كايناش صورة محفوظة. وافق على مشاركة الشاشة أولاً.");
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