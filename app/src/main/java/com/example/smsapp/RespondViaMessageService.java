package com.example.smsapp;

import android.app.Service;
import android.content.Intent;
import android.os.IBinder;

/** پاسخ سریع به تماس با پیامک؛ فعلاً فقط برای پذیرفته شدن به‌عنوان پیامک‌رسان پیش‌فرض لازم است. */
public class RespondViaMessageService extends Service {
    @Override
    public int onStartCommand(Intent intent, int flags, int startId) {
        stopSelf();
        return START_NOT_STICKY;
    }

    @Override
    public IBinder onBind(Intent intent) {
        return null;
    }
}
