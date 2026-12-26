package com.gemscout.rok;

import android.accessibilityservice.AccessibilityService;
import android.accessibilityservice.GestureDescription;
import android.content.BroadcastReceiver;
import android.content.Context;
import android.content.Intent;
import android.content.IntentFilter;
import android.graphics.Path;
import android.os.Build;
import android.os.Handler;
import android.os.Looper;
import android.os.SystemClock;
import android.view.accessibility.AccessibilityEvent;
import android.view.accessibility.AccessibilityNodeInfo;
import java.util.Locale;
import java.util.ArrayList;
import java.util.List;

/**
 * Optional, user-enabled game helper. It only acts inside the official RoK package.
 * A red marker is merely a tap proposal; OCR must confirm a free gem deposit
 * before Gather is clicked. March is clicked only on the subsequent panel.
 */
public class GemScoutAccessibilityService extends AccessibilityService {
    private static final String GAME_PACKAGE = "com.lilithgame.roc.gp";
    private static final int IDLE=0, WAIT_POPUP=1, WAIT_MARCH=2;
    private static final String ACTION_ARM = "com.gemscout.ARM_AUTOMATION";
    private static final String ACTION_START_SWEEP = "com.gemscout.START_MAP_SWEEP";
    private static final String ACTION_STOP_SWEEP = "com.gemscout.STOP_MAP_SWEEP";
    private boolean sweepActive;
    private boolean sweepPending;
    private int frameWidth, frameHeight;
    private java.util.List<MapSweepPlanner.Swipe> sweepGestures =
            java.util.Collections.emptyList();
    private int sweepIndex;
    private boolean awaitingCameraMotion;
    private long gestureAcceptedAt;
    private int accumulatedMapDx, accumulatedMapDy;
    private final List<SweepCandidate> sweepCandidates = new ArrayList<>();

    private static final class SweepCandidate {
        float x, y, confidence;
        int sightings;
        SweepCandidate(float px, float py, float score) {
            x=px; y=py; confidence=score; sightings=1;
        }
    }
    private boolean armed;
    private int state=IDLE;
    private final MarchFleetController fleet = new MarchFleetController();
    private MarchFleetPlanner.Assignment pendingAssignment;
    private int nextMineReservationId;
    private static final long MARCH_OBSERVATION_TTL_MS = 15000L;
    private long lastTapAt;
    private int lastX=-1, lastY=-1;
    private long lastMineTapAt;
    private final Handler handler = new Handler(Looper.getMainLooper());
    private BroadcastReceiver receiver;

    @Override protected void onServiceConnected() {
        super.onServiceConnected();
        receiver = new BroadcastReceiver() {
            @Override public void onReceive(Context context, Intent intent) {
                if ("com.gemscout.MAP_CANDIDATES".equals(intent.getAction())) {
                    frameWidth = intent.getIntExtra("frame_width", frameWidth);
                    frameHeight = intent.getIntExtra("frame_height", frameHeight);
                    if (sweepActive) {
                        if (!awaitingCameraMotion) collectSweepCandidates(intent);
                    } else {
                        tryCandidate(intent);
                    }
                } else if ("com.gemscout.OCR_RESULT".equals(intent.getAction())) {
                    confirmMine(intent.getStringExtra("ocr_text"), intent.getLongExtra("capture_elapsed_ms", 0L));
                } else if ("com.gemscout.MAP_MOTION".equals(intent.getAction())) {
                    confirmCameraMotion(intent);
                } else if (ACTION_START_SWEEP.equals(intent.getAction())) {
                    startMapSweep();
                } else if (ACTION_STOP_SWEEP.equals(intent.getAction())) {
                    stopMapSweep("تم إيقاف مسح الخريطة.");
                } else if (ACTION_ARM.equals(intent.getAction())) {
                    armed=true;
                    state=IDLE;
                } else if ("com.gemscout.STOP_AUTOMATION".equals(intent.getAction())) {
                    armed=false;
                    state=IDLE;
                    stopMapSweep("تم إيقاف المسح والتفاعل.");
                }
            }
        };
        IntentFilter filter = new IntentFilter();
        filter.addAction("com.gemscout.MAP_CANDIDATES");
        filter.addAction("com.gemscout.MAP_MOTION");
        filter.addAction(ACTION_START_SWEEP);
        filter.addAction(ACTION_STOP_SWEEP);
        filter.addAction("com.gemscout.OCR_RESULT");
        filter.addAction("com.gemscout.STOP_AUTOMATION");
        filter.addAction(ACTION_ARM);
        if (Build.VERSION.SDK_INT >= 33) registerReceiver(receiver, filter, Context.RECEIVER_NOT_EXPORTED);
        else registerReceiver(receiver, filter);
    }

