package com.aboezzat.autotap;

import android.app.Activity;
import android.content.Intent;
import android.net.Uri;
import android.os.Bundle;
import android.provider.Settings;
import android.view.Gravity;
import android.widget.Button;
import android.widget.LinearLayout;
import android.widget.TextView;

public class MainActivity extends Activity {
    private static final String LATEST_BUILD_URL = "https://github.com/mohamedezzat19/AboAdam-AutoTap/releases/latest/download/AboAdam-AutoTap.apk";
    private int dp(float v) { return (int)(v * getResources().getDisplayMetrics().density + .5f); }
    @Override public void onCreate(Bundle b) {
        super.onCreate(b);
        LinearLayout root = new LinearLayout(this); root.setOrientation(1); root.setPadding(dp(24),dp(36),dp(24),dp(24)); root.setGravity(Gravity.CENTER_HORIZONTAL);
        root.setBackgroundColor(0xFF101820);
        TextView title = new TextView(this); title.setText("AboAdam Auto Tap"); title.setTextColor(0xFFFFD166); title.setTextSize(26); title.setGravity(Gravity.CENTER); root.addView(title);
        TextView info = new TextView(this); info.setText("زر عائم صغير للتحكم. الوضع العادي للنقرات المتعددة، ووضع TikTok LIVE لتكبيس القلب بسرعة محدودة مع إيقاف تلقائي عند مغادرة تيك توك أو انتهاء الجلسة."); info.setTextColor(0xFFFFFFFF); info.setTextSize(15); info.setGravity(Gravity.CENTER); info.setPadding(0,dp(22),0,dp(22)); root.addView(info);
        Button accessibility = button("تفعيل خدمة النقر"); root.addView(accessibility);
        accessibility.setOnClickListener(v -> startActivity(new Intent(Settings.ACTION_ACCESSIBILITY_SETTINGS)));
        Button overlay = button("السماح بالظهور فوق التطبيقات"); root.addView(overlay);
        overlay.setOnClickListener(v -> { if (!Settings.canDrawOverlays(this)) startActivity(new Intent(Settings.ACTION_MANAGE_OVERLAY_PERMISSION, Uri.parse("package:"+getPackageName()))); else startOverlay(); });
        Button start = button("تشغيل الفقاعة العائمة"); root.addView(start);
        start.setOnClickListener(v -> { if (Settings.canDrawOverlays(this)) startOverlay(); else startActivity(new Intent(Settings.ACTION_MANAGE_OVERLAY_PERMISSION, Uri.parse("package:"+getPackageName()))); });
        Button openTikTok = button("فتح TikTok"); root.addView(openTikTok);
        openTikTok.setOnClickListener(v -> {
            Intent launch=getPackageManager().getLaunchIntentForPackage("com.zhiliaoapp.musically");
            if(launch==null) launch=getPackageManager().getLaunchIntentForPackage("com.ss.android.ugc.trill");
            if(launch!=null) startActivity(launch);
        });
        Button latest = button("تحميل أحدث نسخة مباشرة"); root.addView(latest);
        latest.setOnClickListener(v -> { try { Intent i=new Intent(Intent.ACTION_VIEW, Uri.parse(LATEST_BUILD_URL)); i.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK); startActivity(i); } catch(Exception ignored) {} });
        TextView note = new TextView(this); note.setText("اضغط تحميل أحدث نسخة وسيبدأ تنزيل ملف APK مباشرة من المتصفح. النسخة تجريبية وتحتاج حذف القديمة قبل تثبيتها حتى نجهز مفتاح توقيع ثابت."); note.setTextColor(0xFFB8C5D1); note.setTextSize(12); note.setGravity(Gravity.CENTER); note.setPadding(0,dp(14),0,0); root.addView(note);
        setContentView(root);
    }
    private Button button(String s) { Button b=new Button(this); b.setText(s); b.setAllCaps(false); b.setTextColor(0xFFFFFFFF); b.setBackgroundTintList(android.content.res.ColorStateList.valueOf(0xFF176B87)); LinearLayout.LayoutParams p=new LinearLayout.LayoutParams(-1,-2); p.bottomMargin=dp(12); b.setLayoutParams(p); return b; }
    private void startOverlay() { try { startService(new Intent(this, OverlayService.class)); } catch(Exception ignored) {} }
}
