package com.gemscout.rok;

import android.accessibilityservice.AccessibilityService;
import android.view.accessibility.AccessibilityEvent;
import android.util.Log;

/**
 * Minimal, opt-in accessibility foundation.
 * This prototype observes event types only; it does not click or control the game.
 */
public class GameAccessibilityService extends AccessibilityService {
    private static final String TAG = "GemScout";

    @Override public void onAccessibilityEvent(AccessibilityEvent event) {
        if (event == null) return;
        Log.d(TAG, "Accessibility event type=" + event.getEventType());
    }

    @Override public void onInterrupt() {
        Log.i(TAG, "Accessibility service interrupted");
    }
}
