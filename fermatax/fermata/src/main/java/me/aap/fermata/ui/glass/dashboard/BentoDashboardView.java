package me.aap.fermata.ui.glass.dashboard;

import android.content.Context;
import android.content.Intent;
import android.content.ActivityNotFoundException;
import android.os.Handler;
import android.os.Looper;
import android.view.LayoutInflater;
import android.view.View;
import android.widget.FrameLayout;
import android.widget.ImageButton;
import android.widget.LinearLayout;
import android.widget.SeekBar;
import android.widget.TextView;
import android.widget.Toast;

import java.text.DateFormat;
import java.util.Date;
import java.util.List;
import java.util.Locale;

import me.aap.fermata.R;
import me.aap.fermata.media.hub.HubChannel;
import me.aap.fermata.media.hub.HubPlayable;
import me.aap.fermata.media.hub.HubStations;
import me.aap.fermata.ui.activity.MainActivityDelegate;
import me.aap.fermata.ui.activity.MainActivityPrefs;
import me.aap.fermata.ui.fragment.SettingsFragment;
import me.aap.fermata.ui.glass.media.GlassMediaPlayerController;
import me.aap.fermata.ui.glass.nav.AutomotiveNavNotificationService;
import me.aap.fermata.ui.glass.nav.NavTurnInfo;
import me.aap.fermata.ui.glass.speedo.TripTrackingRegistry;
import me.aap.fermata.ui.glass.speedo.TripTrackingService;
import me.aap.fermata.ui.glass.speedo.TripEngine;

public class BentoDashboardView extends FrameLayout {
    private final MainActivityDelegate activity;
    private final GlassMediaPlayerController media = new GlassMediaPlayerController();
    private final TripTrackingRegistry trips = TripTrackingService.registry();
    private final Handler handler = new Handler(Looper.getMainLooper());
    private final TextView time, speed, weather, live, title, subtitle;
    private final TextView distance, instruction, remaining, eta;
    private final TextView musicTitle, musicSubtitle;
    private final ImageButton videoPlay, musicPlay;
    private final SeekBar progress;
    private boolean seeking;
    private final TripTrackingRegistry.Listener tripListener = (value, state) ->
            updateSpeed(state != null && state.signal() == TripEngine.Signal.TRACKING &&
                    !state.speedEstimated() ? value : -1);
    private final AutomotiveNavNotificationService.NavListener navListener = this::updateNavigation;
    private final Runnable clockTick = new Runnable() {
        @Override public void run() {
            time.setText(DateFormat.getTimeInstance(DateFormat.SHORT).format(new Date()) + " ◄");
            handler.postDelayed(this, 1000);
        }
    };

