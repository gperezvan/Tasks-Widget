package io.github.gperezvan.taskswidget;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.assertTrue;

import android.app.Activity;
import android.app.Instrumentation;
import android.content.Context;
import android.content.Intent;
import android.util.SizeF;
import android.view.View;
import android.widget.FrameLayout;
import android.widget.ImageView;
import android.widget.RemoteViews;

import androidx.test.ext.junit.runners.AndroidJUnit4;
import androidx.test.platform.app.InstrumentationRegistry;

import org.junit.Test;
import org.junit.runner.RunWith;

import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;

@RunWith(AndroidJUnit4.class)
public class WidgetTest {
    private final Instrumentation device = InstrumentationRegistry.getInstrumentation();
    private final Context context = device.getTargetContext();

    private static String body() {
        StringBuilder b = new StringBuilder("{\"values\":[[\"Day\",\"New\",\"Done\"]");
        for (int i = 6; i >= 0; i--) {
            LocalDate d = LocalDate.now().minusDays(i);
            b.append(String.format(java.util.Locale.ROOT, ",[\"%02d-%02d\",\"%d\",\"%d\"]", d.getMonthValue(), d.getDayOfMonth(), 5 + i, i));
        }
        return b + "]}";
    }

    @Test
    public void readsTheScript() throws Exception {
        Week week = new Week(Store.rows(body()), LocalDate.now());
        assertEquals(7, week.days.size());
        assertTrue(week.isToday());
        assertEquals("38%", week.percent());
        assertEquals(LocalDate.of(2026, 12, 31), Week.dateOf("12-31", LocalDate.of(2027, 1, 2)));
        assertEquals(LocalDate.of(2028, 2, 29), Week.dateOf("02-29", LocalDate.of(2028, 3, 2)));
        assertTrue(Store.isAddress("https://script.google.com/macros/s/AK_a-1/exec"));
        assertFalse(Store.isAddress("https://example.com/macros/s/AK/exec"));
    }

    @Test
    public void drawsEachSizeAsTheLauncherDoes() {
        new Store(context).setUrl("https://script.google.com/macros/s/test/exec");
        float[][] sizes = {{312, 174}, {374, 204}, {312, 99}, {270, 204}, {179, 204}, {140, 170}, {179, 419}, {374, 419}, {374, 500}};
        for (boolean data : new boolean[]{false, true}) {
            if (data) new Store(context).setBody(body());
            for (float[] s : sizes) {
                RemoteViews views = TasksWidget.views(context, List.of(new SizeF(s[0], s[1])), false);
                device.runOnMainSync(() -> {
                    View root = views.apply(context, new FrameLayout(context));
                    float d = context.getResources().getDisplayMetrics().density;
                    root.measure(View.MeasureSpec.makeMeasureSpec((int) (s[0] * d), View.MeasureSpec.EXACTLY), View.MeasureSpec.makeMeasureSpec((int) (s[1] * d), View.MeasureSpec.EXACTLY));
                    root.layout(0, 0, root.getMeasuredWidth(), root.getMeasuredHeight());
                    assertNotNull(((ImageView) root.findViewById(R.id.picture)).getDrawable());
                    View refresh = root.findViewById(R.id.refresh);
                    assertTrue(refresh.hasOnClickListeners());
                    assertTrue(refresh.getLeft() >= 0 && refresh.getTop() >= -8 * d && refresh.getRight() <= root.getWidth() + 8 * d && refresh.getWidth() > 40 * d);
                });
            }
        }
        List<SizeF> two = new ArrayList<>(List.of(new SizeF(312, 174), new SizeF(620, 120)));
        assertNotNull(TasksWidget.views(context, two, true));
    }

    @Test
    public void refreshAndSetupOpenWithoutCrashing() throws Exception {
        context.sendBroadcast(new Intent(context, TasksWidget.class).setAction(TasksWidget.REFRESH));
        Activity screen = device.startActivitySync(new Intent(context, MainActivity.class).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK));
        assertNotNull(screen);
        Thread.sleep(8000);
        assertFalse(screen.isDestroyed());
        screen.finish();
    }
}
