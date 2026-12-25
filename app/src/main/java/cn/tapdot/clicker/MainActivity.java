package cn.tapdot.clicker;

import android.app.Activity;
import android.content.Intent;
import android.graphics.Insets;
import android.os.Build;
import android.os.Bundle;
import android.provider.Settings;
import android.view.Gravity;
import android.view.View;
import android.view.WindowInsets;
import android.view.inputmethod.InputMethodManager;
import android.widget.*;
import static cn.tapdot.clicker.Ui.*;

public final class MainActivity extends Activity {
    private Ui ui;
    private Ui.Fields inputs;
    private Button access, show, test;
    private TextView status, hint;
    private LinearLayout edit;
    private int hits;

    @Override public void onCreate(Bundle state) {
        super.onCreate(state);
        ui = new Ui(this);
        ScrollView page=new ScrollView(this);
        page.setFillViewport(true);
        page.setBackgroundColor(BG);
        if (Build.VERSION.SDK_INT >= 35) {
            page.setOnApplyWindowInsetsListener((v,w) -> {
                Insets safe=w.getInsets(WindowInsets.Type.systemBars() | WindowInsets.Type.displayCutout()
                    | WindowInsets.Type.ime());
                v.setPadding(safe.left,safe.top,safe.right,safe.bottom);
                return w;
            });
        }
        LinearLayout body=ui.group(false,18);
        body.setFocusableInTouchMode(true);
        page.addView(body,new ScrollView.LayoutParams(FILL,WRAP));
        LinearLayout top=ui.group(true,0);
        ImageView logo=new ImageView(this);
        logo.setImageResource(R.drawable.icon);
        top.addView(logo,ui.dp(46),ui.dp(46));
        LinearLayout title=ui.group(false,0);
        ui.add(title,ui.text("轻点连点器",23,INK,true),0);
        status=ui.text("",13,TEAL,true);
        ui.add(title,status,1);
        ui.flex(top,title,12);
        ui.add(body,top,6);

        LinearLayout config=ui.card();
        ui.add(body,config,20);
        edit=ui.group(false,0);
        ui.add(config,edit,0);
        inputs=ui.new Fields(ui.load());
        ui.add(edit,inputs.view,0);
        hint=ui.text("",14,MUTED,false);
        ui.add(config,hint,12);
        show=ui.button("",TEAL,WHITE,v -> toggle());
        ui.add(config,show,14);

        LinearLayout check=ui.card();
        ui.add(body,check,14);
        LinearLayout header=ui.group(true,0);
        ui.flex(header,ui.text("试点区",17,INK,true),0);
        Button reset=ui.button("清零",WHITE,TEAL,v -> {hits=0; renderHits();});
        reset.setMinWidth(ui.dp(60));
        header.addView(reset);
        ui.add(check,header,0);
        test=ui.button("",INK,MINT,v -> {hits++;renderHits();});
        test.setMinHeight(ui.dp(76));
        test.setTextSize(19);
        ui.add(check,test,6);
        ui.add(check,ui.text("将准星中心拖到深色区域，按悬浮栏的开始键，核对实际收到的点击次数。",13,MUTED,false),10);
        if (state!=null) {
            hits=state.getInt("hits");
            inputs.count.setText(state.getString("count"));
            inputs.interval.setText(state.getString("ms"));
        }
        renderHits();

        LinearLayout guide=ui.card();
        ui.add(body,guide,14);
        ui.add(guide,ui.text("使用与权限",17,INK,true),0);
        ui.add(guide,ui.text("1   在无障碍设置中开启「轻点连点器」。\n2   回到这里显示悬浮窗，再切到目标应用。\n3   拖动准星定位，拖动栏顶移位。开始后可随时停止，点 × 关闭悬浮窗。",14,INK,false),10);
        ui.add(guide,ui.text("无障碍服务用于悬浮控制和模拟点击。运行时会检查应用切换，不读取界面内容，不联网。仅在确认目标后启动，切换页面前请先停止。",13,MUTED,false),12);
        access=ui.button("无障碍设置",SEA,TEAL,v -> settings());
        ui.add(guide,access,12);
        ui.add(body,ui.text("默认 10 次，每次间隔 500 ms。间隔指两次点击开始的时间差，实际速度受系统和应用限制。",12,MUTED,false),14);
        setContentView(page);
        body.requestFocus();
        refresh();
    }

    private void renderHits() { test.setText("已收到  " + hits + "  次点击"); }

    @Override protected void onSaveInstanceState(Bundle b) {
        super.onSaveInstanceState(b);
        b.putInt("hits",hits);
        b.putString("count",inputs.count.getText().toString());
        b.putString("ms",inputs.interval.getText().toString());
    }
    @Override protected void onResume() {
        super.onResume();
        TapService.onChange=this::refresh;
        refresh();
    }
    @Override protected void onPause() {
        TapService.onChange=null;
        if (edit.getVisibility()==View.VISIBLE) {
            Plan p=inputs.read(false);
            if(p!=null) ui.save(p);
        }
        super.onPause();
    }

    private void refresh() {
        TapService service=TapService.current;
        boolean visible=service!=null && service.showing();
        status.setText(service==null ? "无障碍服务未连接" : visible ? "悬浮窗已显示" : "无障碍服务已连接");
        status.setTextColor(service==null ? 0xff995012 : TEAL);
        access.setText(service==null ? "打开无障碍设置" : "管理无障碍服务");
        if(visible || edit.getVisibility()==View.GONE) {
            Plan p=ui.load();
            inputs.count.setText(String.valueOf(p.total));
            inputs.interval.setText(String.valueOf(p.ms));
        }
        if(visible) {
            Plan p=ui.load();
            hint.setText("每轮 " + p.total + " 次   ·   间隔 " + p.ms + " ms\n在悬浮栏点「设置」可修改参数。");
        } else {
            hint.setText(service==null ? "首次使用需开启无障碍服务，用于显示悬浮窗和模拟点击。开启后请返回此页。" :
                "显示后，拖动准星选择点击位置。");
        }
        edit.setVisibility(visible? View.GONE : View.VISIBLE);
        show.setText(visible ? "关闭悬浮窗" : service==null ? "去开启无障碍服务" : "显示悬浮窗");
    }

    private void settings() {
        try { startActivity(new Intent(Settings.ACTION_ACCESSIBILITY_SETTINGS)); }
        catch (android.content.ActivityNotFoundException ex) {
            Toast.makeText(this,"请在系统设置中搜索「无障碍」",Toast.LENGTH_LONG).show();
        }
    }
    private void toggle() {
        TapService service=TapService.current;
        if (service!=null && service.showing()) {service.hide();return;}
        Plan p=inputs.read(true);
        if(p==null) return;
        ui.save(p);
        getSystemService(InputMethodManager.class).hideSoftInputFromWindow(show.getWindowToken(),0);
        if(service==null) settings(); else service.show();
    }
}
