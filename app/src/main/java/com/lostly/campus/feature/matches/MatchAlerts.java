package com.lostly.campus.feature.matches;

import android.app.Notification;
import android.app.NotificationChannel;
import android.app.NotificationManager;
import android.app.PendingIntent;
import android.content.Context;
import android.content.Intent;
import android.content.SharedPreferences;
import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.core.app.NotificationCompat;
import androidx.core.app.NotificationManagerCompat;
import androidx.core.content.ContextCompat;
import com.google.firebase.auth.FirebaseUser;
import com.lostly.campus.MainActivity;
import com.lostly.campus.R;
import com.lostly.campus.data.CampusPlaces;
import com.lostly.campus.data.local.LostlyDatabase;
import com.lostly.campus.data.local.MatchDao;
import com.lostly.campus.data.local.ReportMatch;
import com.lostly.campus.data.local.ReportSync;
import com.lostly.campus.feature.account.Session;
import java.util.Collections;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Set;

/**
 * "Someone may have found your item": a phone notification for each new possible match (MatchDao).
 * While the app is open MainActivity watches the matches in Room, so the alert is immediate. While it is closed
 * MatchJobService runs {@link #checkServer} about every 15 minutes. No server sends anything, so it stays free.
 */
public final class MatchAlerts {
    /** Set on the intent that opens MainActivity, which then shows the Account tab with "Possible matches". */
    public static final String EXTRA_OPEN_MATCHES = "open_matches";

    static final String PREFS = "lostly_match_alerts";
    private static final String KEY_ANNOUNCED = "announced";
    private static final String CHANNEL = "matches";

    private MatchAlerts() { }

    /** False when the student has not allowed notifications (Android 13+) or turned them off in Settings. */
    public static boolean enabled(@NonNull Context context) {
        return NotificationManagerCompat.from(context).areNotificationsEnabled();
    }

    /** Notifies about the matches not announced before. Without permission nothing is marked, so none is missed later. */
    public static synchronized void announce(@NonNull Context context, @Nullable List<ReportMatch> matches) {
        if (matches == null || matches.isEmpty() || !enabled(context)) return;
        SharedPreferences prefs = prefs(context);
        Set<String> announced = new HashSet<>(prefs.getStringSet(KEY_ANNOUNCED, Collections.emptySet()));
        List<ReportMatch> fresh = MatchNews.fresh(matches, announced);
        if (fresh.isEmpty()) return;
        show(context, fresh);
        for (ReportMatch match : fresh) announced.add(MatchNews.key(match));
        prefs.edit().putStringSet(KEY_ANNOUNCED, announced).apply();
    }

    /** Announces what Room already knows, for example right after the student allowed notifications. */
    public static void checkLocal(@NonNull Context context) {
        FirebaseUser user = Session.currentUser(context);
        if (user == null || !enabled(context)) return;
        Context app = context.getApplicationContext();
        String uid = user.getUid();
        LostlyDatabase.WRITE_EXECUTOR.execute(() -> announce(app, matches(LostlyDatabase.get(app), uid)));
    }

    /**
     * Downloads the reports posted since the last visit, then announces new matches. Blocks, so call it off the main
     * thread. Stops before reading Firestore when nobody could be notified: signed out, notifications off, or no open
     * lost report.
     */
    static void checkServer(@NonNull Context context) throws Exception {
        FirebaseUser user = Session.currentUser(context);
        if (user == null || !enabled(context)) return;
        LostlyDatabase database = LostlyDatabase.get(context);
        if (database.reports().openLostCount(user.getUid()) == 0) return;
        ReportSync.fetchNew(database);
        announce(context, matches(database, user.getUid()));
    }

    /** On sign-out: forget the announced matches and remove this student's notifications. */
    public static synchronized void clear(@NonNull Context context) {
        prefs(context).edit().remove(KEY_ANNOUNCED).apply();
        NotificationManagerCompat.from(context).cancelAll();
    }

    private static List<ReportMatch> matches(LostlyDatabase database, String uid) {
        return database.matches().now(uid, MatchDao.DEFAULT_DAYS, MatchDao.LIMIT);
    }

    private static void show(Context context, List<ReportMatch> fresh) {
        // The language chosen in the app, also when the background job runs on Android 12 and older.
        Context texts = ContextCompat.getContextForLanguage(context);
        NotificationManager manager = context.getSystemService(NotificationManager.class);
        // Creating a channel that exists only updates its name.
        manager.createNotificationChannel(new NotificationChannel(CHANNEL,
                texts.getString(R.string.match_alerts_channel), NotificationManager.IMPORTANCE_HIGH));

        ReportMatch first = fresh.get(0);
        String title;
        String text;
        if (fresh.size() == 1) {
            Locale locale = texts.getResources().getConfiguration().getLocales().get(0);
            title = texts.getString(R.string.match_alert_title);
            text = texts.getString(R.string.match_alert_text, first.foundTitle, first.lostTitle,
                    CampusPlaces.label(first.foundLocation, locale));
        } else {
            title = texts.getString(R.string.match_alert_many_title, fresh.size());
            text = texts.getString(R.string.match_alert_many_text);
        }
        Intent open = new Intent(context, MainActivity.class)
                .putExtra(EXTRA_OPEN_MATCHES, true)
                .setFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_CLEAR_TOP
                        | Intent.FLAG_ACTIVITY_SINGLE_TOP);
        PendingIntent tap = PendingIntent.getActivity(context, 0, open,
                PendingIntent.FLAG_UPDATE_CURRENT | PendingIntent.FLAG_IMMUTABLE);
        Notification notification = new NotificationCompat.Builder(context, CHANNEL)
                .setSmallIcon(R.drawable.ic_match_alert)
                .setColor(ContextCompat.getColor(context, R.color.primary))
                .setContentTitle(title)
                .setContentText(text)
                .setStyle(new NotificationCompat.BigTextStyle().bigText(text))
                .setPriority(NotificationCompat.PRIORITY_HIGH)
                .setAutoCancel(true)
                .setContentIntent(tap)
                .build();
        manager.notify(MatchNews.key(first).hashCode(), notification);
    }

    static SharedPreferences prefs(Context context) {
        return context.getApplicationContext().getSharedPreferences(PREFS, Context.MODE_PRIVATE);
    }
}
