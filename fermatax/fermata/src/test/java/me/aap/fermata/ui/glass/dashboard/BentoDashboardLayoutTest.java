package me.aap.fermata.ui.glass.dashboard;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertNotNull;

import android.view.LayoutInflater;
import android.view.View;
import android.widget.LinearLayout;

import org.junit.Test;
import org.junit.runner.RunWith;
import org.robolectric.RobolectricTestRunner;
import org.robolectric.RuntimeEnvironment;
import org.robolectric.annotation.Config;

import me.aap.fermata.R;

@RunWith(RobolectricTestRunner.class)
public class BentoDashboardLayoutTest {
    @Test
    @Config(qualifiers = "port")
    public void portraitIncludesAllActionTargets() {
        LinearLayout root = inflate();
        assertEquals(LinearLayout.VERTICAL, root.getOrientation());
        assertEquals(LinearLayout.HORIZONTAL,
                ((LinearLayout) root.findViewById(R.id.bento_bottom_dock)).getOrientation());
        assertActionTargets(root);
    }

    @Test
    @Config(qualifiers = "land")
    public void landscapeIncludesAllActionTargetsAndVerticalDock() {
        LinearLayout root = inflate();
        assertEquals(LinearLayout.HORIZONTAL, root.getOrientation());
        assertEquals(LinearLayout.VERTICAL,
                ((LinearLayout) root.findViewById(R.id.bento_bottom_dock)).getOrientation());
        assertActionTargets(root);
    }

    private static LinearLayout inflate() {
        return (LinearLayout) LayoutInflater.from(RuntimeEnvironment.getApplication())
                .inflate(R.layout.dashboard_bento, null, false);
    }

    private static void assertActionTargets(View root) {
        int[] ids = {R.id.card_bento_video, R.id.video_player_container, R.id.btn_video_fullscreen,
                R.id.card_bento_nav, R.id.card_bento_music, R.id.card_bento_eq,
                R.id.btn_quick_trt, R.id.btn_quick_haber, R.id.tab_bento_cockpit,
                R.id.tab_bento_map, R.id.tab_bento_tv, R.id.tab_bento_apps,
                R.id.btn_voice_assistant, R.id.btn_video_play_pause, R.id.btn_music_play_pause,
                R.id.btn_video_prev, R.id.btn_video_next, R.id.btn_music_next,
                R.id.seek_video_progress};
        for (int id : ids) assertNotNull(root.findViewById(id));
    }
}
