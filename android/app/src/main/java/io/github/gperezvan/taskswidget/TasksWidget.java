package io.github.gperezvan.taskswidget;

import android.app.PendingIntent;
import android.appwidget.AppWidgetManager;
import android.appwidget.AppWidgetProvider;
import android.content.ComponentName;
import android.content.Context;
import android.content.Intent;
import android.graphics.Bitmap;
import android.graphics.Canvas;
import android.graphics.drawable.Icon;
import android.net.ConnectivityManager;
import android.net.Uri;
import android.os.Bundle;
import android.util.DisplayMetrics;
import android.util.SizeF;
import android.util.TypedValue;
import android.widget.RemoteViews;

import java.time.LocalDate;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/** The widget: a picture for each size that the launcher asks for, with a tap area over the refresh button. */
public final class TasksWidget extends AppWidgetProvider {
    static final String REFRESH = "io.github.gperezvan.taskswidget.REFRESH";
    private static final String TASKS = "https://tasks.google.com/";

    /** Android calls this about every 30 minutes, and after a restart. */
    @Override
    public void onUpdate(Context context, AppWidgetManager manager, int[] ids) {
        for (int id : ids) draw(context, manager, id, false);
        if (!new Store(context).url().isEmpty()) LoadJob.start(context, false);
    }

    @Override
    public void onAppWidgetOptionsChanged(Context context, AppWidgetManager manager, int id, Bundle options) {
        draw(context, manager, id, false);
    }

    @Override
    public void onReceive(Context context, Intent intent) {
        if (!REFRESH.equals(intent.getAction())) {
            super.onReceive(context, intent);
            return;
        }
        boolean online = context.getSystemService(ConnectivityManager.class).getActiveNetwork() != null;
        if (!online) new Store(context).setFailed();
        drawAll(context, online);
        LoadJob.start(context, true);
    }

    static void drawAll(Context context, boolean loading) {
        AppWidgetManager manager = AppWidgetManager.getInstance(context);
        for (int id : manager.getAppWidgetIds(new ComponentName(context, TasksWidget.class))) draw(context, manager, id, loading);
    }

    private static void draw(Context context, AppWidgetManager manager, int id, boolean loading) {
        manager.updateAppWidget(id, views(context, sizes(manager.getAppWidgetOptions(id)), loading));
    }

    private static List<SizeF> sizes(Bundle options) {
        List<SizeF> given = options.getParcelableArrayList(AppWidgetManager.OPTION_APPWIDGET_SIZES), sizes = new ArrayList<>();
        if (given != null) for (SizeF s : given) if (s.getWidth() >= 80 && s.getHeight() >= 60 && sizes.size() < 4 && !sizes.contains(s)) sizes.add(s);
        if (sizes.isEmpty()) {
            int w = options.getInt(AppWidgetManager.OPTION_APPWIDGET_MIN_WIDTH), h = options.getInt(AppWidgetManager.OPTION_APPWIDGET_MAX_HEIGHT);
            sizes.add(new SizeF(w >= 80 ? w : 312, h >= 60 ? h : 174));
        }
        return sizes;
    }

    static RemoteViews views(Context context, List<SizeF> sizes, boolean loading) {
        // Android limits the pictures of a widget to 1.5 screens. Each size has one for light and one for dark mode.
        DisplayMetrics screen = context.getResources().getDisplayMetrics();
        float area = 0;
        for (SizeF s : sizes) area += 2 * s.getWidth() * s.getHeight();
        float scale = Math.min(screen.density, (float) Math.sqrt(1.2f * screen.widthPixels * screen.heightPixels / area));
        Map<SizeF, RemoteViews> all = new HashMap<>();
        for (SizeF s : sizes) all.put(s, view(context, s, scale, loading));
        return all.size() == 1 ? all.values().iterator().next() : new RemoteViews(all);
    }

    private static RemoteViews view(Context context, SizeF size, float scale, boolean loading) {
        Store store = new Store(context);
        LocalDate today = LocalDate.now();
        Week week = store.week(today);
        boolean ready = !store.url().isEmpty();
        long hours = (System.currentTimeMillis() - store.at()) / 3600000;
        String age = week != null && hours >= 1 ? hours + "h old" : null, empty = ready ? store.failed() ? "No tasks now" : "No data yet" : "Tap to set up";
        Bitmap[] pictures = new Bitmap[2];
        Painter painter = null;
        for (int i = 0; i < 2; i++) {
            pictures[i] = Bitmap.createBitmap(Math.max(1, Math.round(size.getWidth() * scale)), Math.max(1, Math.round(size.getHeight() * scale)), Bitmap.Config.ARGB_8888);
            Canvas canvas = new Canvas(pictures[i]);
            canvas.scale(scale, scale);
            painter = new Painter(new CanvasPen(canvas), size.getWidth(), size.getHeight(), context.getResources().getConfiguration().fontScale, today, i == 1, loading, store.failed());
            painter.draw(week, empty, age);
        }
        RemoteViews views = new RemoteViews(context.getPackageName(), R.layout.widget);
        views.setIcon(R.id.picture, "setImageIcon", Icon.createWithBitmap(pictures[0]), Icon.createWithBitmap(pictures[1]));
        views.setContentDescription(R.id.picture, week == null ? empty : describe(week));
        views.setViewLayoutMargin(R.id.refresh, RemoteViews.MARGIN_TOP, painter.refreshY - 24, TypedValue.COMPLEX_UNIT_DIP);
        views.setViewLayoutMargin(R.id.refresh, RemoteViews.MARGIN_END, size.getWidth() - painter.refreshX - 24, TypedValue.COMPLEX_UNIT_DIP);

        Intent setup = new Intent(context, MainActivity.class), open = new Intent(Intent.ACTION_VIEW, Uri.parse(TASKS)).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK);
        PendingIntent toSetup = PendingIntent.getActivity(context, 1, setup, PendingIntent.FLAG_IMMUTABLE);
        views.setOnClickPendingIntent(R.id.picture, ready ? PendingIntent.getActivity(context, 2, open, PendingIntent.FLAG_IMMUTABLE) : toSetup);
        Intent refresh = new Intent(context, TasksWidget.class).setAction(REFRESH).addFlags(Intent.FLAG_RECEIVER_FOREGROUND);
        views.setOnClickPendingIntent(R.id.refresh, ready ? PendingIntent.getBroadcast(context, 3, refresh, PendingIntent.FLAG_IMMUTABLE) : toSetup);
        return views;
    }

    private static String describe(Week week) {
        StringBuilder words = new StringBuilder(week.percent() + " productive in 7 days.");
        for (int i = week.days.size() - 1; i >= 0; i--) {
            Week.Day d = week.days.get(i);
            words.append(' ').append(Week.say(d.date, "EEEE")).append(": ").append(d.done).append(" done, ").append(d.fresh).append(" new.");
        }
        return words.toString();
    }
}