    private boolean gameIsForeground() {
        AccessibilityNodeInfo root=getRootInActiveWindow();
        if(root==null) return false;
        CharSequence pkg=root.getPackageName();
        return pkg!=null && GAME_PACKAGE.contentEquals(pkg);
    }

    private void tryCandidate(Intent intent) {
        if(!armed || sweepActive || state!=IDLE || !gameIsForeground()) return;
        int[] centers=intent.getIntArrayExtra("candidate_centers");
        float[] scores=intent.getFloatArrayExtra("candidate_scores");
        int fw=intent.getIntExtra("frame_width",0), fh=intent.getIntExtra("frame_height",0);
        if(centers==null || centers.length<2 || scores==null || scores.length==0 || fw<=0 || fh<=0) return;
        // Walk ranked proposals until an unvisited central-map candidate is found.
        // The detector is experimental; the popup OCR gate below is mandatory before Gather.
        int pairs=Math.min(scores.length, centers.length/2);
        long now=SystemClock.elapsedRealtime();
        for(int i=0;i<pairs;i++) {
            int x=centers[i*2], y=centers[i*2+1];
            if(scores[i]<0.72f || x<fw*0.15f || x>fw*0.85f || y<fh*0.18f || y>fh*0.82f) continue;
            if(lastX>=0 && now-lastMineTapAt<25000 && Math.abs(x-lastX)<90 && Math.abs(y-lastY)<90) continue;
            lastX=x; lastY=y; lastMineTapAt=now;
            state=WAIT_POPUP;
            lastTapAt=now;
            Path path=new Path(); path.moveTo(x,y);
            GestureDescription gesture=new GestureDescription.Builder()
                    .addStroke(new GestureDescription.StrokeDescription(path,0,90)).build();
            boolean sent=dispatchGesture(gesture,null,null);
            if(!sent) { state=IDLE; continue; }
            handler.postDelayed(() -> {
                if(state==WAIT_POPUP && SystemClock.elapsedRealtime()-lastTapAt>=6500) state=IDLE;
            },6800);
            return;
        }
    }


    /**
     * Stores red-region proposals in a shared relative map frame. These are
     * deliberately labelled proposals, not confirmed gem mines.
     */
    private void collectSweepCandidates(Intent intent) {
        int[] centers = intent.getIntArrayExtra("candidate_centers");
        float[] scores = intent.getFloatArrayExtra("candidate_scores");
        int fw = intent.getIntExtra("frame_width", 0);
        int fh = intent.getIntExtra("frame_height", 0);
        if (centers == null || scores == null || fw <= 0 || fh <= 0) return;
        int count = Math.min(scores.length, centers.length / 2);
        for (int i = 0; i < count; i++) {
            if (scores[i] < 0.72f) continue;
            int px = centers[i * 2], py = centers[i * 2 + 1];
            if (px < fw * 0.15f || px > fw * 0.85f
                    || py < fh * 0.18f || py > fh * 0.82f) continue;
            float gx = ((px / (float) fw) - 0.10f) / 0.80f * 48f - accumulatedMapDx;
            float gy = ((py / (float) fh) - 0.16f) / 0.68f * 28f - accumulatedMapDy;
            SweepCandidate match = null;
            for (SweepCandidate existing : sweepCandidates) {
                float ddx = existing.x - gx, ddy = existing.y - gy;
                if (ddx * ddx + ddy * ddy <= 2.25f) { match = existing; break; }
            }
            if (match == null) {
                if (sweepCandidates.size() < 250)
                    sweepCandidates.add(new SweepCandidate(gx, gy, scores[i]));
            } else {
                match.x = (match.x * match.sightings + gx) / (match.sightings + 1);
                match.y = (match.y * match.sightings + gy) / (match.sightings + 1);
                match.confidence = Math.max(match.confidence, scores[i]);
                match.sightings++;
            }
        }
    }