    public BentoDashboardView(Context context, MainActivityDelegate activity) {
        super(context);
        this.activity = activity;
        LayoutInflater.from(context).inflate(R.layout.dashboard_bento, this, true);
        time = findViewById(R.id.tv_bento_time);
        speed = findViewById(R.id.tv_bento_speed);
        weather = findViewById(R.id.tv_bento_weather);
        live = findViewById(R.id.tv_live_badge);
        title = findViewById(R.id.tv_video_title);
        subtitle = findViewById(R.id.tv_video_subtitle);
        videoPlay = findViewById(R.id.btn_video_play_pause);
        musicPlay = findViewById(R.id.btn_music_play_pause);
        progress = findViewById(R.id.seek_video_progress);

        LinearLayout nav = findViewById(R.id.card_bento_nav);
        LinearLayout navText = (LinearLayout) nav.getChildAt(1);
        distance = (TextView) navText.getChildAt(0);
        instruction = (TextView) navText.getChildAt(1);
        remaining = (TextView) navText.getChildAt(2);
        eta = (TextView) nav.getChildAt(2);
        LinearLayout musicCard = findViewById(R.id.card_bento_music);
        musicTitle = (TextView) musicCard.getChildAt(0);
        musicSubtitle = (TextView) musicCard.getChildAt(1);
        weather.setText("--°C");
        updateSpeed(-1);
        updateNavigation(NavTurnInfo.inactive());
        updateMedia();

        View.OnClickListener tv = v -> activity.showFragmentWhenReady(R.id.tv_fragment);
        findViewById(R.id.card_bento_video).setOnClickListener(tv);
        findViewById(R.id.video_player_container).setOnClickListener(tv);
        findViewById(R.id.btn_video_fullscreen).setOnClickListener(tv);
        findViewById(R.id.tab_bento_tv).setOnClickListener(tv);
        findViewById(R.id.card_bento_channels).setOnClickListener(tv);
        findViewById(R.id.btn_quick_trt).setOnClickListener(v -> playChannel("TRT 1"));
        findViewById(R.id.btn_quick_haber).setOnClickListener(v -> playChannel("TRT Haber"));
        findViewById(R.id.card_bento_music).setOnClickListener(v -> openMusic());
        findViewById(R.id.card_bento_eq).setOnClickListener(v ->
                activity.showFragmentWhenReady(R.id.settings_fragment, SettingsFragment.OPEN_AUDIO_EFFECTS));
        findViewById(R.id.tab_bento_apps).setOnClickListener(v ->
                activity.showFragmentWhenReady(R.id.glass_addons_catalog_fragment));
        View cockpit = findViewById(R.id.tab_bento_cockpit);
        cockpit.setContentDescription(context.getString(R.string.bento_cockpit_settings_hint));
        cockpit.setTooltipText(context.getString(R.string.bento_cockpit_settings_hint));
        cockpit.setOnClickListener(v -> activity.showDashboard());
        cockpit.setOnLongClickListener(v -> {
            activity.showFragment(R.id.settings_fragment);
            return true;
        });
        View.OnClickListener map = v -> openMap();
        findViewById(R.id.tab_bento_map).setOnClickListener(map);
        nav.setOnClickListener(map);
        findViewById(R.id.btn_voice_assistant).setOnClickListener(v -> {
            if (activity.getPrefs().getVoiceControlEnabledPref()) activity.startGlobalVoiceControl();
            else Toast.makeText(context, R.string.bento_voice, Toast.LENGTH_SHORT).show();
        });
        findViewById(R.id.btn_voice_assistant).setContentDescription(context.getString(R.string.bento_voice));
        findViewById(R.id.btn_video_prev).setContentDescription(context.getString(R.string.prev));
        findViewById(R.id.btn_video_next).setContentDescription(context.getString(R.string.next));
        findViewById(R.id.btn_music_next).setContentDescription(context.getString(R.string.next));
        findViewById(R.id.btn_video_fullscreen).setContentDescription(context.getString(R.string.fullscreen_mode));
        videoPlay.setOnClickListener(v -> {
            if (media.getCurrentItem() == null && media.getControlOnly() == null) tv.onClick(v);
            else media.togglePlayPause();
        });
        musicPlay.setOnClickListener(v -> {
            if (media.getCurrentItem() == null && media.getControlOnly() == null) openMusic();
            else media.togglePlayPause();
        });
        findViewById(R.id.btn_video_prev).setOnClickListener(v -> media.skipPrevious());
        findViewById(R.id.btn_video_next).setOnClickListener(v -> media.skipNext());
        findViewById(R.id.btn_music_next).setOnClickListener(v -> media.skipNext());
        progress.setMax(1000);
        progress.setOnSeekBarChangeListener(new SeekBar.OnSeekBarChangeListener() {
            @Override public void onProgressChanged(SeekBar bar, int value, boolean fromUser) {}
            @Override public void onStartTrackingTouch(SeekBar bar) { seeking = true; }
            @Override public void onStopTrackingTouch(SeekBar bar) {
                if (media.isSeekable()) media.seekTo(media.getDurationMs() * bar.getProgress() / 1000);
                seeking = false;
            }
        });
    }

