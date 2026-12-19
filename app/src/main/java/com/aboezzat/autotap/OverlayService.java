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
    private View bubble, panel;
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
        TextView b = label("▶", 23);
        b.setBackgroundTintList(null);
        android.graphics.drawable.GradientDrawable bg = new android.graphics.drawable.GradientDrawable();
        bg.setShape(android.graphics.drawable.GradientDrawable.OVAL);
        bg.setColor(0xFF176B87); bg.setStroke(dp(2), 0xFFFFD166); b.setBackground(bg);
        bubble = b;
        bubbleLp = new WindowManager.LayoutParams(dp(60), dp(60), overlayType(),
                WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE | WindowManager.LayoutParams.FLAG_LAYOUT_NO_LIMITS,
                PixelFormat.TRANSLUCENT);
        bubbleLp.gravity = Gravity.TOP | Gravity.RIGHT; bubbleLp.x = dp(14); bubbleLp.y = dp(150);
        b.setOnTouchListener(new View.OnTouchListener() {
            float sx, sy; int ox, oy; long down;
            public boolean onTouch(View v, MotionEvent e) {
                if (e.getAction() == MotionEvent.ACTION_DOWN) {
                    sx=e.getRawX(); sy=e.getRawY(); ox=bubbleLp.x; oy=bubbleLp.y; down=System.currentTimeMillis(); return true;
                }
                if (e.getAction() == MotionEvent.ACTION_MOVE) {
                    bubbleLp.x=Math.max(0, ox+(int)(sx-e.getRawX()));
                    bubbleLp.y=Math.max(0, oy+(int)(e.getRawY()-sy));
                    wm.updateViewLayout(bubble,bubbleLp); return true;
                }
                if (e.getAction() == MotionEvent.ACTION_UP) {
                    if (Math.abs(e.getRawX()-sx)<dp(8) && Math.abs(e.getRawY()-sy)<dp(8)) togglePanel();
                    return true;
                }
                return true;
            }
        });
        wm.addView(bubble, bubbleLp);
    }

    private void togglePanel() { if (panelVisible) hidePanel(); else showPanel(); }
    private void showPanel() {
        if (panelVisible) return;
        LinearLayout box = new LinearLayout(this); box.setOrientation(LinearLayout.VERTICAL);
        box.setPadding(dp(12),dp(10),dp(12),dp(10)); box.setBackgroundColor(0xF21A2935);
        TextView title=label("AboAdam Auto Tap",17); title.setTextColor(0xFFFFD166); box.addView(title);
        status=label(running ? "التشغيل مستمر" : "جاهز — اضغط ▶ للتشغيل",12); box.addView(status);
        box.addView(label("أقصى ضغطات عشوائية في الجولة",12));
        maxInput=new EditText(this); maxInput.setSingleLine(true); maxInput.setInputType( android.text.InputType.TYPE_CLASS_NUMBER);
        maxInput.setText(String.valueOf(maxLimit)); maxInput.setTextColor(0xFFFFFFFF); maxInput.setHintTextColor(0xFFCCCCCC);
        box.addView(maxInput,new LinearLayout.LayoutParams(-1,dp(44)));
        box.addView(label("عدد الجولات المتكررة",12));
        repeatInput=new EditText(this); repeatInput.setSingleLine(true); repeatInput.setInputType(android.text.InputType.TYPE_CLASS_NUMBER);
        repeatInput.setText(String.valueOf(repeatLimit)); repeatInput.setTextColor(0xFFFFFFFF);
        box.addView(repeatInput,new LinearLayout.LayoutParams(-1,dp(44)));
        box.addView(label("سرعة عشوائية: 2 إلى 3 ضغطات في الثانية",11));
        LinearLayout actions=new LinearLayout(this);
        Button add=button("＋ نقطة"); add.setOnClickListener(v->addPoint()); actions.addView(add,new LinearLayout.LayoutParams(0,-2,1));
        Button start=button("تشغيل"); start.setOnClickListener(v->{ if (readSettings()) { hidePanel(); startTaps(); }}); actions.addView(start,new LinearLayout.LayoutParams(0,-2,1));
        Button stop=button("إيقاف"); stop.setOnClickListener(v->stopTaps()); actions.addView(stop,new LinearLayout.LayoutParams(0,-2,1));
        box.addView(actions);
        Button close=button("إخفاء"); close.setOnClickListener(v->hidePanel()); box.addView(close);
        panel=box;
        panelLp=new WindowManager.LayoutParams(dp(292),WindowManager.LayoutParams.WRAP_CONTENT,overlayType(),
                WindowManager.LayoutParams.FLAG_NOT_TOUCH_MODAL,PixelFormat.TRANSLUCENT);
        panelLp.gravity=Gravity.TOP|Gravity.RIGHT; panelLp.x=dp(14); panelLp.y=bubbleLp.y+dp(70);
        panelLp.softInputMode=WindowManager.LayoutParams.SOFT_INPUT_ADJUST_RESIZE;
        wm.addView(panel,panelLp); panelVisible=true;
    }

    private void hidePanel() {
        if (!panelVisible) return;
        try { ((InputMethodManager)getSystemService(INPUT_METHOD_SERVICE)).hideSoftInputFromWindow(panel.getWindowToken(),0); wm.removeView(panel); } catch(Exception ignored) {}
        panel=null; panelVisible=false;
    }

    private boolean readSettings() {
        try {
            int m=Integer.parseInt(maxInput.getText().toString().trim());
            int r=Integer.parseInt(repeatInput.getText().toString().trim());
            if(m<1||m>99999||r<1||r>1000) throw new NumberFormatException();
            maxLimit=m; repeatLimit=r; return true;
        } catch(Exception e) {
            status.setText("أدخل الحد من 1 إلى 99999 والجولات من 1 إلى 1000");
            return false;
        }
    }

    private void addPoint() {
        Point p=new Point(); p.x=getResources().getDisplayMetrics().widthPixels/2f; p.y=getResources().getDisplayMetrics().heightPixels/2f; points.add(p);
        TextView dot=label(String.valueOf(points.size()),13);
        android.graphics.drawable.GradientDrawable d=new android.graphics.drawable.GradientDrawable(); d.setShape(android.graphics.drawable.GradientDrawable.OVAL); d.setColor(0xCCF4A261); dot.setBackground(d); p.view=dot;
        WindowManager.LayoutParams lp=new WindowManager.LayoutParams(dp(42),dp(42),overlayType(),
                WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE|WindowManager.LayoutParams.FLAG_LAYOUT_NO_LIMITS,PixelFormat.TRANSLUCENT);
        lp.gravity=Gravity.TOP|Gravity.LEFT; lp.x=(int)p.x; lp.y=(int)p.y;
        dot.setOnTouchListener(new View.OnTouchListener(){
            float sx,sy; int ox,oy;
            public boolean onTouch(View v,MotionEvent e){
                if(e.getAction()==0){sx=e.getRawX();sy=e.getRawY();ox=lp.x;oy=lp.y;return true;}
                if(e.getAction()==1||e.getAction()==2){lp.x=ox+(int)(e.getRawX()-sx);lp.y=oy+(int)(e.getRawY()-sy);p.x=lp.x+dp(21);p.y=lp.y+dp(21);wm.updateViewLayout(v,lp);return true;}
                return true;
            }
        });
        wm.addView(dot,lp);
        if(status!=null) status.setText("تمت إضافة نقطة. اسحب الدائرة لموضع النقر.");
    }

    private int rollCount() {
        if(maxLimit<=1) return 1;
        int chosen=1+random.nextInt(maxLimit);
        if(chosen==previousRoundCount) chosen=chosen==maxLimit?chosen-1:chosen+1;
        previousRoundCount=chosen; return chosen;
    }

    private void startTaps() {
        if(running) return;
        if(TapAccessibilityService.instance==null) {
            if(status!=null) status.setText("فعّل خدمة النقر من إعدادات إمكانية الوصول أولاً");
            showPanel(); return;
        }
        if(points.isEmpty()) addPoint();
        running=true; currentRound=0; runRound();
    }

    private void runRound() {
        if(!running) return;
        if(currentRound>=repeatLimit) {
            running=false; updateBubble(false);
            if(status!=null) status.setText("اكتملت كل الجولات: "+repeatLimit);
            return;
        }
        currentRound++; roundCount=rollCount(); tapIndex=0;
        if(status!=null) status.setText("الجولة "+currentRound+"/"+repeatLimit+" — "+roundCount+" ضغطات");
        scheduleTap();
    }

    private void scheduleTap() {
        if(!running) return;
        if(tapIndex>=roundCount) {
            handler.postDelayed(this::runRound,700);
            return;
        }
        Point p=points.get(random.nextInt(points.size()));
        TapAccessibilityService s=TapAccessibilityService.instance;
        if(s!=null) s.tap(p.x,p.y); else { stopTaps(); return; }
        tapIndex++;
        if(status!=null && panelVisible) status.setText("الجولة "+currentRound+"/"+repeatLimit+" — "+tapIndex+"/"+roundCount);
        long delay=333+random.nextInt(168);
        handler.postDelayed(this::scheduleTap,delay);
    }

    private void updateBubble(boolean active) {
        if(bubble instanceof TextView) ((TextView)bubble).setText(active?"Ⅱ":"▶");
    }
    private void stopTaps() {
        running=false; handler.removeCallbacksAndMessages(null); updateBubble(false);
        if(status!=null) status.setText("تم الإيقاف");
    }
    @Override public int onStartCommand(Intent i,int f,int id) { return START_STICKY; }
    @Override public void onDestroy() {
        stopTaps(); hidePanel();
        try { if(bubble!=null) wm.removeView(bubble); for(Point p:points) if(p.view!=null) wm.removeView(p.view); } catch(Exception ignored) {}
        super.onDestroy();
    }
    @Override public IBinder onBind(Intent i) { return null; }
}
