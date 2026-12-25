package cn.tapdot.clicker;

import android.graphics.*;
import android.os.Build;
import android.util.DisplayMetrics;
import android.util.TypedValue;
import android.view.*;
import android.view.inputmethod.InputMethodManager;
import android.widget.*;
import static android.view.WindowManager.LayoutParams.*;
import static cn.tapdot.clicker.Ui.*;

final class FloatingPanel {
    private final TapService svc;
    private final WindowManager wm;
    private final Ui ui;
    private final LinearLayout bar;
    private final View dot;
    private final TextView count, speed;
    private final Button start, config, close;
    private final WindowManager.LayoutParams barLp, dotLp;
    private ScrollView editor;
    private boolean running;
    private long resumeAfter;
    private final int[] xy=new int[2], origin=new int[2];
    private final int width, height;

    @SuppressWarnings("deprecation")
    FloatingPanel(TapService service) {
        svc=service;
        wm=svc.getSystemService(WindowManager.class);
        ui=new Ui(svc);
        DisplayMetrics dm=new DisplayMetrics();
        wm.getDefaultDisplay().getRealMetrics(dm);
        width=dm.widthPixels;
        height=dm.heightPixels;
        dot=new View(svc) {
            final Paint paint=new Paint(Paint.ANTI_ALIAS_FLAG);
            @Override protected void onDraw(Canvas canvas) {
                float cx=getWidth()/2f, cy=getHeight()/2f;
                canvas.translate(cx,cy);
                for (int i=0;i<2;i++) {
                    paint.setStyle(Paint.Style.STROKE);
                    paint.setStrokeWidth(ui.dp(i==0 ? 5 : 3));
                    paint.setColor(i==0 ? 0xfaffffff : running ? TEAL : 0xff0067e5);
                    canvas.drawCircle(0,0,ui.dp(16),paint);
                    for (int j=0;j<4;j++) {
                        canvas.drawLine(0,ui.dp(10),0,ui.dp(22),paint);
                        canvas.rotate(90);
                    }
                    paint.setStyle(Paint.Style.FILL);
                    canvas.drawCircle(0,0,ui.dp(i==0 ? 3 : 2),paint);
                }
            }
        };
        dot.setContentDescription("拖动准星定位");
        dotLp=params(ui.dp(50),ui.dp(50),FLAG_NOT_FOCUSABLE|FLAG_LAYOUT_IN_SCREEN|FLAG_LAYOUT_NO_LIMITS);
        if(Build.VERSION.SDK_INT>=30) dotLp.setFitInsetsTypes(0);
        dotLp.x=(width-dotLp.width)/2;
        dotLp.y=(height-dotLp.height)/2;
        dot.setOnTouchListener(new Drag(dot,dotLp));

        bar=ui.group(false,6);
        bar.setBackground(ui.box(0xf7112d35,20));
        barLp=params(ui.dp(86),WRAP,FLAG_NOT_FOCUSABLE);
        barLp.x=ui.dp(10);
        barLp.y=Math.max(0,(height-ui.dp(270))/2);
        LinearLayout grip=ui.group(false,0);
        grip.setGravity(Gravity.CENTER);
        View line=new View(svc);
        line.setBackground(ui.box(0xff87a5ac,2));
        grip.addView(line,ui.dp(30),ui.dp(4));
        count=label("",13,WHITE);
        count.setSingleLine(true);
        count.setTypeface(Typeface.DEFAULT_BOLD);
        ui.add(grip,count,5);
        speed=label("",11,MINT);
        ui.add(grip,speed,0);
        grip.setPadding(0,ui.dp(6),0,ui.dp(6));
        grip.setContentDescription("拖动控制栏");
        grip.setOnTouchListener(new Drag(bar,barLp));
        ui.add(bar,grip,0);
        start=small("开始",MINT,INK,v -> {
            if(running) svc.stop(); else svc.start();
        });
        // Stop on down: a fast gesture sequence might otherwise cancel the up event.
        start.setOnTouchListener(new View.OnTouchListener(){
            boolean stopped;
            @Override public boolean onTouch(View v, MotionEvent e) {
                if(e.getActionMasked()==MotionEvent.ACTION_DOWN) {
                    // A real touch can cancel a gesture just before DOWN arrives.
                    // Consume that touch instead of starting a new batch on UP.
                    stopped=running || svc.now()<resumeAfter;
                    if(running) svc.stop();
                }
                return stopped;
            }
        });
        config=small("设置",0xff294850,WHITE,v -> edit());
        close=small("×",INK,WHITE,v -> svc.hide());
        close.setContentDescription("关闭悬浮窗");
        close.setTextSize(TypedValue.COMPLEX_UNIT_DIP,24);
        ui.add(bar,start,2);
        ui.add(bar,config,5);
        ui.add(bar,close,1);
        state(0,false);
    }

