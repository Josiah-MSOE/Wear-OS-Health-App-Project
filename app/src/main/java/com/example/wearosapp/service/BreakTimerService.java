package com.example.wearosapp.service;

import android.app.Notification;
import android.app.NotificationChannel;
import android.app.NotificationManager;
import android.app.Service;
import android.content.Intent;
import android.os.CountDownTimer;
import android.os.IBinder;
import android.content.pm.ServiceInfo;
import android.os.Build;

import com.example.wearosapp.presentation.BreakReminderHapticBehavior;

import java.util.HashMap;
import java.util.Map;

/**
 * Active service that's created on submit. Keeps track of the time it takes for the submitted time
 * to activate. Send out a haptic alert and notification when done
 */
public class BreakTimerService extends Service {

    // Channel for the notification to exist in
    public static final String BTC = "break_timer_channel_v2";
    public static final String ERID = "extra_reminder_id";
    public static final int NOTIFICATION_ID = 1;

    // Maps used to track the timers and their label
    private final Map<Integer, CountDownTimer> timers = new HashMap<>();
    private final Map<Integer, String> reminderLabels = new HashMap<>();

    @Override
    public int onStartCommand(Intent intent, int flags, int startId) {

        // Handle request to stop a specific timer
        if (intent != null && "action_stop".equals(intent.getAction())) {
            int reminderId = intent.getIntExtra(ERID, -1);
            if (reminderId != -1) {
                cancelTimer(reminderId);
                return START_NOT_STICKY;
            }
        }

        // Extract the timer data
        long duration = (intent != null) ? intent.getLongExtra("extra_duration_millis", 0L) : 0L;
        int reminderId = (intent != null) ? intent.getIntExtra(ERID, 0) : 0;

        // Initialize the label
        reminderLabels.put(reminderId, "Break in --:--");

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.UPSIDE_DOWN_CAKE) {
            startForeground(NOTIFICATION_ID, buildNotification(), ServiceInfo.FOREGROUND_SERVICE_TYPE_SPECIAL_USE);
        } else {
            startForeground(NOTIFICATION_ID, buildNotification());
        }

        // If timer exists with the same id, cancel the last one
        if (timers.containsKey(reminderId)) {
            timers.get(reminderId).cancel();
        }

        // Create and start counting down
        CountDownTimer cdt = new CountDownTimer(duration, 1000) {
            @Override
            public void onFinish() {
                // Trigger the physical haptic
                BreakReminderHapticBehavior.INSTANCE.triggerBreakHaptic(getApplicationContext());
                reminderLabels.put(reminderId, "Time for a break!");
                updateNotification();
                fireBreakAlert(reminderId);

                // Notify the ViewModel to remove the reminder from the list
                com.example.wearosapp.service.ReminderEventBus.INSTANCE.postReminderFinished(reminderId);
                cancelTimer(reminderId);
            }

            @Override
            public void onTick(long millisUntilFinished) {
                // Convert milliseconds into readable formats
                long hour = millisUntilFinished / 1000 / 3600;
                long min = (millisUntilFinished / 1000) % 3600 / 60;
                reminderLabels.put(reminderId, String.format("Break in %02d:%02d", hour, min));
                updateNotification();
            }
        }.start();

        timers.put(reminderId, cdt);
        return START_NOT_STICKY;
    }

    /**
     * Cancels a specific timer and removes its labels and shuts down service if no timers active
     * @param reminderId ID of the timer to cancel
     */
    private void cancelTimer(int reminderId) {
        CountDownTimer cdt = timers.get(reminderId);
        if (cdt != null) {
            cdt.cancel();
            timers.remove(reminderId);
        }
        reminderLabels.remove(reminderId);
        if (timers.isEmpty()) {
            stopSelf();
        } else {
            updateNotification();
        }
    }

    /**
     * Creates the notification used to track the remaining time before break
     * @return The notif of the current time remaining
     */
    private Notification buildNotification() {

        NotificationManager manager = (NotificationManager) getSystemService(NOTIFICATION_SERVICE);

        // Ensure the channel is created
        if (manager.getNotificationChannel(BTC) == null) {
            manager.createNotificationChannel(new NotificationChannel(BTC, "Break Timer", NotificationManager.IMPORTANCE_HIGH));
        }

        // Combine all active timer statuses into a single string block
        StringBuilder sb = new StringBuilder();
        for (String label : reminderLabels.values()) {
            if (sb.length() > 0) {
                sb.append("\n");
            }
            sb.append("• ").append(label);
        }

        return new Notification.Builder(this, BTC)
                .setContentTitle("Break Reminder(s)")
                .setContentText(sb.toString())
                .setStyle(new Notification.BigTextStyle().bigText(sb.toString()))
                .setSmallIcon(android.R.drawable.ic_lock_idle_alarm)
                .build();
    }

    /**
     * Updates the description of the notification to reflect the current time remaining
     */
    private void updateNotification() {
        NotificationManager manager = (NotificationManager) getSystemService(NOTIFICATION_SERVICE);
        manager.notify(NOTIFICATION_ID, buildNotification());
    }

    /**
     * Fires a high priority alert notification when the reminder timer completes
     * @param reminderId ID of the timer that will go off
     */
    private void fireBreakAlert(int reminderId) {
        NotificationManager manager = (NotificationManager) getSystemService(NOTIFICATION_SERVICE);

        Notification alert = new Notification.Builder(this, BTC)
                .setContentTitle("BREAK TIME!")
                .setContentText("Time for your scheduled break.")
                .setSmallIcon(android.R.drawable.ic_lock_idle_alarm)
                .setCategory(Notification.CATEGORY_ALARM)
                .setAutoCancel(true)
                .build();

        manager.notify(reminderId + 1000, alert);
    }

    @Override
    public void onDestroy() {
        super.onDestroy();
        for (CountDownTimer cdt : timers.values()) {
            cdt.cancel();
        }
        timers.clear();
        reminderLabels.clear();
    }

    @Override
    public IBinder onBind(Intent intent) { return null; }

}
