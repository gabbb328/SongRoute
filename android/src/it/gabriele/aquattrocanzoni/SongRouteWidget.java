package it.gabriele.aquattrocanzoni;

import android.app.PendingIntent;
import android.appwidget.AppWidgetManager;
import android.appwidget.AppWidgetProvider;
import android.content.ComponentName;
import android.content.Context;
import android.content.Intent;
import android.content.SharedPreferences;
import android.widget.RemoteViews;

public class SongRouteWidget extends AppWidgetProvider {
    @Override
    public void onUpdate(Context context, AppWidgetManager manager, int[] ids) {
        for (int id : ids) update(context, manager, id);
    }

    static void update(Context context, AppWidgetManager manager, int id) {
        SharedPreferences prefs = context.getSharedPreferences("songroute", Context.MODE_PRIVATE);
        String title = prefs.getString("widget_title", "SongRoute");
        String sub = prefs.getString("widget_sub", "Casa è a quattro canzoni");
        RemoteViews views = new RemoteViews(context.getPackageName(), R.layout.widget_songroute);
        views.setTextViewText(R.id.widget_title, title);
        views.setTextViewText(R.id.widget_sub, sub);
        Intent open = new Intent(context, MainActivity.class);
        open.setFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_CLEAR_TOP);
        PendingIntent pending = PendingIntent.getActivity(context, id, open,
                PendingIntent.FLAG_UPDATE_CURRENT | PendingIntent.FLAG_IMMUTABLE);
        views.setOnClickPendingIntent(R.id.widget_root, pending);
        views.setOnClickPendingIntent(R.id.widget_casa,
                favoriteIntent(context, id + 100, "Casa"));
        views.setOnClickPendingIntent(R.id.widget_scuola,
                favoriteIntent(context, id + 200, "Scuola"));
        manager.updateAppWidget(id, views);
    }

    private static PendingIntent favoriteIntent(Context context, int code, String name) {
        Intent open = new Intent(context, MainActivity.class);
        open.setFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_CLEAR_TOP);
        open.putExtra("favorite", name);
        return PendingIntent.getActivity(context, code, open,
                PendingIntent.FLAG_UPDATE_CURRENT | PendingIntent.FLAG_IMMUTABLE);
    }

    static void refresh(Context context) {
        try {
            AppWidgetManager manager = AppWidgetManager.getInstance(context);
            int[] ids = manager.getAppWidgetIds(
                    new ComponentName(context, SongRouteWidget.class));
            for (int id : ids) update(context, manager, id);
        } catch (Exception ignored) {
        }
    }
}