    public void start() {
        media.setListener(this::updateMedia);
        media.bind(activity.getMediaServiceBinder());
        trips.addListener(tripListener);
        trips.getController().start();
        TripTrackingService.startForDashboard(getContext(), activity.isCarActivity());
        AutomotiveNavNotificationService.registerListener(navListener);
        clockTick.run();
    }

    public void stop() {
        handler.removeCallbacks(clockTick);
        AutomotiveNavNotificationService.unregisterListener(navListener);
        trips.removeListener(tripListener);
        trips.getController().stop();
        TripTrackingService.dashboardClosed(getContext(), activity.isCarActivity());
        media.setListener(null);
        media.unbind();
    }

    private void updateSpeed(float kmh) {
        boolean metric = activity.getPrefs().getIntPref(MainActivityPrefs.GLASS_SPEED_UNIT) == 0;
        if (kmh < 0 || !Float.isFinite(kmh)) speed.setText(metric ? "-- km/h" : "-- mph");
        else speed.setText(String.format(Locale.getDefault(), "%.0f %s",
                metric ? kmh : kmh * 0.621371f, metric ? "km/h" : "mph"));
    }

    private void updateNavigation(NavTurnInfo info) {
        distance.setText(info.isActive() ? info.getDistanceText() : "—");
        instruction.setText(info.isActive() ? info.getInstruction() : getContext().getString(R.string.glass_nav_header));
        remaining.setText(info.isActive() ? info.getRemainingInfo() : "");
        eta.setText(info.isActive() ? info.getEta() : "");
    }

    private void updateMedia() {
        boolean active = media.getCurrentItem() != null || media.getControlOnly() != null;
        live.setText(getContext().getString(R.string.bento_tv_title));
        title.setText(active ? media.getDisplayedTitle() : getContext().getString(R.string.bento_tv_title));
        subtitle.setText(active ? media.getDisplayedArtist() : getContext().getString(R.string.bento_tv_subtitle));
        musicTitle.setText(active ? media.getDisplayedTitle() : getContext().getString(R.string.hub_radio_music));
        musicSubtitle.setText(active ? media.getDisplayedArtist() : "");
        int icon = media.isPlaying() ? android.R.drawable.ic_media_pause : android.R.drawable.ic_media_play;
        videoPlay.setImageResource(icon);
        musicPlay.setImageResource(icon);
        String playDescription = getContext().getString(media.isPlaying() ? R.string.pause : R.string.play);
        videoPlay.setContentDescription(playDescription);
        musicPlay.setContentDescription(playDescription);
        progress.setEnabled(media.isSeekable());
        if (!seeking) {
            long duration = media.getDurationMs();
            progress.setProgress(duration > 0 ? (int) (Math.min(media.getPositionMs(), duration) * 1000 / duration) : 0);
        }
        findViewById(R.id.btn_video_prev).setEnabled(media.canSkipPrevious());
        findViewById(R.id.btn_video_next).setEnabled(media.canSkipNext());
        findViewById(R.id.btn_music_next).setEnabled(media.canSkipNext());
    }

    private void playChannel(String name) {
        for (HubChannel channel : HubStations.tv()) {
            if (name.equals(channel.name)) {
                activity.getBody().playItem(HubPlayable.create(activity.getLib(),
                        List.of(channel), HubPlayable.Kind.TV).get(0));
                return;
            }
        }
        Toast.makeText(getContext(), getContext().getString(R.string.glass_shortcut_unavailable, name),
                Toast.LENGTH_SHORT).show();
    }

    private void openMusic() {
        activity.showFragment(R.id.radio_fragment);
    }

    private void openMap() {
        Intent intent = Intent.makeMainSelectorActivity(Intent.ACTION_MAIN, Intent.CATEGORY_APP_MAPS);
        try {
            activity.getAppActivity().startActivity(intent);
        } catch (ActivityNotFoundException e) {
            Toast.makeText(getContext(), getContext().getString(R.string.glass_shortcut_unavailable,
                    getContext().getString(R.string.glass_nav_header)), Toast.LENGTH_SHORT).show();
        }
    }
}
