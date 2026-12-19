package com.aboezzat.autotap;

import android.app.Activity;
import android.content.Intent;
import android.net.Uri;
import android.os.Bundle;
import android.provider.Settings;
import android.view.Gravity;
import android.view.View;
import android.widget.Button;
import android.widget.LinearLayout;
import android.widget.TextView;

public class MainActivity extends Activity {
    private int dp(float v) { return (int)(v * getResources().getDisplayMetrics().density + .5f); }
    @Override public void onCreate(Bundle b) {
        super.onCreate(b);
        LinearLayout root = new LinearLayout(this); root.setOrientation(1); root.setPadding(dp(24),dp(36),dp(24),dp(24)); root.setGravity(Gravity.CENTER_HORIZONTAL);
        root.setBackgroundColor(0xFF101820);
        TextView title = new TextView(this); title.setText("AboAdam Auto Tap"); title.setTextColor(0xFFFFD166); title.setTextSize(26); title.setGravity(Gravity.CENTER); root.addView(title);
        TextView info = new TextView(this); info.setText("نقرات عائمة متعددة النقاط\nحدد نقاط الضغط واسحبها للمكان المطلوب، ثم ابدأ التشغيل."); info.setTextColor(0xFFFFFFFF); info.setTextSize(16); info.setGravity(Gravity.CENTER); info.setPadding(0,dp(22),0,dp(22)); root.addView(info);
        Button accessibility = button("تفعيل خدمة النقر"); root.addView(accessibility);
        accessibility.setOnClickListener(v -> startActivity(new Intent(Settings.ACTION_ACCESSIBILITY_SETTINGS)));
        Button overlay = button("السماح بالظهور فوق التطبيقات"); root.addView(overlay);
        overlay.setOnClickListener(v -> { if (!Settings.canDrawOverlays(this)) startActivity(new Intent(Settings.ACTION_MANAGE_OVERLAY_PERMISSION, Uri.parse("package:"+getPackageName()))); else startOverlay(); });
        Button start = button("تشغيل الفقاعة العائمة"); root.addView(start); start.setOnClickListener(v -> { if (Settings.canDrawOverlays(this)) startOverlay(); else startActivity(new Intent(Settings.ACTION_MANAGE_OVERLAY_PERMISSION, Uri.parse("package:"+getPackageName()))); });
        TextView foot = new TextView(this); foot.setText("الاستخدام للاختبار والأتمتة المصرّح بها فقط."); foot.setTextColor(0xFFB8C5D1); foot.setTextSize(12); foot.setPadding(0,dp(24),0,0); root.addView(foot);
        setContentView(root);
    }
    private Button button(String s) { Button b=new Button(this); b.setText(s); b.setAllCaps(false); b.setTextColor(0xFFFFFFFF); b.setBackgroundTintList(android.content.res.ColorStateList.valueOf(0xFF176B87)); LinearLayout.LayoutParams p=new LinearLayout.LayoutParams(-1,-2); p.bottomMargin=dp(12); b.setLayoutParams(p); return b; }
    private void startOverlay() { try { startService(new Intent(this, OverlayService.class)); } catch(Exception ignored) {} }
}
