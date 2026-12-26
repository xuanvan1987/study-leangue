package com.tuvung.app;

import android.app.*;
import android.content.*;
import android.os.Build;
import java.util.Calendar;

public class Reminder extends BroadcastReceiver {
    private static SharedPreferences prefs(Context c) { return c.getSharedPreferences("remind", 0); }

    static String get(Context c) {
        SharedPreferences p = prefs(c);
        return (p.getBoolean("on", false) ? 1 : 0) + "," + p.getInt("h", 20) + "," + p.getInt("m", 0);
    }

    static void set(Context c, boolean on, int h, int m) {
        prefs(c).edit().putBoolean("on", on).putInt("h", h).putInt("m", m).apply();
        schedule(c);
    }

    private static void schedule(Context c) {
        AlarmManager am = c.getSystemService(AlarmManager.class);
        PendingIntent pi = PendingIntent.getBroadcast(c, 0,
            new Intent(c, Reminder.class).setAction("remind"), PendingIntent.FLAG_IMMUTABLE);
        am.cancel(pi);
        SharedPreferences p = prefs(c);
        if (!p.getBoolean("on", false)) return;
        Calendar t = Calendar.getInstance();
        t.set(Calendar.HOUR_OF_DAY, p.getInt("h", 20));
        t.set(Calendar.MINUTE, p.getInt("m", 0));
        t.set(Calendar.SECOND, 0);
        if (t.getTimeInMillis() <= System.currentTimeMillis()) t.add(Calendar.DATE, 1);
        am.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, t.getTimeInMillis(), pi);
    }

    @Override
    public void onReceive(Context c, Intent i) {
        if ("remind".equals(i.getAction()) && prefs(c).getBoolean("on", false)) {
            NotificationManager nm = c.getSystemService(NotificationManager.class);
            Notification.Builder b;
            if (Build.VERSION.SDK_INT >= 26) {
                nm.createNotificationChannel(new NotificationChannel("daily", "Nhắc học", NotificationManager.IMPORTANCE_DEFAULT));
                b = new Notification.Builder(c, "daily");
            } else b = new Notification.Builder(c);
            PendingIntent open = PendingIntent.getActivity(c, 0, new Intent(c, MainActivity.class), PendingIntent.FLAG_IMMUTABLE);
            nm.notify(1, b.setSmallIcon(R.drawable.icon).setContentTitle("Đến giờ học từ vựng!")
                .setContentText("Học một bài hôm nay nhé.").setContentIntent(open).setAutoCancel(true).build());
        }
        schedule(c);
    }
}
