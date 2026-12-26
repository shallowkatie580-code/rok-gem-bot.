package com.gemscout.rok;

import android.app.Notification;
import android.app.NotificationChannel;
import android.app.NotificationManager;
import android.app.Service;
import android.content.Context;
import android.content.Intent;
import android.content.pm.ServiceInfo;
import android.graphics.Bitmap;
import android.graphics.PixelFormat;
import android.hardware.display.DisplayManager;
import android.hardware.display.VirtualDisplay;
import android.media.Image;
import android.media.ImageReader;
import android.media.projection.MediaProjection;
import android.media.projection.MediaProjectionManager;
import android.os.Build;
import android.os.Handler;
import android.os.IBinder;
import android.os.Looper;
import android.os.SystemClock;
import android.util.DisplayMetrics;
import android.view.WindowManager;
import com.google.mlkit.vision.common.InputImage;
import com.google.mlkit.vision.text.TextRecognition;
import com.google.mlkit.vision.text.TextRecognizer;
import com.google.mlkit.vision.text.latin.TextRecognizerOptions;
import java.io.File;
import java.io.FileOutputStream;
import java.nio.ByteBuffer;
import java.util.List;

/** User-consented foreground screen sampler; local-only, no game input. */
public class ScreenCaptureService extends Service {
    public static final String ACTION_STOP = "com.gemscout.STOP_CAPTURE";
    public static final String EXTRA_RESULT_CODE = "result_code";
    public static final String EXTRA_RESULT_DATA = "result_data";
    private static final String CHANNEL_ID = "gemscout_capture";
    private static final long SAMPLE_INTERVAL_MS = 3000L;
    private MediaProjection projection;
    private VirtualDisplay virtualDisplay;
    private ImageReader imageReader;
    private long lastSavedAt;
    private int framesSaved;
    private boolean analyzing;
    private TextRecognizer recognizer;
    private int[] previousMapLuma;

    @Override public int onStartCommand(Intent intent, int flags, int startId) {
        if (intent != null && ACTION_STOP.equals(intent.getAction())) {
            stopCapture();
            return START_NOT_STICKY;
        }
        if (projection != null) return START_NOT_STICKY;
        createNotificationChannel();
        if (recognizer == null) recognizer = TextRecognition.getClient(TextRecognizerOptions.DEFAULT_OPTIONS);
        startForegroundCompat(buildNotification("في انتظار أول صورة من اللعبة"));
        if (intent == null || !intent.hasExtra(EXTRA_RESULT_DATA)) {
            stopSelf();
            return START_NOT_STICKY;
        }
        int resultCode = intent.getIntExtra(EXTRA_RESULT_CODE, 0);
        Intent resultData = intent.getParcelableExtra(EXTRA_RESULT_DATA);
        MediaProjectionManager manager = (MediaProjectionManager) getSystemService(Context.MEDIA_PROJECTION_SERVICE);
        projection = manager.getMediaProjection(resultCode, resultData);
        if (projection == null) {
            stopSelf();
            return START_NOT_STICKY;
        }
        projection.registerCallback(new MediaProjection.Callback() {
            @Override public void onStop() {
                releaseCapture();
                stopForeground(true);
                stopSelf();
            }
        }, new Handler(Looper.getMainLooper()));

        DisplayMetrics metrics = new DisplayMetrics();
        WindowManager wm = (WindowManager) getSystemService(WINDOW_SERVICE);
        if (Build.VERSION.SDK_INT >= 30) {
            android.view.WindowMetrics bounds = wm.getMaximumWindowMetrics();
            metrics.widthPixels = bounds.getBounds().width();
            metrics.heightPixels = bounds.getBounds().height();
            metrics.densityDpi = getResources().getDisplayMetrics().densityDpi;
        } else {
            wm.getDefaultDisplay().getRealMetrics(metrics);
        }
        imageReader = ImageReader.newInstance(metrics.widthPixels, metrics.heightPixels, PixelFormat.RGBA_8888, 3);
        imageReader.setOnImageAvailableListener(reader -> saveSample(reader, metrics), new Handler(Looper.getMainLooper()));
        new Handler(Looper.getMainLooper()).postDelayed(() -> {
            if (projection == null || imageReader == null) return;
            try {
                virtualDisplay = projection.createVirtualDisplay("GemScoutLive",
                        metrics.widthPixels, metrics.heightPixels, metrics.densityDpi,
                        DisplayManager.VIRTUAL_DISPLAY_FLAG_AUTO_MIRROR,
                        imageReader.getSurface(), null, null);
            } catch (RuntimeException error) {
                android.util.Log.e("GemScout", "Unable to start projection", error);
                stopCapture();
            }
        }, 5000L);
        return START_NOT_STICKY;
    }

