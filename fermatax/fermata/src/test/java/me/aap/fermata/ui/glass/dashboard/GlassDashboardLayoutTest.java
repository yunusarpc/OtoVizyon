package me.aap.fermata.ui.glass.dashboard;

import static org.junit.Assert.*;

import android.content.Context;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ScrollView;

import org.junit.Test;
import org.junit.runner.RunWith;
import org.robolectric.RobolectricTestRunner;
import org.robolectric.RuntimeEnvironment;

import me.aap.fermata.ui.glass.quickbar.GlassQuickBarManager;
import me.aap.fermata.ui.glass.quickbar.GlassQuickBarView;

@RunWith(RobolectricTestRunner.class)
public class GlassDashboardLayoutTest {

    @Test
    public void phoneStackScrollsAndReflowsAtWidthBreakpoint() {
        Context ctx = RuntimeEnvironment.getApplication();
        GlassDashboardLayout layout = new GlassDashboardLayout(ctx);
        float density = ctx.getResources().getDisplayMetrics().density;
        int phoneWidth = (int) (600 * density);
        int wideWidth = (int) (620 * density);
        int height = (int) (400 * density);
        View speedo = new View(ctx);
        View nav = new View(ctx);
        View media = new View(ctx);
        View dock = new View(ctx);
        layout.setViews(null, speedo, nav, media, dock);

        measureAndLayout(layout, phoneWidth, height);
        assertEquals(GlassDashboardLayout.Mode.PORTRAIT, layout.getMode());
        assertTrue(hasScrollView(layout));
        assertEquals(View.VISIBLE, speedo.getVisibility());
        assertTrue(dock.getBottom() > dock.getTop());

        measureAndLayout(layout, wideWidth, height);
        assertEquals(GlassDashboardLayout.Mode.WIDE, layout.getMode());
        assertEquals(View.VISIBLE, speedo.getVisibility());
        assertTrue(media.getWidth() > 0);
    }

    @Test
    public void cockpitActionsRemainWiredAfterReflow() {
        Context ctx = RuntimeEnvironment.getApplication();
        GlassDashboardLayout layout = new GlassDashboardLayout(ctx);
        int[] calls = new int[4];
        layout.setViews(null, new View(ctx), new View(ctx), new View(ctx), new View(ctx));
        layout.setActions(() -> calls[0]++, () -> calls[1]++, () -> calls[2]++, () -> calls[3]++);
        float density = ctx.getResources().getDisplayMetrics().density;
        measureAndLayout(layout, (int) (400 * density), (int) (800 * density));
        assertTrue(clickByDescription(layout, ctx.getString(me.aap.fermata.R.string.bento_tv_title)));
        assertTrue(clickByDescription(layout, ctx.getString(me.aap.fermata.R.string.bento_voice)));
        assertTrue(clickByDescription(layout, ctx.getString(me.aap.fermata.R.string.bento_audio_settings)));
        measureAndLayout(layout, (int) (800 * density), (int) (400 * density));
        assertTrue(clickByDescription(layout, ctx.getString(me.aap.fermata.R.string.bento_audio_settings)));
        assertTrue(clickByDescription(layout, ctx.getString(me.aap.fermata.R.string.bento_settings)));
        assertArrayEquals(new int[]{1, 1, 2, 1}, calls);
    }

    private static void measureAndLayout(View view, int width, int height) {
        view.measure(View.MeasureSpec.makeMeasureSpec(width, View.MeasureSpec.EXACTLY),
                View.MeasureSpec.makeMeasureSpec(height, View.MeasureSpec.EXACTLY));
        view.layout(0, 0, width, height);
    }

    private static boolean hasScrollView(View view) {
        if (view instanceof ScrollView) return true;
        if (view instanceof ViewGroup group) {
            for (int i = 0; i < group.getChildCount(); i++)
                if (hasScrollView(group.getChildAt(i))) return true;
        }
        return false;
    }

