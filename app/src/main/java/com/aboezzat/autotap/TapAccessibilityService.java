package com.aboezzat.autotap;

import android.accessibilityservice.AccessibilityService;
import android.accessibilityservice.GestureDescription;
import android.graphics.Path;
import android.view.accessibility.AccessibilityEvent;

public class TapAccessibilityService extends AccessibilityService {
    public static volatile TapAccessibilityService instance;
    public static volatile String foregroundPackage = "";
    @Override protected void onServiceConnected() { super.onServiceConnected(); instance=this; }
    @Override public void onAccessibilityEvent(AccessibilityEvent event) {
        if (event != null && event.getPackageName() != null) {
            String incoming = event.getPackageName().toString();
            if (!"com.aboezzat.autotap".equals(incoming)) foregroundPackage = incoming;
        }
    }

    public boolean isTikTokForeground() {
        try {
            android.view.accessibility.AccessibilityNodeInfo root = getRootInActiveWindow();
            if (root != null) {
                CharSequence name = root.getPackageName();
                if (name != null && !"com.aboezzat.autotap".contentEquals(name)) foregroundPackage = name.toString();
                root.recycle();
            }
        } catch (Exception ignored) {}
        String p = foregroundPackage == null ? "" : foregroundPackage.toLowerCase(java.util.Locale.ROOT);
        return p.contains("musically") || p.contains("trill");
    }
    @Override public void onInterrupt() {}
    @Override public void onDestroy() { if(instance==this) instance=null; super.onDestroy(); }
    public boolean tapTikTokLike(float x, float y, GestureResultCallback callback) {
        if (!isTikTokForeground()) return false;
        return tap(x, y, callback);
    }
    public boolean tap(float x,float y, GestureResultCallback callback) {
        Path path=new Path(); path.moveTo(x,y);
        GestureDescription gesture=new GestureDescription.Builder()
                .addStroke(new GestureDescription.StrokeDescription(path,0,75)).build();
        return dispatchGesture(gesture, callback, null);
    }
    public boolean tap(float x,float y) { return tap(x,y,null); }
}