    private void publishMapCandidates(Bitmap frame) {
        Bitmap small = Bitmap.createScaledBitmap(frame,
                Math.max(1, frame.getWidth() / 2), Math.max(1, frame.getHeight() / 2), true);
        try {
            int width = small.getWidth(), height = small.getHeight();
            int[] pixels = new int[width * height];
            small.getPixels(pixels, 0, width, 0, 0, width, height);
            List<GemMapMarkerDetector.Candidate> candidates =
                    GemMapMarkerDetector.detect(pixels, width, height, 40);
            Intent event = new Intent("com.gemscout.MAP_CANDIDATES");
            event.setPackage(getPackageName());
            event.putExtra("candidate_count", candidates.size());
            int n = Math.min(5, candidates.size());
            int[] centers = new int[n * 2];
            float[] scores = new float[n];
            for (int i = 0; i < n; i++) {
                centers[i * 2] = candidates.get(i).centerX * 2;
                centers[i * 2 + 1] = candidates.get(i).centerY * 2;
                scores[i] = candidates.get(i).confidence;
            }
            event.putExtra("candidate_centers", centers);
            event.putExtra("frame_width", frame.getWidth());
            event.putExtra("frame_height", frame.getHeight());
            event.putExtra("candidate_scores", scores);
            if (!candidates.isEmpty()) event.putExtra("best_confidence", candidates.get(0).confidence);
            sendBroadcast(event);
        } finally {
            if (small != frame) small.recycle();
        }
    }


    /**
     * Estimates coherent camera translation by matching a downsampled luminance
     * map against the previous frame. A global translation is required; isolated
     * animation/noise should not pass merely because many pixels changed.
     */
    private void publishMapMotion(Bitmap frame) {
        final int cols = 48, rows = 28, maxShift = 5;
        final float left = 0.10f, top = 0.16f, spanX = 0.80f, spanY = 0.68f;
        int[] current = new int[cols * rows];
        for (int gy = 0; gy < rows; gy++) {
            int y = Math.min(frame.getHeight() - 1,
                    Math.max(0, Math.round(frame.getHeight() * (top + spanY * (gy + 0.5f) / rows))));
            for (int gx = 0; gx < cols; gx++) {
                int x = Math.min(frame.getWidth() - 1,
                        Math.max(0, Math.round(frame.getWidth() * (left + spanX * (gx + 0.5f) / cols))));
                int color = frame.getPixel(x, y);
                int r = (color >> 16) & 255, g = (color >> 8) & 255, b = color & 255;
                current[gy * cols + gx] = (r * 299 + g * 587 + b * 114) / 1000;
            }
        }
        if (previousMapLuma != null && previousMapLuma.length == current.length) {
            int baseline = motionSad(previousMapLuma, current, cols, rows, 0, 0);
            int best = Integer.MAX_VALUE, bestDx = 0, bestDy = 0;
            for (int dy = -maxShift; dy <= maxShift; dy++) {
                for (int dx = -maxShift; dx <= maxShift; dx++) {
                    if (dx == 0 && dy == 0) continue;
                    int score = motionSad(previousMapLuma, current, cols, rows, dx, dy);
                    if (score < best) { best = score; bestDx = dx; bestDy = dy; }
                }
            }
            float improvement = baseline <= 0 ? 0f : (baseline - best) / (float) baseline;
            boolean translated = (Math.abs(bestDx) + Math.abs(bestDy) >= 1)
                    && improvement >= 0.16f && best <= 48;
            Intent event = new Intent("com.gemscout.MAP_MOTION");
            event.setPackage(getPackageName());
            event.putExtra("motion_detected", translated);
            event.putExtra("baseline_error", baseline);
            event.putExtra("matched_error", best);
            event.putExtra("match_improvement", improvement);
            event.putExtra("motion_dx_cells", bestDx);
            event.putExtra("motion_dy_cells", bestDy);
            event.putExtra("capture_elapsed_ms", SystemClock.elapsedRealtime());
            sendBroadcast(event);
        }
        previousMapLuma = current;
    }

    private int motionSad(int[] previous, int[] current, int width, int height,
                          int dx, int dy) {
        int total = 0, samples = 0;
        int marginX = Math.abs(dx), marginY = Math.abs(dy);
        for (int y = marginY; y < height - marginY; y++) {
            int cy = y + dy;
            for (int x = marginX; x < width - marginX; x++) {
                int cx = x + dx;
                total += Math.abs(previous[y * width + x] - current[cy * width + cx]);
                samples++;
            }
        }
        return samples == 0 ? Integer.MAX_VALUE : total / samples;
    }

