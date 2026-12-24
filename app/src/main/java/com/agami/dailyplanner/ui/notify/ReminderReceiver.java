package com.agami.dailyplanner.ui.notify;

import android.app.AlarmManager;
import android.app.NotificationManager;
import android.app.PendingIntent;
import android.content.BroadcastReceiver;
import android.content.Context;
import android.content.Intent;

import androidx.core.app.NotificationCompat;

import com.agami.dailyplanner.R;
import com.agami.dailyplanner.ui.MainActivity;

/**
 * Fired by {@link AlarmManager} for every reminder scheduled by
 * {@link ReminderSync}. Posts one notification on the pre-created
 * "reminders" channel and cancels its own alarm so it fires exactly once.
 *
 * <p>Extras passed in by {@link ReminderSync#scheduleAll(Context)}:
 * {@link #EXTRA_TYPE} (1 task / 2 routine / 3 occasion), {@link #EXTRA_ID}
 * (record id), {@link #EXTRA_TITLE}, {@link #EXTRA_DETAIL}, and
 * {@link #EXTRA_CODE} (the stable request code used to cancel the alarm).
 */
public class ReminderReceiver extends BroadcastReceiver {

    public static final String EXTRA_TYPE = "reminder_type";
    public static final String EXTRA_ID = "reminder_id";
    public static final String EXTRA_TITLE = "reminder_title";
    public static final String EXTRA_DETAIL = "reminder_detail";
    public static final String EXTRA_CODE = "reminder_code";

    public static final int TYPE_TASK = 1;
    public static final int TYPE_ROUTINE = 2;
    public static final int TYPE_OCCASION = 3;
    public static final int TYPE_NOTE = 4;

    private static final String CHANNEL = "reminders";

    @Override
    public void onReceive(Context context, Intent intent) {
        int type = intent.getIntExtra(EXTRA_TYPE, TYPE_TASK);
        long id = intent.getLongExtra(EXTRA_ID, 0L);
        String title = intent.getStringExtra(EXTRA_TITLE);
        if (title == null || title.isEmpty()) {
            title = "Reminder";
        }
        String detail = intent.getStringExtra(EXTRA_DETAIL);
        String text;
        switch (type) {
            case TYPE_TASK:
                text = detail != null && !detail.isEmpty() ? detail : "Task reminder";
                break;
            case TYPE_ROUTINE:
                text = detail != null && !detail.isEmpty() ? detail : "Routine reminder";
                break;
            case TYPE_OCCASION:
                text = detail != null && !detail.isEmpty() ? detail : "Occasion reminder";
                break;
            case TYPE_NOTE:
                text = detail != null && !detail.isEmpty() ? detail : "Note reminder";
                break;
            default:
                text = "Reminder";
                break;
        }

        // Tapping the notification opens the app (explicit component,
        // FLAG_IMMUTABLE).
        Intent open = new Intent(context, MainActivity.class);
        open.addFlags(Intent.FLAG_ACTIVITY_CLEAR_TOP | Intent.FLAG_ACTIVITY_NEW_TASK);
        PendingIntent content = PendingIntent.getActivity(context, (int) id, open,
                PendingIntent.FLAG_UPDATE_CURRENT | PendingIntent.FLAG_IMMUTABLE);

        NotificationCompat.Builder builder =
                new NotificationCompat.Builder(context, CHANNEL)
                        .setSmallIcon(R.drawable.ic_flag)
                        .setContentTitle(title)
                        .setContentText(text)
                        .setAutoCancel(true)
                        .setContentIntent(content);
        NotificationManager nm =
                (NotificationManager) context.getSystemService(Context.NOTIFICATION_SERVICE);
        if (nm != null) {
            nm.notify((int) id, builder.build());
        }

        // Cancel this alarm so it cannot fire again.
        int code = intent.getIntExtra(EXTRA_CODE, -1);
        if (code >= 0) {
            AlarmManager am =
                    (AlarmManager) context.getSystemService(Context.ALARM_SERVICE);
            if (am != null) {
                Intent cancelIntent = new Intent(context, ReminderReceiver.class);
                PendingIntent pi = PendingIntent.getBroadcast(context, code, cancelIntent,
                        PendingIntent.FLAG_NO_CREATE | PendingIntent.FLAG_IMMUTABLE);
                if (pi != null) {
                    am.cancel(pi);
                }
            }
        }
    }
}
