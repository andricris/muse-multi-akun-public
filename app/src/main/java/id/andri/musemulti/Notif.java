package id.andri.musemulti;

import android.app.Notification;
import android.app.NotificationChannel;
import android.app.NotificationManager;
import android.app.PendingIntent;
import android.content.Context;
import android.content.Intent;
import android.os.Build;

/**
 * Notifikasi lokal badge akun (v3.0): approval tertunda + pesan masuk.
 * Ketuk notifikasi membuka Beranda dengan perintah membuka slot akun
 * itu (lewat MainActivity supaya kunci PIN tetap dihormati).
 * Tanpa izin POST_NOTIFICATIONS (Android 13+) notifikasi dilewati —
 * badge di kartu Beranda tetap tampil.
 */
public class Notif {
    public static final String CHANNEL_APPROVAL = "approval_muse";
    public static final String CHANNEL_MESSAGE = "pesan_muse";

    public static boolean permitted(Context ctx) {
        if (Build.VERSION.SDK_INT < 33) return true;
        return ctx.checkSelfPermission(
                android.Manifest.permission.POST_NOTIFICATIONS)
                == android.content.pm.PackageManager.PERMISSION_GRANTED;
    }

    private static NotificationManager manager(Context ctx) {
        return (NotificationManager)
                ctx.getSystemService(Context.NOTIFICATION_SERVICE);
    }

    private static void ensureChannels(Context ctx) {
        NotificationManager nm = manager(ctx);
        if (nm == null) return;
        NotificationChannel approval = new NotificationChannel(
                CHANNEL_APPROVAL, "Approval Muse",
                NotificationManager.IMPORTANCE_HIGH);
        approval.setDescription(
                "Permintaan persetujuan Muse yang menunggu tindakan");
        nm.createNotificationChannel(approval);
        NotificationChannel message = new NotificationChannel(
                CHANNEL_MESSAGE, "Pesan Masuk Muse",
                NotificationManager.IMPORTANCE_DEFAULT);
        message.setDescription("Balasan baru dari akun Muse lain");
        nm.createNotificationChannel(message);
    }

    private static PendingIntent openSlotIntent(Context ctx, int slot,
                                                String accountName) {
        Intent intent = new Intent(ctx, MainActivity.class);
        intent.setFlags(Intent.FLAG_ACTIVITY_NEW_TASK
                | Intent.FLAG_ACTIVITY_CLEAR_TOP
                | Intent.FLAG_ACTIVITY_SINGLE_TOP);
        intent.putExtra("open_slot", slot);
        intent.putExtra("open_name", accountName == null ? "" : accountName);
        return PendingIntent.getActivity(ctx, 7000 + slot, intent,
                PendingIntent.FLAG_UPDATE_CURRENT
                        | PendingIntent.FLAG_IMMUTABLE);
    }

    private static void show(Context ctx, String channel, int id,
                             String title, String text,
                             int slot, String accountName) {
        if (!permitted(ctx)) return;
        NotificationManager nm = manager(ctx);
        if (nm == null) return;
        ensureChannels(ctx);
        Notification n = new Notification.Builder(ctx, channel)
                .setSmallIcon(android.R.drawable.sym_action_chat)
                .setContentTitle(title)
                .setContentText(text)
                .setStyle(new Notification.BigTextStyle().bigText(text))
                .setContentIntent(openSlotIntent(ctx, slot, accountName))
                .setAutoCancel(true)
                .build();
        try {
            nm.notify(id, n);
        } catch (SecurityException ignored) {
            // Izin dicabut di tengah jalan: badge kartu tetap jalan.
        }
    }

    public static void approval(Context ctx, int slot, String accountName,
                                int count) {
        show(ctx, CHANNEL_APPROVAL, 8000 + slot,
                "Approval menunggu — " + accountName,
                count + " permintaan persetujuan menunggu tindakanmu.",
                slot, accountName);
    }

    public static void message(Context ctx, int slot, String accountName,
                               int unread) {
        show(ctx, CHANNEL_MESSAGE, 9000 + slot,
                "Pesan baru — " + accountName,
                unread > 1
                        ? unread + " balasan baru belum dibuka."
                        : "Ada balasan baru yang belum dibuka.",
                slot, accountName);
    }

    public static void cancelMessage(Context ctx, int slot) {
        NotificationManager nm = manager(ctx);
        if (nm != null) nm.cancel(9000 + slot);
    }

    public static void cancelAll(Context ctx, int slot) {
        NotificationManager nm = manager(ctx);
        if (nm == null) return;
        nm.cancel(8000 + slot);
        nm.cancel(9000 + slot);
    }
}
