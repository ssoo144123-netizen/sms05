package com.example.smsapp;

import android.content.ContentValues;
import android.content.Context;
import android.database.Cursor;
import android.provider.Telephony;

import org.json.JSONArray;
import org.json.JSONException;
import org.json.JSONObject;

import java.util.ArrayList;
import java.util.List;

/** کار با پایگاه‌داده‌ی پیامک گوشی (وقتی برنامه، پیامک‌رسان پیش‌فرض است) و فهرست مسدودها */
public final class SmsStore {

    private static final String PREFS = "sms_store";

    private SmsStore() {
    }

    private static android.content.SharedPreferences prefs(Context c) {
        return c.getSharedPreferences(PREFS, Context.MODE_PRIVATE);
    }

    /** همه‌ی پیامک‌ها از گوشی، جدیدترین اول. هر مورد: s = فرستنده، b = متن، t = زمان */
    static JSONArray inbox(Context c) {
        JSONArray out = new JSONArray();
        Cursor cur = null;
        try {
            cur = c.getContentResolver().query(Telephony.Sms.CONTENT_URI,
                    new String[]{Telephony.Sms.ADDRESS, Telephony.Sms.BODY, Telephony.Sms.DATE},
                    null, null, Telephony.Sms.DATE + " DESC");
            while (cur != null && cur.moveToNext() && out.length() < 2000) {
                JSONObject o = new JSONObject();
                o.put("s", cur.getString(0) == null ? "" : cur.getString(0));
                o.put("b", cur.getString(1) == null ? "" : cur.getString(1));
                o.put("t", cur.getLong(2));
                out.put(o);
            }
        } catch (Exception ignored) {
        } finally {
            if (cur != null) cur.close();
        }
        return out;
    }

    /** آخرین ۹ رقم شماره برای مقایسه‌ی شماره‌های با قالب‌های مختلف */
    static String tail(String n) {
        if (n == null) return null;
        String d = n.replaceAll("[^0-9]", "");
        if (d.isEmpty()) return null;
        return d.length() > 9 ? d.substring(d.length() - 9) : d;
    }

    private static JSONArray blockedArray(Context c) {
        try {
            return new JSONArray(prefs(c).getString("blocked", "[]"));
        } catch (JSONException e) {
            return new JSONArray();
        }
    }

    static boolean isBlocked(Context c, String sender) {
        String want = tail(sender);
        if (want == null) return false;
        JSONArray arr = blockedArray(c);
        for (int i = 0; i < arr.length(); i++) {
            if (want.equals(tail(arr.optString(i)))) return true;
        }
        return false;
    }

    static synchronized void setBlocked(Context c, String sender, boolean on) {
        String want = tail(sender);
        if (want == null) return;
        JSONArray arr = blockedArray(c);
        JSONArray out = new JSONArray();
        for (int i = 0; i < arr.length(); i++) {
            String v = arr.optString(i);
            if (!want.equals(tail(v))) out.put(v);
        }
        if (on) out.put(sender);
        prefs(c).edit().putString("blocked", out.toString()).apply();
    }

    /** آیا این برنامه پیامک‌رسان پیش‌فرض گوشی است؟ (فقط در این حالت گوشی اجازه‌ی حذف می‌دهد) */
    static boolean isDefault(Context c) {
        String pkg = Telephony.Sms.getDefaultSmsPackage(c);
        return c.getPackageName().equals(pkg);
    }

    /** حذف یک پیامک مشخص؛ تعداد ردیف‌های حذف‌شده را برمی‌گرداند */
    static int deleteOne(Context c, String sender, long time) {
        String key = tail(sender);
        if (key == null) return 0;
        int removed = 0;
        Cursor cur = null;
        try {
            cur = c.getContentResolver().query(Telephony.Sms.CONTENT_URI,
                    new String[]{"_id", Telephony.Sms.ADDRESS},
                    Telephony.Sms.DATE + " = ?", new String[]{String.valueOf(time)}, null);
            while (cur != null && cur.moveToNext()) {
                if (key.equals(tail(cur.getString(1)))) {
                    removed += c.getContentResolver().delete(Telephony.Sms.CONTENT_URI,
                            "_id = ?", new String[]{cur.getString(0)});
                }
            }
        } catch (Exception ignored) {
        } finally {
            if (cur != null) cur.close();
        }
        return removed;
    }

    /** حذف همه‌ی پیامک‌های یک فرستنده؛ تعداد ردیف‌های حذف‌شده را برمی‌گرداند */
    static int deleteFrom(Context c, String sender) {
        String key = tail(sender);
        if (key == null) return 0;
        int removed = 0;
        Cursor cur = null;
        try {
            cur = c.getContentResolver().query(Telephony.Sms.CONTENT_URI,
                    new String[]{"_id", Telephony.Sms.ADDRESS}, null, null, null);
            while (cur != null && cur.moveToNext()) {
                if (key.equals(tail(cur.getString(1)))) {
                    removed += c.getContentResolver().delete(Telephony.Sms.CONTENT_URI,
                            "_id = ?", new String[]{cur.getString(0)});
                }
            }
        } catch (Exception ignored) {
        } finally {
            if (cur != null) cur.close();
        }
        return removed;
    }

    /** ثبت یک پیامک در پایگاه‌داده (برای دریافت و ارسال) */
    static void insert(Context c, String address, String body, long time, boolean sent) {
        ContentValues v = new ContentValues();
        v.put(Telephony.Sms.ADDRESS, address);
        v.put(Telephony.Sms.BODY, body);
        v.put(Telephony.Sms.DATE, time);
        v.put(Telephony.Sms.READ, sent ? 1 : 0);
        v.put(Telephony.Sms.SEEN, sent ? 1 : 0);
        try {
            c.getContentResolver().insert(sent ? Telephony.Sms.Sent.CONTENT_URI
                    : Telephony.Sms.Inbox.CONTENT_URI, v);
        } catch (Exception ignored) {
        }
    }
}
