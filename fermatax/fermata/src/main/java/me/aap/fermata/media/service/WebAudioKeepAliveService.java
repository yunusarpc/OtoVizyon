package me.aap.fermata.media.service;

import static android.content.pm.ServiceInfo.FOREGROUND_SERVICE_TYPE_MEDIA_PLAYBACK;

import android.app.Notification;
import android.app.NotificationChannel;
import android.app.NotificationManager;
import android.app.PendingIntent;
import android.app.Service;
import android.content.Context;
import android.content.Intent;
import android.os.Build;
import android.os.IBinder;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.core.app.NotificationCompat;
import androidx.core.app.ServiceCompat;
import androidx.core.content.ContextCompat;

import me.aap.fermata.R;
import me.aap.utils.log.Log;

/** Keeps the process in the foreground while a web page (YouTube Music) plays in the background. */
public class WebAudioKeepAliveService extends Service {
	private static final String CHANNEL = "web_audio";
	private static final int NOTIFICATION_ID = 0x5747;

	public static void start(@NonNull Context ctx) {
		try {
			ContextCompat.startForegroundService(ctx, new Intent(ctx, WebAudioKeepAliveService.class));
		} catch (RuntimeException ex) {
			Log.e(ex, "Failed to start the web audio service");
		}
	}

	public static void stop(@NonNull Context ctx) {
		ctx.stopService(new Intent(ctx, WebAudioKeepAliveService.class));
	}

	@Override
	public int onStartCommand(Intent intent, int flags, int startId) {
		if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
			NotificationManager nm = getSystemService(NotificationManager.class);
			if (nm != null) {
				nm.createNotificationChannel(new NotificationChannel(CHANNEL,
						getString(R.string.hub_youtube_music), NotificationManager.IMPORTANCE_LOW));
			}
		}

		NotificationCompat.Builder b = new NotificationCompat.Builder(this, CHANNEL)
				.setSmallIcon(R.drawable.notification)
				.setContentTitle(getString(R.string.hub_youtube_music))
				.setContentText(getString(R.string.hub_youtube_music_playing))
				.setOngoing(true);
		Intent launch = getPackageManager().getLaunchIntentForPackage(getPackageName());
		if (launch != null) {
			b.setContentIntent(PendingIntent.getActivity(this, 0, launch, PendingIntent.FLAG_IMMUTABLE));
		}
		Notification n = b.build();

		try {
			ServiceCompat.startForeground(this, NOTIFICATION_ID, n,
					(Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q)
							? FOREGROUND_SERVICE_TYPE_MEDIA_PLAYBACK : 0);
		} catch (RuntimeException ex) {
			Log.e(ex, "Failed to start the web audio service");
			stopSelf();
		}
		return START_NOT_STICKY;
	}

	@Override
	public void onTaskRemoved(Intent rootIntent) {
		stopSelf();
	}

	@Nullable
	@Override
	public IBinder onBind(Intent intent) {
		return null;
	}
}
