package com.aboezzat.autotap;

import android.app.*;
import android.content.*;
import android.graphics.PixelFormat;
import android.os.*;
import android.view.*;
import android.view.inputmethod.InputMethodManager;
import android.widget.*;
import java.security.SecureRandom;
import java.util.*;

public class OverlayService extends Service {
    private WindowManager wm;
    private final Handler handler = new Handler(Looper.getMainLooper());
    private final ArrayList<Point> points = new ArrayList<>();
    private final SecureRandom random = new SecureRandom();
    private boolean running = false, panelVisible = false;
    private int maxLimit = 20, repeatLimit = 10, currentRound = 0, roundCount = 0, tapIndex = 0, previousRoundCount = -1;
    private View bubble, panel;\n    private TextView bubblePlay;
    private TextView status;
    private EditText maxInput, repeatInput;
    private WindowManager.LayoutParams bubbleLp, panelLp;

    private static class Point { float x, y; View view; }
    private int dp(float v) { return (int)(v * getResources().getDisplayMetrics().density + .5f); }
    private int overlayType() { return Build.VERSION.SDK_INT >= 26 ? WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY : WindowManager.LayoutParams.TYPE_PHONE; }

    @Override public void onCreate() {
        super.onCreate();
        wm = (WindowManager)getSystemService(WINDOW_SERVICE);
        startForeground(7, notification());
        showBubble();
    }

    private Notification notification() {
        String channel = "autotap_run";
        if (Build.VERSION.SDK_INT >= 26) {
            NotificationChannel c = new NotificationChannel(channel, "Auto Tap", NotificationManager.IMPORTANCE_LOW);
            ((NotificationManager)getSystemService(NOTIFICATION_SERVICE)).createNotificationChannel(c);
        }
        return new Notification.Builder(this, channel)
                .setContentTitle("AboAdam Auto Tap").setContentText("زر التحكم العائم جاهز")
                .setSmallIcon(android.R.drawable.ic_media_play).build();
    }

    private TextView label(String value, int size) {
        TextView t = new TextView(this); t.setText(value); t.setTextSize(size);
        t.setTextColor(0xFFFFFFFF); t.setGravity(Gravity.CENTER); return t;
    }
    private Button button(String value) {
        Button b = new Button(this); b.setText(value); b.setAllCaps(false); return b;
    }

    private void showBubble() {
        LinearLayout handle=new LinearLayout(this);
        handle.setOrientation(LinearLayout.VERTICAL);
        handle.setGravity(Gravity.CENTER);
        android.graphics.drawable.GradientDrawable shell=new android.graphics.drawable.GradientDrawable();
        shell.setColor(0xE61A2935); shell.setCornerRadius(dp(28)); shell.setStroke(dp(1),0xFFFFD166);
        handle.setBackground(shell);
        bubblePlay=label("▶",20);
        android.graphics.drawable.GradientDrawable playBg=new android.graphics.drawable.GradientDrawable();
        playBg.setShape(android.graphics.drawable.GradientDrawable.OVAL); playBg.setColor(0xFF176B87);
        bubblePlay.setBackground(playBg);
        TextView menu=label("⋮",22);
        android.graphics.drawable.GradientDrawable menuBg=new android.graphics.drawable.GradientDrawable();
        menuBg.setShape(android.graphics.drawable.GradientDrawable.OVAL); menuBg.setColor(0xFF34495E);
        menu.setBackground(menuBg);
        LinearLayout.LayoutParams child=new LinearLayout.LayoutParams(dp(46),dp(46));
        child.setMargins(0,dp(3),0,dp(3));
        handle.addView(bubblePlay,child); handle.addView(menu,new LinearLayout.LayoutParams(dp(46),dp(46)));
        bubble=handle;
        bubbleLp=new WindowManager.LayoutParams(dp(54),dp(104),overlayType(),
                WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE|WindowManager.LayoutParams.FLAG_LAYOUT_NO_LIMITS,
                PixelFormat.TRANSLUCENT);
        bubbleLp.gravity=Gravity.TOP|Gravity.RIGHT; bubbleLp.x=dp(4); bubbleLp.y=dp(170);
        handle.setOnTouchListener(new View.OnTouchListener(){
            float sx,sy; int ox,oy; boolean moved;
            public boolean onTouch(View v,MotionEvent e){
                if(e.getAction()==MotionEvent.ACTION_DOWN){sx=e.getRawX();sy=e.getRawY();ox=bubbleLp.x;oy=bubbleLp.y;moved=false;return true;}
                if(e.getAction()==MotionEvent.ACTION_MOVE){
                    if(Math.abs(e.getRawX()-sx)>dp(6)||Math.abs(e.getRawY()-sy)>dp(6)) moved=true;
                    if(moved){bubbleLp.x=Math.max(0,ox+(int)(sx-e.getRawX()));bubbleLp.y=Math.max(0,oy+(int)(e.getRawY()-sy));wm.updateViewLayout(bubble,bubbleLp);}
                    return true;
                }
                if(e.getAction()==MotionEvent.ACTION_UP&&!moved){
                    float localY=e.getY();
                    if(localY<dp(52)){if(running)stopTaps();else startTaps();}
                    else togglePanel();
                    return true;
                }
                return true;
            }
        });
        wm.addView(bubble,bubbleLp);
    }

