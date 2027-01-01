package me.aap.fermata.ui.glass.dashboard;

import android.content.Context;
import android.graphics.Color;
import android.graphics.Typeface;
import android.graphics.drawable.GradientDrawable;
import android.util.AttributeSet;
import android.view.Gravity;
import android.view.View;
import android.view.ViewGroup;
import android.widget.FrameLayout;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextClock;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;

import me.aap.fermata.R;
import me.aap.fermata.ui.glass.media.GlassMediaPlayerView;
import me.aap.fermata.ui.glass.quickbar.GlassQuickBarView;
import me.aap.fermata.ui.glass.road.GlassSpeedCardSwitcher;
import me.aap.fermata.ui.glass.speedo.GlassSpeedoTripView;

/** Responsive cockpit: a scrollable phone stack or a three-column wide layout. */
public class GlassDashboardLayout extends FrameLayout {
    public enum Mode { WIDE, SQUARE, PORTRAIT, SPLIT }

    private View headerView, speedoCard, navWeatherCard, mediaCard, quickBarView;
    private Runnable tvAction, voiceAction, audioAction, settingsAction;
    private Runnable musicAction, youtubeMusicAction, youtubeAction;
    private boolean split;
    private Mode lastMode;

    public GlassDashboardLayout(@NonNull Context context) { this(context, null); }
    public GlassDashboardLayout(@NonNull Context context, @Nullable AttributeSet attrs) { this(context, attrs, 0); }
    public GlassDashboardLayout(@NonNull Context context, @Nullable AttributeSet attrs, int defStyleAttr) {
        super(context, attrs, defStyleAttr);
    }

    public void setViews(View header, View speedo, View nav, View media, View quickBar) {
        headerView = header;
        speedoCard = speedo;
        navWeatherCard = nav;
        mediaCard = media;
        quickBarView = quickBar;
        lastMode = null;
        requestLayout();
    }

    public void setActions(Runnable tv, Runnable voice, Runnable audio, Runnable settings) {
        tvAction = tv;
        voiceAction = voice;
        audioAction = audio;
        settingsAction = settings;
        lastMode = null;
        requestLayout();
    }

    public void setMediaActions(Runnable music, Runnable youtubeMusic, Runnable youtube) {
        musicAction = music;
        youtubeMusicAction = youtubeMusic;
        youtubeAction = youtube;
        lastMode = null;
        requestLayout();
    }

    private TextView amberButton(String symbol, int label, Runnable action) {
        TextView v = button(symbol, label, action);
        v.setTextColor(0xFFFBBF24);
        v.setBackground(background(0xFF282016, 18));
        return v;
    }

    public View getQuickBarView() { return quickBarView; }
    public void setSplit(boolean split) {
        if (this.split != split) { this.split = split; requestLayout(); }
    }
    public Mode getMode() { return lastMode == null ? Mode.WIDE : lastMode; }
    public Mode computeMode(int width, int height) {
        if (split) return Mode.SPLIT;
        return width / getResources().getDisplayMetrics().density > 600f ? Mode.WIDE : Mode.PORTRAIT;
    }

    public void refreshAppearance() { refreshAppearance(true); }
    public void refreshAppearance(boolean requestLayout) {
        if (speedoCard instanceof GlassSpeedoTripView s) s.refreshAppearance();
        else if (speedoCard instanceof GlassSpeedCardSwitcher s) s.refreshAppearance();
        if (navWeatherCard instanceof GlassNavWeatherView n) n.refreshAppearance();
        if (mediaCard instanceof GlassMediaPlayerView m) m.refreshAppearance();
        if (quickBarView instanceof GlassQuickBarView q) q.refreshAppearance();
        lastMode = null;
        if (requestLayout) requestLayout();
    }

    @Override protected void onMeasure(int widthSpec, int heightSpec) {
        Mode mode = computeMode(MeasureSpec.getSize(widthSpec), MeasureSpec.getSize(heightSpec));
        if (mode != lastMode) {
            build(mode);
            lastMode = mode;
        }
        super.onMeasure(widthSpec, heightSpec);
    }

    private int dp(float value) { return Math.round(value * getResources().getDisplayMetrics().density); }

    private GradientDrawable background(int color, int radius) {
        GradientDrawable d = new GradientDrawable();
        d.setColor(color);
        d.setCornerRadius(dp(radius));
        d.setStroke(dp(1), 0x14FFFFFF);
        return d;
    }

