package pe.yamila.presupuesto;

import android.app.AlarmManager;
import android.app.Notification;
import android.app.NotificationChannel;
import android.app.NotificationManager;
import android.app.PendingIntent;
import android.content.Context;
import android.content.Intent;
import android.content.SharedPreferences;
import android.os.Build;

import org.json.JSONArray;
import org.json.JSONObject;

/** Guarda la lista de avisos que calcula la app y programa el siguiente. */
final class Reminders {
    private static final String PREFS = "avisos";
    private static final String CHANNEL = "tarjetas";
    /** Un aviso atrasado más de dos días (celular apagado) ya no se muestra. */
    private static final long MAX_LATE = 2L * 24 * 60 * 60 * 1000;

    private Reminders() { }

    private static SharedPreferences prefs(Context c) {
        return c.getSharedPreferences(PREFS, Context.MODE_PRIVATE);
    }

    /** Reemplaza la lista completa: [{at, title, text}], con "at" en milisegundos. */
    static synchronized void set(Context c, String json) {
        SharedPreferences p = prefs(c);
        SharedPreferences.Editor e = p.edit().putString("list", json);
        if (!p.contains("last")) e.putLong("last", System.currentTimeMillis());
        e.apply();
        scheduleNext(c);
    }

    /** Muestra lo que ya toca y programa el siguiente aviso. */
    static synchronized void fire(Context c) {
        SharedPreferences p = prefs(c);
        long now = System.currentTimeMillis();
        long last = p.getLong("last", now);
        try {
            JSONArray list = new JSONArray(p.getString("list", "[]"));
            for (int i = 0; i < list.length(); i++) {
                JSONObject o = list.getJSONObject(i);
                long at = o.getLong("at");
                if (at > last && at <= now && now - at < MAX_LATE) {
                    show(c, (int) (at / 60000L) * 31 + i, o.getString("title"), o.getString("text"));
                }
            }
        } catch (Exception ignored) { }
        p.edit().putLong("last", now).apply();
        scheduleNext(c);
    }

    private static void scheduleNext(Context c) {
        AlarmManager am = (AlarmManager) c.getSystemService(Context.ALARM_SERVICE);
        if (am == null) return;
        PendingIntent pi = PendingIntent.getBroadcast(c, 1, new Intent(c, ReminderReceiver.class),
                PendingIntent.FLAG_UPDATE_CURRENT | PendingIntent.FLAG_IMMUTABLE);
        long last = prefs(c).getLong("last", System.currentTimeMillis());
        long next = Long.MAX_VALUE;
        try {
            JSONArray list = new JSONArray(prefs(c).getString("list", "[]"));
            for (int i = 0; i < list.length(); i++) {
                long at = list.getJSONObject(i).getLong("at");
                if (at > last && at < next) next = at;
            }
        } catch (Exception ignored) { }
        if (next == Long.MAX_VALUE) am.cancel(pi);
        else am.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, next, pi);
    }

    private static void show(Context c, int id, String title, String text) {
        NotificationManager nm = (NotificationManager) c.getSystemService(Context.NOTIFICATION_SERVICE);
        if (nm == null) return;
        Notification.Builder b;
        if (Build.VERSION.SDK_INT >= 26) {
            nm.createNotificationChannel(new NotificationChannel(CHANNEL, "Tarjetas y cierre de mes",
                    NotificationManager.IMPORTANCE_DEFAULT));
            b = new Notification.Builder(c, CHANNEL);
        } else {
            b = new Notification.Builder(c);
        }
        Intent open = new Intent(c, MainActivity.class)
                .setFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_CLEAR_TOP | Intent.FLAG_ACTIVITY_SINGLE_TOP);
        b.setSmallIcon(R.drawable.ic_aviso)
                .setColor(0xFF1B339A)
                .setContentTitle(title)
                .setContentText(text)
                .setStyle(new Notification.BigTextStyle().bigText(text))
                .setVisibility(Notification.VISIBILITY_PRIVATE)
                .setAutoCancel(true)
                .setContentIntent(PendingIntent.getActivity(c, 2, open,
                        PendingIntent.FLAG_UPDATE_CURRENT | PendingIntent.FLAG_IMMUTABLE));
        try {
            nm.notify(id, b.build());
        } catch (SecurityException ignored) { }
    }
}