    private static boolean clickByDescription(View view, String description) {
        if (description.contentEquals(view.getContentDescription() == null ? "" : view.getContentDescription())) {
            return view.performClick();
        }
        if (view instanceof ViewGroup group) {
            for (int i = 0; i < group.getChildCount(); i++)
                if (clickByDescription(group.getChildAt(i), description)) return true;
        }
        return false;
    }

    @Test
    public void testSplitModeRestoreSpeedoVisibility() {
        Context ctx = RuntimeEnvironment.getApplication();
        GlassDashboardLayout layout = new GlassDashboardLayout(ctx);

        View speedo = new View(ctx);
        View navWeather = new View(ctx);
        View media = new View(ctx);
        GlassQuickBarView quickBar = new GlassQuickBarView(ctx);

        layout.setViews(null, speedo, navWeather, media, quickBar);

        // 1. Enter SPLIT mode
        layout.setSplit(true);
        layout.measure(
                View.MeasureSpec.makeMeasureSpec(800, View.MeasureSpec.EXACTLY),
                View.MeasureSpec.makeMeasureSpec(300, View.MeasureSpec.EXACTLY));
        layout.layout(0, 0, 800, 300);

        assertEquals(GlassDashboardLayout.Mode.SPLIT, layout.getMode());
        assertEquals(View.GONE, speedo.getVisibility());

        // 2. Exit SPLIT mode to WIDE mode (width=1000, height=600)
        layout.setSplit(false);
        layout.measure(
                View.MeasureSpec.makeMeasureSpec(1000, View.MeasureSpec.EXACTLY),
                View.MeasureSpec.makeMeasureSpec(600, View.MeasureSpec.EXACTLY));
        layout.layout(0, 0, 1000, 600);

        assertEquals(GlassDashboardLayout.Mode.WIDE, layout.getMode());
        assertEquals(View.VISIBLE, speedo.getVisibility());
    }

    @Test
    public void testQuickBarAdaptiveSlotBudget() {
        Context ctx = RuntimeEnvironment.getApplication();
        GlassQuickBarView quickBar = new GlassQuickBarView(ctx);
        quickBar.init(new GlassQuickBarManager(new me.aap.utils.pref.BasicPreferenceStore()), null);

        // Compact measure: width < 550dp (e.g. 400px with density=1.0)
        quickBar.measure(
                View.MeasureSpec.makeMeasureSpec(400, View.MeasureSpec.EXACTLY),
                View.MeasureSpec.makeMeasureSpec(60, View.MeasureSpec.EXACTLY));

        assertEquals(4, quickBar.getActiveSlotCount());

        // Wide measure: width >= 550dp (e.g. 800px with density=1.0)
        quickBar.measure(
                View.MeasureSpec.makeMeasureSpec(800, View.MeasureSpec.EXACTLY),
                View.MeasureSpec.makeMeasureSpec(60, View.MeasureSpec.EXACTLY));

        assertEquals(6, quickBar.getActiveSlotCount());
    }

    @Test
    public void testRefreshAppearanceDayNightPropagation() {
        Context ctx = RuntimeEnvironment.getApplication();
        GlassDashboardLayout layout = new GlassDashboardLayout(ctx);

        me.aap.fermata.ui.glass.speedo.GlassSpeedoTripView speedo = new me.aap.fermata.ui.glass.speedo.GlassSpeedoTripView(ctx);
        GlassNavWeatherView navWeather = new GlassNavWeatherView(ctx);
        me.aap.fermata.ui.glass.media.GlassMediaPlayerView media = new me.aap.fermata.ui.glass.media.GlassMediaPlayerView(ctx);
        GlassQuickBarView quickBar = new GlassQuickBarView(ctx);
        quickBar.init(new GlassQuickBarManager(new me.aap.utils.pref.BasicPreferenceStore()), null);

        layout.setViews(null, speedo, navWeather, media, quickBar);

        layout.measure(
                View.MeasureSpec.makeMeasureSpec(800, View.MeasureSpec.EXACTLY),
                View.MeasureSpec.makeMeasureSpec(300, View.MeasureSpec.EXACTLY));
        layout.layout(0, 0, 800, 300);

        // Call refreshAppearance directly
        layout.refreshAppearance();

        assertNotNull(layout.getBackground());
    }
}