    private GradientDrawable gradientBackground(int start, int end, int stroke, int radius) {
        GradientDrawable d = new GradientDrawable(
                GradientDrawable.Orientation.LEFT_RIGHT, new int[]{start, end});
        d.setCornerRadius(dp(radius));
        d.setStroke(dp(1), stroke);
        return d;
    }

    private void detach(View view) {
        if (view != null && view.getParent() instanceof ViewGroup parent) parent.removeView(view);
    }

    private LinearLayout column() {
        LinearLayout l = new LinearLayout(getContext());
        l.setOrientation(LinearLayout.VERTICAL);
        return l;
    }

    private void add(LinearLayout parent, View child, int height, int bottomMargin) {
        if (child == null) return;
        detach(child);
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(-1, height < 0 ? height : dp(height));
        lp.bottomMargin = dp(bottomMargin);
        parent.addView(child, lp);
    }

    private TextView button(String symbol, int label, Runnable action) {
        TextView v = new TextView(getContext());
        v.setText(symbol + "  " + getContext().getString(label));
        v.setTextColor(Color.WHITE);
        v.setTextSize(14);
        v.setTypeface(Typeface.DEFAULT_BOLD);
        v.setGravity(Gravity.CENTER_VERTICAL);
        v.setPadding(dp(16), 0, dp(16), 0);
        v.setBackground(background(0xFF1A1C22, 18));
        v.setContentDescription(getContext().getString(label));
        v.setOnClickListener(view -> { if (action != null) action.run(); });
        return v;
    }

    private TextView railButton(String symbol, int label, Runnable action) {
        TextView v = new TextView(getContext());
        v.setText(symbol);
        v.setTextColor(0xFFE9F7EF);
        v.setTextSize(20);
        v.setGravity(Gravity.CENTER);
        v.setBackground(background(0xFF1A1C22, 18));
        v.setContentDescription(getContext().getString(label));
        v.setOnClickListener(view -> { if (action != null) action.run(); });
        return v;
    }

    private View status() {
        TextClock clock = new TextClock(getContext());
        clock.setFormat12Hour("HH:mm");
        clock.setFormat24Hour("HH:mm");
        clock.setTextColor(0xFFE9F7EF);
        clock.setTextSize(14);
        clock.setTypeface(Typeface.DEFAULT_BOLD);
        clock.setGravity(Gravity.CENTER_VERTICAL);
        clock.setPadding(dp(16), 0, dp(16), 0);
        clock.setBackground(background(0xFF1E3930, 20));
        clock.setContentDescription(getContext().getString(R.string.bento_status));
        return clock;
    }

    private View tvCard() {
        LinearLayout card = column();
        card.setGravity(Gravity.CENTER_VERTICAL);
        card.setPadding(dp(20), dp(12), dp(20), dp(12));
        card.setBackground(background(0xFF1A1C22, 22));
        TextView title = new TextView(getContext());
        title.setText(R.string.bento_tv_title);
        title.setTextColor(Color.WHITE);
        title.setTypeface(Typeface.DEFAULT_BOLD);
        title.setTextSize(20);
        card.addView(title);
        TextView subtitle = new TextView(getContext());
        subtitle.setText(R.string.bento_tv_subtitle);
        subtitle.setTextColor(0xFFB7C7BF);
        subtitle.setTextSize(13);
        card.addView(subtitle);
        card.setContentDescription(getContext().getString(R.string.bento_tv_title));
        card.setOnClickListener(v -> { if (tvAction != null) tvAction.run(); });
        return card;
    }