    private void startMapSweep() {
        if (sweepActive) return;
        if (!gameIsForeground()) {
            sweepPending = true;
            publishSweepStatus("طلب المسح محفوظ. جارٍ انتظار رجوعك إلى Rise of Kingdoms...");
            return;
        }
        sweepPending = false;
        if (frameWidth <= 0 || frameHeight <= 0) {
            publishSweepStatus("في انتظار أول صورة للشاشة؛ ابدأ مراقبة الشاشة ثم أعد المحاولة.");
            return;
        }
        // Conservative 3x3 sweep with 62% viewport overlap to keep each camera shift trackable; map must already be open.
        sweepGestures = MapSweepPlanner.createSwipes(
                frameWidth, frameHeight, 3, 3, 0.12f, 0.62f);
        if (sweepGestures.isEmpty()) {
            publishSweepStatus("تعذر إعداد مسار آمن لمسح الخريطة.");
            return;
        }
        state = IDLE;
        sweepIndex = 0;
        accumulatedMapDx = 0;
        accumulatedMapDy = 0;
        sweepCandidates.clear();
        sweepActive = true;
        publishSweepStatus("بدأ مسح الخريطة: 1 من " + sweepGestures.size()
                + " سحبات. تأكد أن نافذة الخريطة مفتوحة.");
        performNextSweepGesture();
    }

    private void performNextSweepGesture() {
        if (!sweepActive) return;
        if (!gameIsForeground()) {
            stopMapSweep("توقف المسح لأن اللعبة لم تعد في المقدمة.");
            return;
        }
        if (sweepIndex >= sweepGestures.size()) {
            sweepActive = false;
            publishSweepStatus("اكتمل مسار " + sweepGestures.size()
                    + " سحبات؛ تأكد اتجاه حركة الكاميرا بعد كل سحبة، وجُمعت "
                    + sweepCandidates.size() + " نقاط حمراء مرشحة بإحداثيات نسبية. هاد النقاط ماشي مناجم مؤكدة.");
            return;
        }
        MapSweepPlanner.Swipe swipe = sweepGestures.get(sweepIndex);
        Path path = new Path();
        path.moveTo(swipe.startX, swipe.startY);
        path.lineTo(swipe.endX, swipe.endY);
        GestureDescription gesture = new GestureDescription.Builder()
                .addStroke(new GestureDescription.StrokeDescription(path, 0, 550))
                .build();
        boolean accepted = dispatchGesture(gesture, new GestureResultCallback() {
            @Override public void onCompleted(GestureDescription description) {
                if (!sweepActive) return;
                awaitingCameraMotion = true;
                gestureAcceptedAt = SystemClock.elapsedRealtime();
                publishSweepStatus("قبل Android السحبة " + (sweepIndex + 1)
                        + "؛ كننتظر دليل بصري على تحرك الخريطة...");
                handler.postDelayed(() -> {
                    if (sweepActive && awaitingCameraMotion) {
                        awaitingCameraMotion = false;
                        stopMapSweep("لم يظهر تغير بصري كافٍ بعد السحبة "
                                + (sweepIndex + 1) + ". أوقفت المسح لتجنب اعتبار الكاميرا تحركت بلا دليل.");
                    }
                }, 6500);

            }
            @Override public void onCancelled(GestureDescription description) {
                stopMapSweep("ألغى Android إحدى السحبات؛ تم إيقاف المسح.");
            }
        }, handler);
        if (!accepted) stopMapSweep("رفض Android تنفيذ السحبة؛ تم إيقاف المسح.");
    }


