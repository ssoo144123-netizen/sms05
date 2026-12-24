package com.example.smsapp;

import android.content.BroadcastReceiver;
import android.content.Context;
import android.content.Intent;

/** پیام‌های MMS: فعلاً پشتیبانی نمی‌شود؛ این گیرنده فقط برای پذیرفته شدن به‌عنوان پیامک‌رسان پیش‌فرض لازم است. */
public class WapPushReceiver extends BroadcastReceiver {
    @Override
    public void onReceive(Context ctx, Intent intent) {
    }
}
