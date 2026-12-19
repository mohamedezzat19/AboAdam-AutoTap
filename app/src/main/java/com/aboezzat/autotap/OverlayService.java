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
    private WindowManager wm; private LinearLayout panel; private TextView status;
    private final Handler handler=new Handler(Looper.getMainLooper());
    private final ArrayList<Point> points=new ArrayList<>();
    private final SecureRandom random=new SecureRandom();
    private boolean running=false;
    private int roundCount=0, index=0, maxLimit=200, previousRoundCount=-1;
    private long minDelay=250,maxDelay=850;
    private WindowManager.LayoutParams panelLp;
    private EditText maxInput;
    private static class Point { float x,y; View view; }
    private int dp(float v){return (int)(v*getResources().getDisplayMetrics().density+.5f);}
    @Override public void onCreate(){super.onCreate();wm=(WindowManager)getSystemService(WINDOW_SERVICE);startForeground(7,notification());showPanel();}
    private Notification notification(){
        String channel="autotap_run";
        if(Build.VERSION.SDK_INT>=26){NotificationChannel c=new NotificationChannel(channel,"Auto Tap",NotificationManager.IMPORTANCE_LOW);((NotificationManager)getSystemService(NOTIFICATION_SERVICE)).createNotificationChannel(c);}
        return new Notification.Builder(this,channel).setContentTitle("AboAdam Auto Tap").setContentText("الفقاعة العائمة جاهزة").setSmallIcon(android.R.drawable.ic_media_play).build();
    }
    private TextView text(String s,int size){TextView t=new TextView(this);t.setText(s);t.setTextSize(size);t.setTextColor(0xFFFFFFFF);t.setGravity(Gravity.CENTER);return t;}
    private Button btn(String s){Button b=new Button(this);b.setText(s);b.setAllCaps(false);return b;}
    private void showPanel(){
        panel=new LinearLayout(this);panel.setOrientation(1);panel.setPadding(dp(10),dp(8),dp(10),dp(8));panel.setBackgroundColor(0xEE17232D);
        TextView head=text("AboAdam Auto Tap",17);head.setTextColor(0xFFFFD166);panel.addView(head);
        status=text("جاهز — أضف نقطة واسحبها للمكان المطلوب",12);panel.addView(status);
        LinearLayout settings=new LinearLayout(this);settings.setGravity(Gravity.CENTER_VERTICAL);
        TextView label=text("الحد الأقصى للنقرات:",13);settings.addView(label,new LinearLayout.LayoutParams(0,-2,1));
        maxInput=new EditText(this);maxInput.setSingleLine(true);maxInput.setInputType( android.text.InputType.TYPE_CLASS_NUMBER);maxInput.setText("200");maxInput.setTextColor(0xFFFFFFFF);maxInput.setHintTextColor(0xFFBBBBBB);maxInput.setHint("1 - 99999");maxInput.setSelectAllOnFocus(true);
        settings.addView(maxInput,new LinearLayout.LayoutParams(dp(105),dp(46)));panel.addView(settings);
        LinearLayout row=new LinearLayout(this);
        Button add=btn("＋ نقطة");add.setOnClickListener(v->addPoint());row.addView(add,new LinearLayout.LayoutParams(0,-2,1));
        Button apply=btn("حفظ الحد");apply.setOnClickListener(v->applyLimit());row.addView(apply,new LinearLayout.LayoutParams(0,-2,1));
        Button start=btn("ابدأ الحظ");start.setOnClickListener(v->{applyLimit();if(maxLimit>0)startTaps();});row.addView(start,new LinearLayout.LayoutParams(0,-2,1));
        Button stop=btn("إيقاف");stop.setOnClickListener(v->stopTaps());row.addView(stop,new LinearLayout.LayoutParams(0,-2,1));panel.addView(row);
        Button close=btn("إغلاق الفقاعة");close.setOnClickListener(v->stopSelf());panel.addView(close);
        panelLp=new WindowManager.LayoutParams(-1,dp(240),Build.VERSION.SDK_INT>=26?WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY:WindowManager.LayoutParams.TYPE_PHONE,WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE,PixelFormat.TRANSLUCENT);
        panelLp.gravity=Gravity.TOP|Gravity.CENTER_HORIZONTAL;panelLp.y=dp(50);wm.addView(panel,panelLp);addPoint();
    }
    private void applyLimit(){
        String raw=maxInput.getText().toString().trim();
        try{int value=Integer.parseInt(raw);if(value<1||value>99999)throw new NumberFormatException();maxLimit=value;status.setText("تم حفظ الحد الأقصى: "+maxLimit+" — أقل عدد 1");}
        catch(Exception e){status.setText("أدخل رقمًا من 1 إلى 99999");}
    }
    private int rollCount(){
        if(maxLimit<=1)return 1;
        int chosen=1+random.nextInt(maxLimit);
        if(chosen==previousRoundCount)chosen=chosen==maxLimit?chosen-1:chosen+1;
        previousRoundCount=chosen;return chosen;
    }
    private void addPoint(){
        Point p=new Point();p.x=getResources().getDisplayMetrics().widthPixels/2f;p.y=getResources().getDisplayMetrics().heightPixels/2f;points.add(p);
        TextView dot=text(""+points.size(),14);dot.setBackgroundColor(0xCCF4A261);p.view=dot;
        WindowManager.LayoutParams lp=new WindowManager.LayoutParams(dp(48),dp(48),Build.VERSION.SDK_INT>=26?WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY:WindowManager.LayoutParams.TYPE_PHONE,WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE|WindowManager.LayoutParams.FLAG_LAYOUT_NO_LIMITS,PixelFormat.TRANSLUCENT);
        lp.gravity=Gravity.TOP|Gravity.LEFT;lp.x=(int)p.x;lp.y=(int)p.y;
        dot.setOnTouchListener(new View.OnTouchListener(){float sx,sy;int ox,oy;public boolean onTouch(View v,MotionEvent e){if(e.getAction()==0){sx=e.getRawX();sy=e.getRawY();ox=lp.x;oy=lp.y;return true;}if(e.getAction()==1||e.getAction()==2){lp.x=ox+(int)(e.getRawX()-sx);lp.y=oy+(int)(e.getRawY()-sy);p.x=lp.x+dp(24);p.y=lp.y+dp(24);wm.updateViewLayout(v,lp);return true;}return true;}});
        wm.addView(dot,lp);status.setText("النقاط: "+points.size()+" — اسحب الدوائر لمواضع النقر");
    }
    private void startTaps(){
        if(running)return;if(TapAccessibilityService.instance==null){status.setText("فعّل خدمة النقر من إعدادات إمكانية الوصول أولاً");return;}
        if(points.isEmpty())addPoint();
        roundCount=rollCount();index=0;running=true;
        status.setText("🎲 الحظ اختار "+roundCount+" ضغطة — جارٍ التشغيل");scheduleTap();
    }
    private void scheduleTap(){
        if(!running)return;
        if(index>=roundCount){running=false;status.setText("اكتملت الجولة: "+roundCount+" ضغطة. اضغط ابدأ الحظ لجولة جديدة.");return;}
        Point p=points.get(random.nextInt(points.size()));TapAccessibilityService s=TapAccessibilityService.instance;
        if(s!=null)s.tap(p.x,p.y);
        index++;status.setText("الجولة: "+index+" / "+roundCount+" ضغطة");
        long delay=minDelay+(long)(random.nextDouble()*(maxDelay-minDelay+1));handler.postDelayed(this::scheduleTap,delay);
    }
    private void stopTaps(){running=false;handler.removeCallbacksAndMessages(null);status.setText("تم الإيقاف");}
    @Override public int onStartCommand(Intent i,int f,int id){return START_STICKY;}
    @Override public void onDestroy(){stopTaps();try{if(panel!=null)wm.removeView(panel);for(Point p:points)if(p.view!=null)wm.removeView(p.view);}catch(Exception ignored){}super.onDestroy();}
    @Override public IBinder onBind(Intent i){return null;}
}