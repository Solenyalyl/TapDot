package cn.tapdot.clicker;

import android.content.Context;
import android.content.SharedPreferences;
import android.graphics.Color;
import android.graphics.Typeface;
import android.graphics.drawable.GradientDrawable;
import android.graphics.drawable.RippleDrawable;
import android.text.InputType;
import android.util.TypedValue;
import android.view.Gravity;
import android.view.View;
import android.view.ViewGroup;
import android.widget.Button;
import android.widget.EditText;
import android.widget.LinearLayout;
import android.widget.TextView;

final class Ui {
    static final int INK=0xff132f36, MUTED=0xff51686e, TEAL=0xff007362,
        SEA=0xffd9f6eb, BG=0xfff2f6f6, WHITE=Color.WHITE, MINT=0xff75f4bf, RED=0xffae3744;
    static final int FILL=-1, WRAP=-2;
    final Context c;
    Ui(Context c) { this.c = c; }

    int dp(int n) { return Math.round(n * c.getResources().getDisplayMetrics().density); }
    GradientDrawable box(int color,int radius) {
        GradientDrawable shape = new GradientDrawable();
        shape.setCornerRadius(dp(radius));
        shape.setColor(color);
        return shape;
    }
    LinearLayout group(boolean horizontal,int padding) {
        LinearLayout layout = new LinearLayout(c);
        layout.setOrientation(horizontal ? LinearLayout.HORIZONTAL : LinearLayout.VERTICAL);
        if (horizontal) layout.setGravity(Gravity.CENTER_VERTICAL);
        int p = dp(padding);
        layout.setPadding(p,p,p,p);
        return layout;
    }
    LinearLayout card() {
        LinearLayout layout = group(false,18);
        layout.setBackground(box(WHITE,22));
        return layout;
    }
    void add(ViewGroup parent,View v,int top) {
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(FILL, WRAP);
        lp.topMargin = dp(top);
        parent.addView(v,lp);
    }
    void flex(LinearLayout parent,View v,int gap) {
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(0, WRAP,1);
        lp.leftMargin=dp(gap);
        parent.addView(v,lp);
    }
    TextView text(String s,int size,int color,boolean bold) {
        TextView t = new TextView(c);
        t.setText(s);
        t.setTextSize(size);
        t.setTextColor(color);
        if (bold) t.setTypeface(Typeface.DEFAULT_BOLD);
        t.setLineSpacing(dp(2),1f);
        return t;
    }
    Button button(String s,int bg,int fg,View.OnClickListener action) {
        Button b = new Button(c);
        b.setText(s);
        b.setAllCaps(false);
        b.setTextSize(15);
        b.setTypeface(Typeface.DEFAULT_BOLD);
        b.setTextColor(fg);
        b.setBackground(new RippleDrawable(android.content.res.ColorStateList.valueOf(0x28008678),
            box(bg,14), null));
        b.setStateListAnimator(null);
        b.setMinWidth(0);
        b.setMinimumWidth(0);
        b.setPadding(dp(4),dp(6),dp(4),dp(6));
        b.setMinHeight(dp(48));
        b.setOnClickListener(action);
        return b;
    }
    SharedPreferences prefs() { return c.getSharedPreferences("plan",Context.MODE_PRIVATE); }
    Plan load() { return new Plan(prefs().getInt("count",10),prefs().getInt("ms",500)); }
    void save(Plan p) { prefs().edit().putInt("count",p.total).putInt("ms",p.ms).apply(); }

    final class Fields {
        final LinearLayout view = group(false,0);
        final EditText count, interval;
        final TextView error = text("",13,RED,false);

        Fields(Plan p) {
            LinearLayout row = group(true,0);
            add(view,row,0);
            count = field(row,"点击次数",p.total,0);
            interval = field(row,"间隔 (ms)",p.ms,10);
            LinearLayout shortcuts = group(true,0);
            add(view,shortcuts,10);
            for (int n : new int[]{100,500,1000}) {
                Button b = button(n+" ms",SEA,TEAL,v -> {
                    interval.setText(String.valueOf(n));
                    interval.setSelection(interval.length());
                    error.setVisibility(View.GONE);
                });
                b.setTextSize(13);
                b.setMinHeight(dp(40));
                flex(shortcuts,b,n==100 ? 0 : 7);
            }
            error.setVisibility(View.GONE);
            add(view,error,6);
        }
        private EditText field(LinearLayout row,String label,int value,int gap) {
            LinearLayout col=group(false,0);
            flex(row,col,gap);
            add(col,text(label,14,MUTED,true),0);
            EditText e = new EditText(c);
            e.setInputType(InputType.TYPE_CLASS_NUMBER);
            e.setSingleLine(true);
            e.setSelectAllOnFocus(true);
            e.setGravity(Gravity.CENTER_VERTICAL);
            e.setTextSize(TypedValue.COMPLEX_UNIT_DIP,21);
            e.setTextColor(INK);
            e.setTypeface(Typeface.DEFAULT_BOLD);
            e.setContentDescription(label);
            GradientDrawable bg=box(BG,12);
            bg.setStroke(dp(1),0xffd6e3e3);
            e.setBackground(bg);
            e.setPadding(dp(10),dp(10),dp(6),dp(10));
            e.setMinimumHeight(dp(52));
            e.setText(String.valueOf(value));
            add(col,e,6);
            return e;
        }
        Plan read(boolean showError) {
            try {
                Plan p = Plan.parse(count.getText().toString(), interval.getText().toString());
                error.setVisibility(View.GONE);
                return p;
            } catch (IllegalArgumentException e) {
                if (showError) {
                    error.setText(e.getMessage());
                    error.setVisibility(View.VISIBLE);
                }
                return null;
            }
        }
    }
}
