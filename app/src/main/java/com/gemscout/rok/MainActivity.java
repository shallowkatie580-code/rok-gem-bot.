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

public class MainActivity extends Activity {
    private static final int REQUEST_CAPTURE = 41;
    private TextView status;
    private TextView mapStatus;
    private TextView marchStatus;
    private boolean receiverRegistered;
    private final BroadcastReceiver liveResults = new BroadcastReceiver() {
        @Override public void onReceive(Context context, Intent intent) {
            if ("com.gemscout.OCR_RESULT".equals(intent.getAction())) {
                String raw = intent.getStringExtra("ocr_text");
                GemMineOcrAnalyzer.Observation observation = GemMineOcrAnalyzer.parse(raw);
                status.setText(observation.toDisplayText(raw));
            } else if ("com.gemscout.MARCH_FLEET_STATUS".equals(intent.getAction())) {
                String fleet = intent.getStringExtra("status");
                marchStatus.setText(fleet == null ? "حالة المسيرات غير متاحة حالياً." : fleet);
            } else if ("com.gemscout.MAP_CANDIDATES".equals(intent.getAction())) {
                int count = intent.getIntExtra("candidate_count", 0);
                float confidence = intent.getFloatExtra("best_confidence", 0f);
                int[] centers = intent.getIntArrayExtra("candidate_centers");
                StringBuilder positions = new StringBuilder();
                if (centers != null) {
                    for (int i = 0; i + 1 < centers.length; i += 2) {
                        if (i > 0) positions.append("؛ ");
                        positions.append("(").append(centers[i]).append(",").append(centers[i + 1]).append(")");
                    }
                }
                mapStatus.setText("تحليل بصري تجريبي: " + count
                        + " نقاط حمراء مرشحة" + (count > 0
                        ? " — أعلى ثقة " + Math.round(confidence * 100f) + "% — إحداثيات تقريبية: " + positions
                        : "") + ". الإحداثيات للتشخيص فقط وليست تأكيداً لمناجم.");
            } else if ("com.gemscout.MAP_SWEEP_STATUS".equals(intent.getAction())) {
                mapStatus.setText(intent.getStringExtra("status"));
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
        subtitle.setText("مساعد البحث عن مناجم الجواهر");
        subtitle.setTextSize(17);
        subtitle.setTextColor(0xFF475569);
        subtitle.setGravity(Gravity.CENTER);
        subtitle.setPadding(0, 8, 0, 20);
        root.addView(subtitle);

        status = new TextView(this);
        status.setText("الحالة: التحليل المحلي كيتفعل أثناء جلسة مشاركة الشاشة. افتح اللعبة ووافق على مشاركة الشاشة.");
        status.setTextSize(16);
        status.setTextColor(0xFF263238);
        status.setPadding(0, 18, 0, 12);
        root.addView(status);

        mapStatus = new TextView(this);
        mapStatus.setText("كاشف الخريطة التجريبي: في انتظار صورة اللعبة.");
        mapStatus.setTextSize(14);
        mapStatus.setTextColor(0xFF7C4A03);
        mapStatus.setPadding(0, 4, 0, 18);
        root.addView(mapStatus);

        marchStatus = new TextView(this);
        marchStatus.setText("المسيرات الخمسة: في انتظار قراءة الحالات من واجهة اللعبة.");
        marchStatus.setTextSize(14);
        marchStatus.setTextColor(0xFF1E3A5F);
        marchStatus.setPadding(0, 4, 0, 18);
        root.addView(marchStatus);

        Button capture = new Button(this);
        capture.setText("بدء المراقبة التلقائية بموافقة Android");
        capture.setOnClickListener(v -> requestScreenCapture());
        root.addView(capture);

        Button startSweep = new Button(this);
        startSweep.setText("بدء مسح الخريطة (3×3)");
        startSweep.setOnClickListener(v -> {
            Intent sweep = new Intent("com.gemscout.START_MAP_SWEEP");
            sweep.setPackage(getPackageName());
            sendBroadcast(sweep);
            mapStatus.setText("تم حفظ طلب المسح. غادي نرجعك للعبة؛ خاص الخريطة تكون محلولة وخدمة الوصول مفعّلة.");
            Intent game = getPackageManager().getLaunchIntentForPackage("com.lilithgame.roc.gp");
            if (game != null) startActivity(game);
            else mapStatus.setText("ما لقيتش Rise of Kingdoms. حل اللعبة يدوياً ثم أعد المحاولة.");
        });
        root.addView(startSweep);

        Button stopSweep = new Button(this);
        stopSweep.setText("إيقاف مسح الخريطة");
        stopSweep.setOnClickListener(v -> {
            Intent sweep = new Intent("com.gemscout.STOP_MAP_SWEEP");
            sweep.setPackage(getPackageName());
            sendBroadcast(sweep);
        });
        root.addView(stopSweep);

        Button stop = new Button(this);
        stop.setText("إيقاف المراقبة");
        stop.setOnClickListener(v -> stopMonitoring());
        root.addView(stop);

        Button accessibility = new Button(this);
        accessibility.setText("فتح إعدادات خدمة الوصول");
        accessibility.setOnClickListener(v -> startActivity(new Intent(Settings.ACTION_ACCESSIBILITY_SETTINGS)));
        root.addView(accessibility);

        Button armAutomation = new Button(this);
        armAutomation.setText("تسليح التفاعل التجريبي (غير موصى به)");
        armAutomation.setOnClickListener(v -> {
            Intent arm = new Intent("com.gemscout.ARM_AUTOMATION");
            arm.setPackage(getPackageName());
            sendBroadcast(arm);
            status.setText("تم إرسال طلب تسليح التفاعل. لا تستعمله على حسابك الرئيسي: كاشف الخريطة غير موثوق وقد يضغط على هدف خاطئ.");
        });
        root.addView(armAutomation);

        Button analyze = new Button(this);
        analyze.setText("إعادة تحليل آخر صورة محفوظة");
        analyze.setOnClickListener(v -> analyzeLastCapture());
        root.addView(analyze);

        TextView footer = new TextView(this);
        footer.setText("\nأيقونة سون تزو خاصة بـGemScout. التحليل محلي. التفاعل معطّل افتراضياً حتى تضغط زر التسليح بشكل منفصل؛ وحتى بعد ذلك يبقى تجريبياً وغير مختبر وقد يضغط على هدف خاطئ. موافقة Android مطلوبة لكل جلسة التقاط وتفعيل خدمة الوصول يدوياً.");
        footer.setTextSize(13);
        footer.setTextColor(0xFF64748B);
        root.addView(footer);
        setContentView(root);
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
        String savedFleetStatus = getSharedPreferences("gemscout_state", MODE_PRIVATE)
                .getString("march_fleet_status", null);
        if (savedFleetStatus != null && !savedFleetStatus.isEmpty()) {
            marchStatus.setText(savedFleetStatus);
        }
        String savedSweepStatus = getSharedPreferences("gemscout_state", MODE_PRIVATE)
                .getString("map_sweep_status", null);
        if (savedSweepStatus != null && !savedSweepStatus.isEmpty()) {
            mapStatus.setText(savedSweepStatus);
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
        Intent sweepStop = new Intent("com.gemscout.STOP_MAP_SWEEP");
        sweepStop.setPackage(getPackageName());
        sendBroadcast(sweepStop);
        Intent automationStop = new Intent("com.gemscout.STOP_AUTOMATION");
        automationStop.setPackage(getPackageName());
        sendBroadcast(automationStop);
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
        status.setText("تمت الموافقة. رجع للعبة خلال 5 ثوانٍ. GemScout كيلتقط عينات كل 3 ثوانٍ ويحلل النصوص والمرشحات الحمراء محلياً.");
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