    private void build(Mode mode) {
        detach(headerView); detach(speedoCard); detach(navWeatherCard); detach(mediaCard); detach(quickBarView);
        removeAllViews();
        setBackgroundColor(0xFF121316);
        if (quickBarView != null) {
            quickBarView.setBackground(background(0xFF1A1C22, 22));
        }
        if (navWeatherCard != null) {
            navWeatherCard.setBackground(gradientBackground(0xFF132A24, 0xFF162022, 0xFF34D399, 22));
        }
        if (mediaCard != null) {
            mediaCard.setBackground(gradientBackground(0xFF282016, 0xFF1A1C22, 0xFFFBBF24, 22));
        }
        boolean mobile = mode == Mode.PORTRAIT;
        if (speedoCard != null) speedoCard.setVisibility(mode == Mode.SPLIT ? GONE : VISIBLE);
        LinearLayout root = column();
        root.setPadding(dp(12), dp(8), dp(12), dp(8));
        addView(root, new FrameLayout.LayoutParams(-1, -1));
        if (mobile) {
            add(root, headerView != null ? headerView : status(), 40, 10);
            ScrollView scroll = new ScrollView(getContext());
            scroll.setFillViewport(false);
            scroll.setClipToPadding(false);
            LinearLayout content = column();
            scroll.addView(content);
            root.addView(scroll, new LinearLayout.LayoutParams(-1, 0, 1));
            add(content, tvCard(), 150, 10);
            add(content, navWeatherCard, 250, 10);
            add(content, mediaCard, 220, 10);
            add(content, amberButton("♫", R.string.hub_radio_music, musicAction), 56, 10);
            add(content, amberButton("♪", R.string.hub_youtube_music, youtubeMusicAction), 56, 10);
            add(content, amberButton("▶", R.string.hub_youtube, youtubeAction), 56, 10);
            add(content, button("▦", R.string.bento_channels, tvAction), 56, 10);
            add(content, button("≋", R.string.bento_audio_settings, audioAction), 56, 10);
            add(content, speedoCard, 180, 10);
            if (voiceAction != null) add(content, button("●", R.string.bento_voice, voiceAction), 56, 10);
            add(content, button("⚙", R.string.bento_settings, settingsAction), 56, 10);
            add(root, quickBarView, 60, 0);
        } else {
            LinearLayout row = new LinearLayout(getContext());
            root.addView(row, new LinearLayout.LayoutParams(-1, 0, 1));
            LinearLayout rail = column();
            LinearLayout.LayoutParams railLp = new LinearLayout.LayoutParams(dp(74), -1);
            railLp.rightMargin = dp(10);
            row.addView(rail, railLp);
            add(rail, status(), 40, 8);
            add(rail, railButton("⌖", R.string.glass_nav_header, null), 44, 8);
            add(rail, railButton("▣", R.string.bento_channels, tvAction), 44, 8);
            add(rail, railButton("♫", R.string.bento_audio_settings, audioAction), 44, 8);
            add(rail, railButton("⚙", R.string.bento_settings, settingsAction), 44, 8);
            if (voiceAction != null) add(rail, railButton("●", R.string.bento_voice, voiceAction), 48, 8);
            LinearLayout center = column();
            LinearLayout.LayoutParams centerLp = new LinearLayout.LayoutParams(0, -1, 1.4f);
            centerLp.rightMargin = dp(10);
            row.addView(center, centerLp);
            add(center, tvCard(), 100, 8);
            if (mediaCard != null) {
                detach(mediaCard);
                center.addView(mediaCard, new LinearLayout.LayoutParams(-1, 0, 1));
            }
            LinearLayout media = new LinearLayout(getContext());
            for (TextView b : new TextView[]{
                    amberButton("♫", R.string.hub_radio_music, musicAction),
                    amberButton("♪", R.string.hub_youtube_music, youtubeMusicAction),
                    amberButton("▶", R.string.hub_youtube, youtubeAction)}) {
                b.setPadding(dp(8), 0, dp(8), 0);
                b.setGravity(Gravity.CENTER);
                b.setTextSize(12);
                media.addView(b, new LinearLayout.LayoutParams(0, -1, 1));
            }
            LinearLayout.LayoutParams mediaLp = new LinearLayout.LayoutParams(-1, dp(48));
            mediaLp.topMargin = dp(8);
            center.addView(media, mediaLp);
            LinearLayout side = column();
            row.addView(side, new LinearLayout.LayoutParams(0, -1, 1));
            if (navWeatherCard != null) {
                detach(navWeatherCard);
                LinearLayout.LayoutParams navLp = new LinearLayout.LayoutParams(-1, 0, 1);
                navLp.bottomMargin = dp(8);
                side.addView(navWeatherCard, navLp);
            }
            if (mode != Mode.SPLIT && speedoCard != null) {
                detach(speedoCard);
                side.addView(speedoCard, new LinearLayout.LayoutParams(-1, 0, 1));
            }
            add(side, button("≋", R.string.bento_audio_settings, audioAction), 48, 0);
            add(root, quickBarView, 56, 0);
        }
    }
}
