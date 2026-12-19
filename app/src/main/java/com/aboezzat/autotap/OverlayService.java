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
    private boolean running = false, panelVisible = false, liveMode = false;
    private int liveTapsPerSecond = 10, liveDurationSeconds = 30, liveTapCount = 0;
    private long liveStartedAt = 0;
    private int maxLimit = 20, repeatLimit = 10, currentRound = 0, roundCount = 0, tapIndex = 0, previousRoundCount = -1;
    private View bubble, panel;
    private TextView bubblePlay, status;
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
                .setContentTitle("AboAdam Auto Tap").setContentText("زر التحكم الجانبي جاهز")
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
        handle.addView(bubblePlay,child);
        handle.addView(menu,new LinearLayout.LayoutParams(dp(46),dp(46)));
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
                    if(e.getY()<dp(52)){if(running)stopTaps();else startTaps();}
                    else togglePanel();
                    return true;
                }
                return true;
            }
        });
        wm.addView(bubble,bubbleLp);
    }

    private void togglePanel() { if (panelVisible) hidePanel(); else showPanel(); }
    private void showPanel() {
        if (panelVisible) return;
        LinearLayout box = new LinearLayout(this); box.setOrientation(LinearLayout.VERTICAL);
        box.setPadding(dp(12),dp(10),dp(12),dp(10)); box.setBackgroundColor(0xF21A2935);
        TextView title=label("AboAdam Auto Tap",17); title.setTextColor(0xFFFFD166); box.addView(title);
        status=label(running ? "التشغيل مستمر" : "جاهز — اضغط ▶ للتشغيل",12); box.addView(status);
        box.addView(label("أقصى ضغطات عشوائية في الجولة",12));
        maxInput=new EditText(this); maxInput.setSingleLine(true); maxInput.setInputType(android.text.InputType.TYPE_CLASS_NUMBER);
        maxInput.setText(String.valueOf(maxLimit)); maxInput.setTextColor(0xFFFFFFFF); maxInput.setHintTextColor(0xFFCCCCCC);
        box.addView(maxInput,new LinearLayout.LayoutParams(-1,dp(44)));
        box.addView(label("عدد الجولات المتكررة",12));
        repeatInput=new EditText(this); repeatInput.setSingleLine(true); repeatInput.setInputType(android.text.InputType.TYPE_CLASS_NUMBER);
        repeatInput.setText(String.valueOf(repeatLimit)); repeatInput.setTextColor(0xFFFFFFFF);
        box.addView(repeatInput,new LinearLayout.LayoutParams(-1,dp(44)));
        box.addView(label("الوضع العادي: جولات ونقاط متعددة",11));
        Button liveSpeed=button("سرعة تكبيس LIVE: "+liveTapsPerSecond+" ضغطة/ث");
        liveSpeed.setOnClickListener(v->{
            int[] speeds={1,2,3,5,7,10};
            int next=0;
            for(int i=0;i<speeds.length;i++) if(speeds[i]==liveTapsPerSecond) next=(i+1)%speeds.length;
            liveTapsPerSecond=speeds[next];
            liveSpeed.setText("سرعة تكبيس LIVE: "+liveTapsPerSecond+" ضغطة/ث");
        });
        box.addView(liveSpeed);
        Button liveDuration=button("مدة جلسة LIVE: "+liveDurationSeconds+" ثانية");
        liveDuration.setOnClickListener(v->{ liveDurationSeconds=liveDurationSeconds==15?30:(liveDurationSeconds==30?60:15); liveDuration.setText("مدة جلسة LIVE: "+liveDurationSeconds+" ثانية"); });
        box.addView(liveDuration);
        Button liveStart=button("❤️ بدء تكبيس TikTok LIVE");
        liveStart.setOnClickListener(v->startLiveTaps()); box.addView(liveStart);
        LinearLayout actions=new LinearLayout(this);
        Button add=button("＋ نقطة"); add.setOnClickListener(v->addPoint()); actions.addView(add,new LinearLayout.LayoutParams(0,-2,1));
        Button remove=button("حذف آخر نقطة"); remove.setOnClickListener(v->removeLastPoint()); actions.addView(remove,new LinearLayout.LayoutParams(0,-2,1));
        Button start=button("تشغيل"); start.setOnClickListener(v->{ if(readSettings()){hidePanel();startTaps();} }); actions.addView(start,new LinearLayout.LayoutParams(0,-2,1));
        Button stop=button("إيقاف"); stop.setOnClickListener(v->stopTaps()); actions.addView(stop,new LinearLayout.LayoutParams(0,-2,1));
        box.addView(actions);
        Button clear=button("مسح كل النقاط"); clear.setOnClickListener(v->clearPoints()); box.addView(clear);
        Button close=button("إخفاء"); close.setOnClickListener(v->hidePanel()); box.addView(close);
        Button exit=button("إغلاق الفقاعة والتطبيق"); exit.setOnClickListener(v->{stopTaps();hidePanel();stopSelf();}); box.addView(exit);
        panel=box;
        panelLp=new WindowManager.LayoutParams(dp(310),WindowManager.LayoutParams.WRAP_CONTENT,overlayType(),
                WindowManager.LayoutParams.FLAG_NOT_TOUCH_MODAL,PixelFormat.TRANSLUCENT);
        panelLp.gravity=Gravity.TOP|Gravity.RIGHT; panelLp.x=dp(14); panelLp.y=bubbleLp.y+dp(110);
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
        android.graphics.drawable.GradientDrawable d=new android.graphics.drawable.GradientDrawable();
        d.setShape(android.graphics.drawable.GradientDrawable.OVAL); d.setColor(0xCCF4A261); dot.setBackground(d); p.view=dot;
        WindowManager.LayoutParams lp=new WindowManager.LayoutParams(dp(42),dp(42),overlayType(),
                WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE|WindowManager.LayoutParams.FLAG_LAYOUT_NO_LIMITS,PixelFormat.TRANSLUCENT);
        lp.gravity=Gravity.TOP|Gravity.LEFT; lp.x=(int)p.x; lp.y=(int)p.y;
        dot.setOnTouchListener(new View.OnTouchListener(){
            float sx,sy; int ox,oy;
            public boolean onTouch(View v,MotionEvent e){
                if(e.getAction()==MotionEvent.ACTION_DOWN){sx=e.getRawX();sy=e.getRawY();ox=lp.x;oy=lp.y;return true;}
                if(e.getAction()==MotionEvent.ACTION_MOVE){lp.x=ox+(int)(e.getRawX()-sx);lp.y=oy+(int)(e.getRawY()-sy);p.x=lp.x+dp(21);p.y=lp.y+dp(21);wm.updateViewLayout(v,lp);return true;}
                return true;
            }
        });
        wm.addView(dot,lp); refreshPointLabels();
        if(status!=null) status.setText("تمت إضافة نقطة. اسحب الدائرة لموضع النقر.");
    }

    private void refreshPointLabels() {
        for(int i=0;i<points.size();i++) if(points.get(i).view instanceof TextView)
            ((TextView)points.get(i).view).setText(String.valueOf(i+1));
    }
    private void removePoint(Point p) {
        if(p==null||!points.contains(p)) return;
        try { if(p.view!=null) wm.removeView(p.view); } catch(Exception ignored) {}
        points.remove(p); refreshPointLabels();
        if(status!=null) status.setText("تم حذف النقطة. المتبقي: "+points.size());
    }
    private void removeLastPoint() {
        if(!points.isEmpty()) removePoint(points.get(points.size()-1));
        else if(status!=null) status.setText("لا توجد نقاط لحذفها");
    }
    private void clearPoints() {
        for(Point p:new ArrayList<>(points)) { try { if(p.view!=null) wm.removeView(p.view); } catch(Exception ignored) {} }
        points.clear();
        if(status!=null) status.setText("تم مسح كل نقاط النقر");
    }

    private int rollCount() {
        if(maxLimit<=1) return 1;
        int chosen=1+random.nextInt(maxLimit);
        if(chosen==previousRoundCount) chosen=chosen==maxLimit?chosen-1:chosen+1;
        previousRoundCount=chosen; return chosen;
    }

    private void startLiveTaps() {
        if (running) stopTaps();
        TapAccessibilityService service=TapAccessibilityService.instance;
        if(service==null) {
            if(status!=null) status.setText("فعّل خدمة إمكانية الوصول أولاً من الشاشة الرئيسية");
            return;
        }
        if(!service.isTikTokForeground()) {
            if(status!=null) status.setText("افتح TikTok LIVE أولاً ثم ارجع للفقاعة");
            return;
        }
        if(points.isEmpty()) {
            addPoint();
            if(status!=null) status.setText("اسحب النقطة إلى زر القلب في اللايف، ثم اضغط بدء تكبيس LIVE مرة أخرى");
            return;
        }
        running=true; liveMode=true; liveTapCount=0; liveStartedAt=System.currentTimeMillis();
        updateBubble(true);
        if(status!=null) status.setText("تكبيس LIVE يعمل — "+liveTapsPerSecond+" ضغطة/ث، حد الجلسة "+liveDurationSeconds+" ثانية");
        liveTapTick();
    }

    private void liveTapTick() {
        if(!running || !liveMode) return;
        TapAccessibilityService service=TapAccessibilityService.instance;
        if(service==null || !service.isTikTokForeground()) {
            stopTaps();
            if(status!=null) status.setText("توقف تلقائيًا: خرجت من TikTok LIVE");
            return;
        }
        long elapsed=System.currentTimeMillis()-liveStartedAt;
        if(elapsed>=liveDurationSeconds*1000L) {
            stopTaps();
            if(status!=null) status.setText("انتهت جلسة LIVE — إجمالي الضغطات: "+liveTapCount);
            return;
        }
        Point p=points.get(0);
        boolean accepted=service.tapTikTokLike(p.x,p.y,new TapAccessibilityService.GestureResultCallback() {
            @Override public void onCompleted(android.accessibilityservice.GestureDescription gesture) {
                if(!running || !liveMode) return;
                liveTapCount++;
                if(status!=null && panelVisible) status.setText("❤️ ضغطات الجلسة: "+liveTapCount+" — "+((System.currentTimeMillis()-liveStartedAt)/1000)+"/"+liveDurationSeconds+" ثانية");
                handler.postDelayed(OverlayService.this::liveTapTick,Math.max(0,(1000/liveTapsPerSecond)-50));
            }
            @Override public void onCancelled(android.accessibilityservice.GestureDescription gesture) {
                if(running && liveMode) {
                    if(status!=null && panelVisible) status.setText("إيماءة اتلغت بسبب لمسة خارجية — جاري استئناف التكبيس");
                    handler.postDelayed(OverlayService.this::liveTapTick,120);
                }
            }
        });
        if(!accepted) {
            stopTaps();
            if(status!=null) status.setText("لم تُقبل الضغطة: تأكد أن TikTok LIVE ظاهر وأن خدمة إمكانية الوصول مفعّلة.");
        }
    }

    private void startTaps() {
        if(running) return;
        if(TapAccessibilityService.instance==null) {
            if(status!=null) status.setText("فعّل خدمة النقر من إعدادات إمكانية الوصول أولاً");
            showPanel(); return;
        }
        if(points.isEmpty()) addPoint();
        running=true; updateBubble(true); currentRound=0; runRound();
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
        if(tapIndex>=roundCount) { handler.postDelayed(this::runRound,700); return; }
        Point p=points.get(random.nextInt(points.size()));
        TapAccessibilityService s=TapAccessibilityService.instance;
        if(s==null) { stopTaps(); return; }
        boolean accepted=s.tap(p.x,p.y,new TapAccessibilityService.GestureResultCallback() {
            @Override public void onCompleted(android.accessibilityservice.GestureDescription gesture) {
                if(!running || liveMode) return;
                tapIndex++;
                if(status!=null && panelVisible) status.setText("الجولة "+currentRound+"/"+repeatLimit+" — "+tapIndex+"/"+roundCount);
                long delay=333+random.nextInt(168);
                handler.postDelayed(OverlayService.this::scheduleTap,delay);
            }
            @Override public void onCancelled(android.accessibilityservice.GestureDescription gesture) {
                if(running && !liveMode) {
                    if(status!=null && panelVisible) status.setText("تم اعتراض نقرة — استكمال الجولة تلقائيًا");
                    handler.postDelayed(OverlayService.this::scheduleTap,120);
                }
            }
        });
        if(!accepted) {
            stopTaps();
            if(status!=null) status.setText("تعذر إرسال النقرة. تحقق من خدمة إمكانية الوصول.");
        }
    }

    private void updateBubble(boolean active) {
        if(bubblePlay!=null) bubblePlay.setText(active?"Ⅱ":"▶");
    }
    private void stopTaps() {
        running=false; liveMode=false; handler.removeCallbacksAndMessages(null); updateBubble(false);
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
