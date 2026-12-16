package lll69.analyze.v2;

import android.app.NotificationManager;
import android.app.PendingIntent;
import android.app.Service;
import android.content.Intent;
import android.os.Handler;
import android.os.IBinder;
import android.text.TextUtils;

import java.util.Map;

import androidx.core.app.NotificationCompat;

import lll69.analyze.v1.AnalyzeService;
import lll69.analyze.v2.AnalyzeActivity2;
import lll69.analyze.v2.AnalyzeService2;
import lll69.analyze.App;
import lll69.analyze.R;

import static lll69.analyze.MainActivity.NOTIFY;

public class AnalyzeService2 extends Service implements Runnable {
    public static final String EXTRA_PATH = AnalyzeService.EXTRA_PATH;
    private Handler handler;

    @Override
    public void onCreate() {
        super.onCreate();
        handler = new Handler();
        handler.post(this);
    }

    @Override
    public IBinder onBind(Intent intent) {
        return null;
    }

    @Override
    public int onStartCommand(Intent intent, int flags, int startId) {
        Map<String, IAnalyzeThreadNative> threadList = App.getApp().threadList2;
        String path = intent.getStringExtra(EXTRA_PATH);
        if (TextUtils.isEmpty(path))
            path = "/storage/emulated/0";
        if (!threadList.containsKey(path)) {
            TaskThread thread = new TaskThread(startId, path);
            threadList.put(path, thread);
            thread.start();
        } else {
            stopSelf(startId);
        }
        return super.onStartCommand(intent, flags, startId);
    }

    @Override
    public void run() {
        handler.postDelayed(this, 128);
        notify(true);
    }

    public void notify(boolean foreground) {
        for (IAnalyzeThreadNative thread : App.getApp().threadList2.values()) {
            if (!(thread instanceof TaskThread)) continue;
            TaskThread t = (TaskThread) thread;
            if (t.start) {
                if (!t.end)
                    t.notify.setContentTitle(getString(R.string.analyze_details_no_progress, t.path));
                else
                    t.notify.setContentTitle(getString(R.string.analyze_finished, t.path));
                t.notify.setProgress(1, 1, !t.end);
                if (foreground)
                    startForeground(t.startId | 0x10000, t.notify.build());
                else
                    ((NotificationManager) getSystemService(NOTIFICATION_SERVICE))
                            .notify(t.startId | 0x10000, t.notify.build());
            }
        }
    }

    @Override
    public void onDestroy() {
        super.onDestroy();
        handler.removeCallbacks(this);
        notify(false);
    }

    public class TaskThread extends AnalyzeThreadNative {
        final int startId;
        long startTime, endTime;
        final NotificationCompat.Builder notify;

        public TaskThread(int startId, String path) {
            super(path);
            this.startId = startId;
            notify = new NotificationCompat.Builder(AnalyzeService2.this, NOTIFY).setSmallIcon(R.drawable.ic_folder_white_24dp);
        }

        @Override
        public synchronized void start() {
            notify.setContentIntent(
                    PendingIntent.getActivity(AnalyzeService2.this, startId,
                            new Intent(AnalyzeService2.this, AnalyzeActivity2.class)
                                    .putExtra(EXTRA_PATH, path), 0));
            super.start();
        }

        @Override
        public void run() {
            startTime = System.currentTimeMillis();
            super.run();
            endTime = System.currentTimeMillis();
            stopSelf(startId);
        }
    }
}