    private void confirmCameraMotion(Intent intent) {
        if (!sweepActive || !awaitingCameraMotion) return;
        long capturedAt = intent.getLongExtra("capture_elapsed_ms", 0L);
        if (capturedAt < gestureAcceptedAt) return;
        if (!intent.getBooleanExtra("motion_detected", false)) return;
        int dx = intent.getIntExtra("motion_dx_cells", 0);
        int dy = intent.getIntExtra("motion_dy_cells", 0);
        MapSweepPlanner.Swipe expected = sweepGestures.get(sweepIndex);
        boolean directionMatches = MapSweepPlanner.matchesSwipeDirection(expected, dx, dy);
        if (!directionMatches) {
            publishSweepStatus("بان تغيّر فالصورة ولكن اتجاه الانتقال ما مطابقش للسحبة "
                    + (sweepIndex + 1) + "؛ ما غاديش نحسبها ناجحة حتى يبان الاتجاه الصحيح.");
            return;
        }
        awaitingCameraMotion = false;
        sweepIndex++;
        accumulatedMapDx += dx;
        accumulatedMapDy += dy;
        float improvement = intent.getFloatExtra("match_improvement", 0f);
        publishSweepStatus("تأكد انتقال الصورة بالاتجاه المنتظر بعد السحبة " + sweepIndex
                + " من " + sweepGestures.size() + " (الإزاحة التراكمية بالعينة: "
                + accumulatedMapDx + "," + accumulatedMapDy + "؛ تحسن المطابقة: "
                + Math.round(improvement * 100f) + "%). هاد إحداثيات نسبية للشاشة وليست إحداثيات العالم.");
        handler.postDelayed(() -> performNextSweepGesture(), 1100);
    }

    private void stopMapSweep(String message) {
        boolean wasActive = sweepActive || sweepPending;
        sweepActive = false;
        sweepPending = false;
        awaitingCameraMotion = false;
        sweepGestures = java.util.Collections.emptyList();
        sweepIndex = 0;
        if (wasActive) publishSweepStatus(message);
    }

    private void publishSweepStatus(String message) {
        getSharedPreferences("gemscout_state", MODE_PRIVATE).edit()
                .putString("map_sweep_status", message).apply();
        Intent event = new Intent("com.gemscout.MAP_SWEEP_STATUS");
        event.setPackage(getPackageName());
        event.putExtra("status", message);
        sendBroadcast(event);
    }

    private void confirmMine(String raw, long capturedAt) {
        long receivedAt = SystemClock.elapsedRealtime();
        // Only trust a frame captured after the tap; reject stale or delayed OCR.
        if (state != WAIT_POPUP || capturedAt < lastTapAt
                || receivedAt - capturedAt > 6500L || capturedAt > receivedAt + 1000L) return;
        observeMarchesFromUi(getRootInActiveWindow());
        GemMineOcrAnalyzer.Observation mine = GemMineOcrAnalyzer.parse(raw);
        if (!mine.isGemDeposit || (mine.level != 2 && mine.level != 1)
                || !mine.gathererKnown || !mine.free || mine.reserves <= 0) {
            state = IDLE;
            return;
        }
        if (!gameIsForeground()) { state = IDLE; return; }
        List<MineCandidate> oneMine = new ArrayList<>();
        int mineReservationId = nextMineReservationId++;
        for (int i = 0; i < mineReservationId; i++) oneMine.add(null);
        oneMine.add(new MineCandidate(mine.level, false, mine.confidence, 0f));
        List<MarchFleetPlanner.Assignment> plan = fleet.plan(oneMine,
                SystemClock.elapsedRealtime(), MARCH_OBSERVATION_TTL_MS, 0.80f);
        if (plan.isEmpty()) {
            state = IDLE;
            publishFleetStatus("ما نقدرش نرسل: ما لقيتش مسيرة حالتها متاحة ومؤكدة فواجهة اللعبة.");
            return;
        }
        pendingAssignment = plan.get(0);
        boolean clicked = clickExact(getRootInActiveWindow(), "gather");
        if (!clicked) clicked = clickExact(getRootInActiveWindow(), "جمع");
        if (clicked) {
            state = WAIT_MARCH;
            handler.postDelayed(() -> { if (state == WAIT_MARCH) state = IDLE; }, 10000);
        } else state = IDLE;
    }

