package com.example.smsapp;

import android.app.Activity;
import android.content.Intent;
import android.os.Bundle;

/** باز شدن پیامک از بیرون (مثلاً لینک smsto:) — همان صفحه‌ی اصلی را با شماره‌ی گیرنده باز می‌کند */
public class SmsSendActivity extends Activity {
    @Override
    protected void onCreate(Bundle b) {
        super.onCreate(b);
        Intent f = new Intent(this, SmsMainActivity.class);
        f.setAction(Intent.ACTION_SENDTO);
        f.setData(getIntent().getData());
        f.putExtras(getIntent());
        startActivity(f);
        finish();
    }
}
