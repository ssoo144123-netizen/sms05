package com.example.smsapp;

import android.app.Notification;
import android.app.NotificationChannel;
import android.app.NotificationManager;
import android.app.PendingIntent;
import android.content.BroadcastReceiver;
import android.content.Context;
import android.content.Intent;
import android.os.Build;
import android.provider.Telephony;
import android.telephony.SmsMessage;

/**
 * پیامک ورودی.
 * - وقتی برنامه پیامک‌رسان پیش‌فرض است: پیامک از SMS_DELIVER گرفته و در گوشی ذخیره می‌شود.
 * - وقتی پیش‌فرض نیست: فقط اعلان نشان داده می‌شود (ذخیره‌سازی با برنامه‌ی پیامک اصلی است).
 * فرستنده‌ی مسدود: اعلان نمی‌دهد و (در حالت پیش‌فرض) ذخیره نمی‌شود.
 */
public class SmsDeliverReceiver extends BroadcastReceiver {

    private static final String CHANNEL = "sms";

    @Override
    public void onReceive(Context ctx, Intent intent) {
        if (intent == null) return;
        String action = intent.getAction();
        boolean deliver = Telephony.Sms.Intents.SMS_DELIVER_ACTION.equals(action);
        boolean received = Telephony.Sms.Intents.SMS_RECEIVED_ACTION.equals(action);
        if (!deliver && !received) return;
        // وقتی برنامه پیش‌فرض است، همان پیام از SMS_DELIVER هم می‌آید؛ تکراری پردازش نمی‌شود
        if (received && SmsStore.isDefault(ctx)) return;

        SmsMessage[] msgs = Telephony.Sms.Intents.getMessagesFromIntent(intent);
        if (msgs == null || msgs.length == 0 || msgs[0] == null) return;
        String sender = msgs[0].getDisplayOriginatingAddress();
        StringBuilder body = new StringBuilder();
        for (SmsMessage m : msgs) {
            if (m != null && m.getDisplayMessageBody() != null) body.append(m.getDisplayMessageBody());
        }
        if (SmsStore.isBlocked(ctx, sender)) return;

        if (deliver) SmsStore.insert(ctx, sender, body.toString(), System.currentTimeMillis(), false);
        notifyNew(ctx, sender, body.toString());
    }

    private void notifyNew(Context ctx, String sender, String body) {
        NotificationManager nm = (NotificationManager) ctx.getSystemService(Context.NOTIFICATION_SERVICE);
        if (nm == null) return;
        Notification.Builder b;
        if (Build.VERSION.SDK_INT >= 26) {
            nm.createNotificationChannel(new NotificationChannel(CHANNEL, "پیامک", NotificationManager.IMPORTANCE_HIGH));
            b = new Notification.Builder(ctx, CHANNEL);
        } else {
            b = new Notification.Builder(ctx);
            b.setPriority(Notification.PRIORITY_HIGH);
            b.setDefaults(Notification.DEFAULT_ALL);
        }
        Intent open = new Intent(ctx, SmsMainActivity.class);
        open.setFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_CLEAR_TOP);
        open.putExtra("open_tab", 3); // تب پیامک
        open.putExtra("open_sender", sender); // گفتگوی همین فرستنده
        int flags = PendingIntent.FLAG_UPDATE_CURRENT
                | (Build.VERSION.SDK_INT >= 23 ? PendingIntent.FLAG_IMMUTABLE : 0);
        PendingIntent pi = PendingIntent.getActivity(ctx, 0, open, flags);
        b.setSmallIcon(android.R.drawable.stat_notify_chat)
                .setContentTitle(sender)
                .setContentText(body)
                .setStyle(new Notification.BigTextStyle().bigText(body))
                .setContentIntent(pi)
                .setAutoCancel(true);
        nm.notify((int) (System.currentTimeMillis() % 100000), b.build());
    }
}