    private TextView label(String s,int size,int color) {
        TextView v=ui.text(s,size,color,false);
        v.setGravity(Gravity.CENTER);
        v.setTextSize(TypedValue.COMPLEX_UNIT_DIP,size);
        return v;
    }
    private Button small(String s,int bg,int fg,View.OnClickListener click) {
        Button b=ui.button(s,bg,fg,click);
        b.setTextSize(TypedValue.COMPLEX_UNIT_DIP,15);
        b.setMinHeight(ui.dp(44));
        return b;
    }
    private WindowManager.LayoutParams params(int w,int h,int flags) {
        WindowManager.LayoutParams p=new WindowManager.LayoutParams(w,h,TYPE_ACCESSIBILITY_OVERLAY,
            flags,PixelFormat.TRANSLUCENT);
        p.gravity=Gravity.LEFT|Gravity.TOP;
        return p;
    }
    void attach() {
        wm.addView(dot,dotLp);
        wm.addView(bar,barLp);
    }
    private void remove(View v) {
        if(v!=null && v.getParent()!=null) {
            try {wm.removeViewImmediate(v);}
            catch (IllegalArgumentException ignored) { }
        }
    }
    void detach() { dismiss(); remove(bar); remove(dot); }

    void state(int done,boolean active) {
        Plan p=ui.load();
        count.setText(active ? String.valueOf(p.total-done) : done==p.total ? "已完成" : p.total+" 次");
        speed.setText(active ? "剩余次数" : p.ms+" ms");
        if (running==active) return;
        running=active;
        if(!active) resumeAfter=svc.now()+300;
        if(active) dotLp.flags|=FLAG_NOT_TOUCHABLE;
        else dotLp.flags&=~FLAG_NOT_TOUCHABLE;
        if(dot.isAttachedToWindow()) wm.updateViewLayout(dot,dotLp);
        dot.invalidate();
        start.setText(active?"停止":"开始");
        start.setBackground(ui.box(active?0xffff9c98:MINT,14));
        config.setEnabled(!active);
        config.setAlpha(active?0.4f:1f);
    }
    Point center() {
        if(editor!=null || !bar.isShown() || !dot.isShown() || dot.getWidth()==0) return null;
        dot.getLocationOnScreen(xy);
        bar.getLocationOnScreen(origin);
        int x=xy[0]+dot.getWidth()/2, y=xy[1]+dot.getHeight()/2;
        if(x<0 || x>=width || y<0 || y>=height) return null;
        if(x>=origin[0] && x<origin[0]+bar.getWidth() && y>=origin[1] && y<origin[1]+bar.getHeight()) return null;
        return new Point(x,y);
    }

    private final class Drag implements View.OnTouchListener {
        final View window;
        final WindowManager.LayoutParams lp;
        float dx,dy;
        int x,y,sx,sy;
        Drag(View w,WindowManager.LayoutParams p) {window=w;lp=p;}
        @Override public boolean onTouch(View v, MotionEvent e) {
            if(running) return true;
            if(e.getActionMasked()==MotionEvent.ACTION_DOWN) {
                dx=e.getRawX();dy=e.getRawY();x=lp.x;y=lp.y;
                window.getLocationOnScreen(origin);
                sx=origin[0];sy=origin[1];
            } else if(e.getActionMasked()==MotionEvent.ACTION_MOVE) {
                int left=window==dot ? -window.getWidth()/2 : 0;
                int top=window==dot ? -window.getHeight()/2 : ui.dp(26);
                int right=width-window.getWidth()-left;
                int bottom=height-window.getHeight()-(window==dot?top:ui.dp(30));
                lp.x=x-sx+Math.max(left,Math.min(right,sx+Math.round(e.getRawX()-dx)));
                lp.y=y-sy+Math.max(top,Math.min(bottom,sy+Math.round(e.getRawY()-dy)));
                wm.updateViewLayout(window,lp);
            }
            return true;
        }
    }
    private void dismiss() {
        if(editor==null) return;
        svc.getSystemService(InputMethodManager.class).hideSoftInputFromWindow(editor.getWindowToken(),0);
        remove(editor);
        editor=null;
    }
    private void edit() {
        if(running || editor!=null) return;
        editor=new ScrollView(svc){
            @Override public boolean dispatchKeyEvent(KeyEvent e){
                if(e.getKeyCode()==KeyEvent.KEYCODE_BACK) {
                    if(e.getAction()==KeyEvent.ACTION_UP) dismiss();
                    return true;
                }
                return super.dispatchKeyEvent(e);
            }
        };
        LinearLayout body=ui.card();
        body.setFocusableInTouchMode(true);
        editor.addView(body);
        ui.add(body,ui.text("连点设置",19,INK,true),0);
        Ui.Fields f=ui.new Fields(ui.load());
        ui.add(body,f.view,14);
        LinearLayout actions=ui.group(true,0);
        ui.flex(actions,ui.button("取消",BG,INK,v -> dismiss()),0);
        ui.flex(actions,ui.button("保存",TEAL,WHITE,v -> {
            Plan plan=f.read(true);
            if(plan==null) return;
            ui.save(plan);
            dismiss();
            state(0,false);
            svc.notifyActivity();
        }),10);
        ui.add(body,actions,16);
        WindowManager.LayoutParams lp=params(Math.min(width-ui.dp(24),ui.dp(350)),WRAP,0);
        lp.gravity=Gravity.CENTER;
        lp.softInputMode=SOFT_INPUT_ADJUST_RESIZE|SOFT_INPUT_STATE_HIDDEN;
        try {wm.addView(editor,lp);body.requestFocus();}
        catch (RuntimeException ex) {dismiss();svc.message("未能打开设置，请关闭悬浮窗后在主页修改");}
    }
}
