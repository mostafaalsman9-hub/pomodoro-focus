package com.mano.pomo;

import android.app.Activity;
import android.content.SharedPreferences;
import android.graphics.Color;
import android.graphics.Typeface;
import android.graphics.drawable.GradientDrawable;
import android.os.Bundle;
import android.os.CountDownTimer;
import android.os.Vibrator;
import android.text.InputType;
import android.view.Gravity;
import android.view.View;
import android.view.WindowManager;
import android.widget.*;
import org.json.*;
import java.text.SimpleDateFormat;
import java.util.*;

public class Main extends Activity {
    static final int BG = Color.parseColor("#14090A"), CARD = Color.parseColor("#2A1712"), ACC = Color.parseColor("#FB923C"),
            TXT = Color.parseColor("#FFF4EC"), SUB = Color.parseColor("#BFA595"), GRN = Color.parseColor("#4ADE80"), DEEP = Color.parseColor("#4A2312");
    SharedPreferences sp; JSONObject log; LinearLayout body; CountDownTimer timer; long left; boolean running, onBreak; int focusMin = 25;
    TextView clock, state; EditText subject;

    int dp(int v) { return (int) (v * getResources().getDisplayMetrics().density); }
    GradientDrawable bg(int c, int r) { GradientDrawable g = new GradientDrawable(); g.setColor(c); g.setCornerRadius(dp(r)); return g; }
    TextView tv(String s, int size, int color, boolean bold) { TextView t = new TextView(this); t.setText(s); t.setTextSize(size); t.setTextColor(color); if (bold) t.setTypeface(Typeface.DEFAULT_BOLD); return t; }
    LinearLayout.LayoutParams lp(int top) { LinearLayout.LayoutParams p = new LinearLayout.LayoutParams(-1, -2); p.topMargin = dp(top); return p; }
    String day() { return new SimpleDateFormat("yyyy-MM-dd", Locale.US).format(new Date()); }
    String mmss(long ms) { long s = Math.max(0, ms / 1000); return String.format(Locale.US, "%02d:%02d", s / 60, s % 60); }

    @Override protected void onCreate(Bundle b) {
        super.onCreate(b); sp = getSharedPreferences("d", 0);
        try { log = new JSONObject(sp.getString("log", "{}")); } catch (Exception e) { log = new JSONObject(); }
        focusMin = sp.getInt("fm", 25); left = focusMin * 60000L;
        ScrollView sv = new ScrollView(this); sv.setBackgroundColor(BG); sv.setLayoutDirection(View.LAYOUT_DIRECTION_RTL);
        LinearLayout c = new LinearLayout(this); c.setOrientation(LinearLayout.VERTICAL); c.setPadding(dp(16), dp(40), dp(16), dp(40)); sv.addView(c);
        c.addView(tv("🍅 بومودورو", 30, ACC, true));
        c.addView(tv("جلسات تركيز بمواد، وتعرف ذاكرت كام النهارده", 14, SUB, false));
        body = new LinearLayout(this); body.setOrientation(LinearLayout.VERTICAL); c.addView(body, lp(14));
        setContentView(sv); render();
    }

    @Override protected void onDestroy() { if (timer != null) timer.cancel(); super.onDestroy(); }

    void setMin(int m) { if (running) return; focusMin = m; sp.edit().putInt("fm", m).apply(); left = m * 60000L; onBreak = false; render(); }