    private void saveSample(ImageReader reader, DisplayMetrics metrics) {
        long now = SystemClock.elapsedRealtime();
        if (now - lastSavedAt < SAMPLE_INTERVAL_MS) {
            Image discard = null;
            try { discard = reader.acquireLatestImage(); }
            finally { if (discard != null) discard.close(); }
            return;
        }
        Image image = null;
        Bitmap padded = null;
        Bitmap frame = null;
        try {
            image = reader.acquireLatestImage();
            if (image == null) return;
            Image.Plane plane = image.getPlanes()[0];
            ByteBuffer buffer = plane.getBuffer();
            int pixelStride = plane.getPixelStride();
            int rowStride = plane.getRowStride();
            int rowPadding = rowStride - pixelStride * metrics.widthPixels;
            padded = Bitmap.createBitmap(metrics.widthPixels + rowPadding / pixelStride,
                    metrics.heightPixels, Bitmap.Config.ARGB_8888);
            padded.copyPixelsFromBuffer(buffer);
            frame = Bitmap.createBitmap(padded, 0, 0, metrics.widthPixels, metrics.heightPixels);
            File output = new File(getFilesDir(), "latest_capture.jpg");
            try (FileOutputStream stream = new FileOutputStream(output)) {
                frame.compress(Bitmap.CompressFormat.JPEG, 82, stream);
            }
            lastSavedAt = now;
            framesSaved++;
            publishMapMotion(frame);
            publishMapCandidates(frame);
            if (!analyzing && recognizer != null) {
                analyzing = true;
                Bitmap ocrBitmap = frame.copy(Bitmap.Config.ARGB_8888, false);
                InputImage input = InputImage.fromBitmap(ocrBitmap, 0);
                recognizer.process(input)
                        .addOnSuccessListener(result -> {
                            GemMineOcrAnalyzer.Observation found = GemMineOcrAnalyzer.parse(result.getText());
                            String summary = found.isGemDeposit
                                    ? "منجم جواهر مستوى " + found.level + " — المتبقي " + found.reserves
                                    : "مراقبة نشطة — لم يتم تأكيد نافذة منجم";
                            NotificationManager manager = (NotificationManager) getSystemService(NOTIFICATION_SERVICE);
                            manager.notify(7, buildNotification(summary + " | عينات: " + framesSaved));
                            Intent detected = new Intent("com.gemscout.OCR_RESULT");
                            detected.setPackage(getPackageName());
                            detected.putExtra("ocr_text", result.getText());
                            detected.putExtra("gem_level", found.level);
                            detected.putExtra("gem_reserves", found.reserves);
                            detected.putExtra("capture_elapsed_ms", now);
                            sendBroadcast(detected);
                        })
                        .addOnFailureListener(error -> android.util.Log.e("GemScout", "OCR failed", error))
                        .addOnCompleteListener(task -> {
                            analyzing = false;
                            ocrBitmap.recycle();
                        });
            }
            NotificationManager nm = (NotificationManager) getSystemService(NOTIFICATION_SERVICE);
            nm.notify(7, buildNotification("مراقبة محلية نشطة — عينات محفوظة: " + framesSaved));
        } catch (Exception error) {
            android.util.Log.e("GemScout", "Frame sampling failed", error);
        } finally {
            if (frame != null) frame.recycle();
            if (padded != null) padded.recycle();
            if (image != null) image.close();
        }
    }

    private Notification buildNotification(String message) {
        return new Notification.Builder(this, CHANNEL_ID)
                .setContentTitle("GemScout — التقاط مستمر")
                .setContentText(message)
                .setSmallIcon(android.R.drawable.ic_menu_camera)
                .setOngoing(true).build();
    }
    private void startForegroundCompat(Notification notification) {
        if (Build.VERSION.SDK_INT >= 29)
            startForeground(7, notification, ServiceInfo.FOREGROUND_SERVICE_TYPE_MEDIA_PROJECTION);
        else startForeground(7, notification);
    }
    private void createNotificationChannel() {
        if (Build.VERSION.SDK_INT >= 26) {
            NotificationChannel channel = new NotificationChannel(CHANNEL_ID, "Screen capture",
                    NotificationManager.IMPORTANCE_LOW);
            ((NotificationManager) getSystemService(NOTIFICATION_SERVICE)).createNotificationChannel(channel);
        }
    }
    private void stopCapture() {
        releaseCapture();
        stopForeground(true);
        stopSelf();
    }
    private void releaseCapture() {
        if (virtualDisplay != null) { virtualDisplay.release(); virtualDisplay = null; }
        if (imageReader != null) { imageReader.setOnImageAvailableListener(null, null); imageReader.close(); imageReader = null; }
        if (projection != null) { MediaProjection p = projection; projection = null; p.stop(); }
        previousMapLuma = null;
    }
    @Override public void onDestroy() {
        releaseCapture();
        if (recognizer != null) { recognizer.close(); recognizer = null; }
        super.onDestroy();
    }
    @Override public IBinder onBind(Intent intent) { return null; }
}