    @Override public void onAccessibilityEvent(AccessibilityEvent event) {
        if (event == null) return;
        if (sweepPending && gameIsForeground()) {
            startMapSweep();
            return;
        }
        if(event.getEventType()!=AccessibilityEvent.TYPE_WINDOW_STATE_CHANGED
                && event.getEventType()!=AccessibilityEvent.TYPE_WINDOW_CONTENT_CHANGED
                && event.getEventType()!=AccessibilityEvent.TYPE_VIEW_CLICKED) return;
        AccessibilityNodeInfo root = getRootInActiveWindow();
        observeMarchesFromUi(root);
        if(sweepActive || state!=WAIT_MARCH || !gameIsForeground()) return;
        boolean clicked = clickExact(root,"march") || clickExact(root,"انطلاق") || clickExact(root,"مسير");
        if (clicked && pendingAssignment != null) {
            boolean recorded = fleet.confirmDispatch(pendingAssignment,
                    SystemClock.elapsedRealtime(), MARCH_OBSERVATION_TTL_MS);
            publishFleetStatus(recorded
                    ? "تسجل ضغط إرسال المسيرة " + pendingAssignment.marchId + ". ننتظر تأكيد حالتها من واجهة اللعبة."
                    : "ضغطنا زر الانطلاق ولكن لم نقدر نثبت حجز المسيرة؛ التوقف آمن.");
            pendingAssignment = null;
            state=IDLE;
        }
    }

    private void observeMarchesFromUi(AccessibilityNodeInfo root) {
        if (root == null) return;
        StringBuilder visible = new StringBuilder();
        appendVisibleText(root, visible);
        long now = SystemClock.elapsedRealtime();
        for (int id = 1; id <= MarchFleetPlanner.MAX_MARCHES; id++) {
            MarchFleetPlanner.MarchState observed = MarchUiStateParser.parseOne(visible.toString(), id);
            if (observed != MarchFleetPlanner.MarchState.UNKNOWN)
                fleet.updateState(id, observed, now);
        }
    }

    private void appendVisibleText(AccessibilityNodeInfo node, StringBuilder out) {
        if (node == null) return;
        CharSequence value = node.getText(), description = node.getContentDescription();
        if (value != null && value.length() > 0) out.append(value).append("\n");
        if (description != null && description.length() > 0) out.append(description).append("\n");
        for (int i = 0; i < node.getChildCount(); i++) appendVisibleText(node.getChild(i), out);
    }

    private void publishFleetStatus(String message) {
        getSharedPreferences("gemscout_state", MODE_PRIVATE).edit()
                .putString("march_fleet_status", message).apply();
        Intent event = new Intent("com.gemscout.MARCH_FLEET_STATUS");
        event.setPackage(getPackageName());
        event.putExtra("status", message);
        sendBroadcast(event);
    }

    private boolean clickExact(AccessibilityNodeInfo node,String wanted) {
        if(node==null) return false;
        CharSequence text=node.getText();
        CharSequence desc=node.getContentDescription();
        boolean match=(text!=null && wanted.equals(text.toString().trim().toLowerCase(Locale.ROOT)))
                || (desc!=null && wanted.equals(desc.toString().trim().toLowerCase(Locale.ROOT)));
        if(match) {
            // Game buttons often expose a non-clickable text child inside a clickable parent.
            AccessibilityNodeInfo target=node;
            while(target!=null) {
                if(target.isEnabled() && target.isClickable())
                    return target.performAction(AccessibilityNodeInfo.ACTION_CLICK);
                target=target.getParent();
            }
        }
        for(int i=0;i<node.getChildCount();i++) {
            if(clickExact(node.getChild(i),wanted)) return true;
        }
        return false;
    }

    @Override public void onInterrupt() { state=IDLE; armed=false; stopMapSweep("انقطعت خدمة الوصول؛ توقف المسح."); }
    @Override public void onDestroy() {
        if(receiver!=null) { try { unregisterReceiver(receiver); } catch(Exception ignored) {} }
        handler.removeCallbacksAndMessages(null);
        super.onDestroy();
    }
}