    void start() {
        if (running) return; running = true; getWindow().addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON);
        final long total = onBreak ? 5 * 60000L : focusMin * 60000L; final boolean wasBreak = onBreak; final String subj = subject != null ? subject.getText().toString().trim() : "";
        final long startLeft = left;
        timer = new CountDownTimer(left, 500) {
            public void onTick(long ms) { left = ms; if (clock != null) clock.setText(mmss(ms)); }
            public void onFinish() {
                running = false; getWindow().clearFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON);
                try { Vibrator v = (Vibrator) getSystemService(VIBRATOR_SERVICE); if (v != null) v.vibrate(800); } catch (Exception e) {}
                if (!wasBreak) addSession(subj.isEmpty() ? "عام" : subj, focusMin);
                onBreak = !wasBreak; left = onBreak ? 5 * 60000L : focusMin * 60000L;
                Toast.makeText(Main.this, wasBreak ? "خلصت الراحة، يلا نركز" : "أحسنت! خد راحة ٥ دقايق", Toast.LENGTH_LONG).show(); render();
            }
        }.start();
        render();
    }

    void stop() { if (timer != null) timer.cancel(); running = false; getWindow().clearFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON); left = (onBreak ? 5 : focusMin) * 60000L; render(); }

    void addSession(String subj, int min) {
        try { String d = day(); JSONObject o = log.optJSONObject(d); if (o == null) o = new JSONObject(); o.put(subj, o.optInt(subj) + min); log.put(d, o); sp.edit().putString("log", log.toString()).apply(); } catch (Exception e) {}
    }

    void render() {
        String keep = subject != null ? subject.getText().toString() : "";
        body.removeAllViews();
        LinearLayout s = new LinearLayout(this); s.setOrientation(LinearLayout.VERTICAL); s.setGravity(Gravity.CENTER); s.setPadding(dp(16), dp(22), dp(16), dp(22)); s.setBackground(bg(DEEP, 24));
        state = tv(onBreak ? "☕ راحة" : "🎯 تركيز", 15, onBreak ? GRN : ACC, true); s.addView(state);
        clock = tv(mmss(left), 56, TXT, true); s.addView(clock, lp(4));
        body.addView(s);
        subject = new EditText(this); subject.setHint("بتذاكر/بتشتغل على إيه؟ (مثال: إنجليزي)"); subject.setSingleLine(true); subject.setText(keep); subject.setEnabled(!running); body.addView(subject, lp(10));
        if (!running && !onBreak) {
            LinearLayout r = new LinearLayout(this); int[] opts = {15, 25, 45, 60};
            for (final int m : opts) { TextView t = tv(m + " د", 14, focusMin == m ? Color.BLACK : TXT, true); t.setGravity(Gravity.CENTER); t.setPadding(dp(8), dp(10), dp(8), dp(10)); t.setBackground(bg(focusMin == m ? ACC : CARD, 12)); t.setOnClickListener(v -> setMin(m)); LinearLayout.LayoutParams p = new LinearLayout.LayoutParams(0, -2, 1); p.setMarginEnd(dp(6)); r.addView(t, p); }
            body.addView(r, lp(10));
        }
        TextView go = tv(running ? "⏹ إيقاف" : onBreak ? "▶ ابدأ الراحة" : "▶ ابدأ", 18, Color.BLACK, true); go.setGravity(Gravity.CENTER); go.setPadding(dp(14), dp(15), dp(14), dp(15)); go.setBackground(bg(running ? Color.parseColor("#F87171") : ACC, 16));
        go.setOnClickListener(v -> { if (running) stop(); else start(); }); body.addView(go, lp(12));
        if (onBreak && !running) { TextView sk = tv("تخطي الراحة", 13, SUB, false); sk.setGravity(Gravity.CENTER); sk.setPadding(dp(8), dp(10), dp(8), dp(10)); sk.setOnClickListener(v -> { onBreak = false; left = focusMin * 60000L; render(); }); body.addView(sk); }
        JSONObject t = log.optJSONObject(day()); int tot = 0; List<String> keys = new ArrayList<>();
        if (t != null) { Iterator<String> it = t.keys(); while (it.hasNext()) { String k = it.next(); keys.add(k); tot += t.optInt(k); } }
        body.addView(tv("النهارده: " + tot + " دقيقة تركيز", 16, TXT, true), lp(18));
        for (String k : keys) { LinearLayout c = new LinearLayout(this); c.setGravity(Gravity.CENTER_VERTICAL); c.setPadding(dp(14), dp(11), dp(14), dp(11)); c.setBackground(bg(CARD, 12)); TextView l = tv("📚 " + k, 15, TXT, true); l.setLayoutParams(new LinearLayout.LayoutParams(0, -2, 1)); c.addView(l); c.addView(tv(t.optInt(k) + " د", 15, ACC, true)); body.addView(c, lp(6)); }
        // last 7 days total
        body.addView(tv("آخر ٧ أيام", 16, TXT, true), lp(16));
        Calendar cal = Calendar.getInstance(); SimpleDateFormat f = new SimpleDateFormat("yyyy-MM-dd", Locale.US); int week = 0;
        for (int i = 0; i < 7; i++) { JSONObject o = log.optJSONObject(f.format(cal.getTime())); if (o != null) { Iterator<String> it = o.keys(); while (it.hasNext()) week += o.optInt(it.next()); } cal.add(Calendar.DAY_OF_YEAR, -1); }
        body.addView(tv(week + " دقيقة (" + String.format(Locale.US, "%.1f", week / 60.0) + " ساعة)", 14, GRN, true), lp(4));
        body.addView(tv("الجلسة تتسجل لما تكمل المؤقت للآخر. لو وقفته قبل كده مش بتتسجل. المؤقت يشتغل والشاشة مفتوحة على التطبيق.", 12, SUB, false), lp(14));
    }
}
