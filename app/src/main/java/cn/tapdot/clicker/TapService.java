package cn.tapdot.clicker;

import android.accessibilityservice.AccessibilityService;
import android.accessibilityservice.GestureDescription;
import android.app.KeyguardManager;
import android.content.BroadcastReceiver;
import android.content.Context;
import android.content.Intent;
import android.content.IntentFilter;
import android.content.res.Configuration;
import android.graphics.Path;
import android.graphics.Point;
import android.os.*;
import android.view.accessibility.AccessibilityEvent;
import android.widget.Toast;

public final class TapService extends AccessibilityService implements TapLoop.Port {
    static TapService current;
    static Runnable onChange;
    private final Handler main=new Handler(Looper.getMainLooper());
    private final TapLoop loop=new TapLoop(this);
    private FloatingPanel panel;
    private Ui ui;
    private String foreground;
    private Point position;
    private boolean registered;
    private Toast toast;
    private final BroadcastReceiver screen=new BroadcastReceiver() {
        @Override public void onReceive(Context context, Intent intent) { hide(); }
    };

    @Override protected void onServiceConnected() {
        super.onServiceConnected();
        ui=new Ui(this);
        current=this;
        if(!registered) {
            IntentFilter filter=new IntentFilter(Intent.ACTION_SCREEN_OFF);
            if(Build.VERSION.SDK_INT>=33) registerReceiver(screen,filter,Context.RECEIVER_NOT_EXPORTED);
            else registerReceiver(screen,filter);
            registered=true;
        }
        notifyActivity();
    }
    void notifyActivity() { if(onChange!=null) onChange.run(); }
    void message(String s) {
        if(toast!=null) toast.cancel();
        toast=Toast.makeText(this,s,Toast.LENGTH_SHORT);
        toast.show();
    }
    boolean showing() {return panel!=null;}
    void show() {
        if(showing() || current!=this) return;
        foreground=getPackageName();
        try {
            panel=new FloatingPanel(this);
            panel.attach();
        } catch (RuntimeException e) {
            hide();
            message("无法创建悬浮窗，请重新开启无障碍服务");
        }
        notifyActivity();
    }
    void hide() {
        FloatingPanel old=panel;
        panel=null;
        loop.stop(null);
        foreground=null;
        if(old!=null) old.detach();
        notifyActivity();
    }
    void start() {
        if(panel==null || loop.running()) return;
        position=panel.center();
        if(position==null) {message("请把准星移到控制栏外");return;}
        loop.start(ui.load());
    }
    void stop() {loop.stop("已停止");}

    @Override public void onAccessibilityEvent(AccessibilityEvent e) {
        if(panel==null || e.getEventType()!=AccessibilityEvent.TYPE_WINDOW_STATE_CHANGED ||
            e.getPackageName()==null) return;
        String name=e.getPackageName().toString();
        // Ignore our utility windows. Only retain the last package in memory
        // while the panel exists. Never access event text or the window tree.
        if(name.equals(getPackageName()) && !MainActivity.class.getName().contentEquals(
            e.getClassName()==null ? "" : e.getClassName())) return;
        if(loop.running() && foreground!=null && !foreground.equals(name)) {
            loop.stop("检测到应用切换，已停止");
        }
        foreground=name;
    }
    @Override public long now(){ return SystemClock.uptimeMillis(); }
    @Override public void at(Runnable action,long when){main.postAtTime(action,when);}
    @Override public void remove(Runnable action){main.removeCallbacks(action);}
    @Override public boolean send(Runnable completed,Runnable cancelled) {
        if(panel==null || !position.equals(panel.center()) ||
            !getSystemService(PowerManager.class).isInteractive() ||
            getSystemService(KeyguardManager.class).isKeyguardLocked()) return false;
        Path path=new Path();
        path.moveTo(position.x,position.y);
        GestureDescription g=new GestureDescription.Builder()
            .addStroke(new GestureDescription.StrokeDescription(path,0,12)).build();
        try {
            return dispatchGesture(g,new GestureResultCallback() {
                @Override public void onCompleted(GestureDescription gesture){completed.run();}
                @Override public void onCancelled(GestureDescription gesture){cancelled.run();}
            },main);
        } catch (RuntimeException ex) {return false;}
    }
    @Override public void changed(int done,boolean running,String reason) {
        if(panel!=null) panel.state(done,running);
        if(reason!=null) message(reason);
    }
    @Override public void onConfigurationChanged(Configuration config) {
        super.onConfigurationChanged(config);
        if(showing()) {
            hide();
            if(getSystemService(PowerManager.class).isInteractive()
                && !getSystemService(KeyguardManager.class).isKeyguardLocked()) show();
        }
    }
    @Override public void onInterrupt(){loop.stop(null);}
    private void release() {
        if(current==this) current=null;
        if(registered){unregisterReceiver(screen);registered=false;}
        hide();
    }
    @Override public boolean onUnbind(Intent intent){release();return super.onUnbind(intent);}
    @Override public void onDestroy(){release();super.onDestroy();}
}
