package lll69.analyze;

import android.content.Intent;
import android.os.Looper;
import android.os.Process;
import android.util.Log;

import java.io.PrintWriter;
import java.io.StringWriter;
import java.util.HashMap;

public final class CrashHandler implements Thread.UncaughtExceptionHandler {
    static final HashMap<Integer, ANRThread> anrThreads = new HashMap<>();

    @Override
    public void uncaughtException(Thread t, Throwable e) {
        final Looper looper = Looper.getMainLooper();
        if (t != looper.getThread()) {
            e.printStackTrace();
            return;
        }
        while (e != null) {
            int hash = handleANR(t, e);
            handleCrash(t, e, hash);
            e = null;
            try {
                Looper.loop();
            } catch (Throwable ex) {
                e = ex;
            }
        }
    }

    void handleCrash(Thread t, Throwable e, int hash) {
        try {
            StringWriter sw = new StringWriter();
            e.printStackTrace(new PrintWriter(sw));
            Log.e("CrashHandler", "", e);
            String info = sw.toString();
            App context = App.getApp();
            context.startActivity(new Intent(context, CrashActivity.class)
                    .putExtra(CrashActivity.EXTRA_IS_CRASH, true)
                    .putExtra(CrashActivity.EXTRA_INFO, info)
                    .putExtra(CrashActivity.EXTRA_SUMMARY, e.toString())
                    .putExtra(CrashActivity.EXTRA_HASH, hash));
        } catch (Throwable th) {
            th.printStackTrace();
        }
    }

    int handleANR(Thread t, Throwable e) {
        final ANRThread thread = new ANRThread(t);
        synchronized (anrThreads) {
            anrThreads.put(thread.hash, thread);
        }
        thread.start();
        return thread.hash;
    }

    static void handledANR(int hash) {
        synchronized (anrThreads) {
            ANRThread thread = anrThreads.get(hash);
            if (thread != null) thread.handled = true;
        }
    }

    private static class ANRThread extends Thread {
        boolean handled;
        final Thread baseThread;
        final int hash;

        ANRThread(Thread baseThread) {
            this.baseThread = baseThread;
            this.hash = hashCode();
        }

        @Override
        public void run() {
            if (handled) {
                synchronized (anrThreads) {
                    anrThreads.remove(hash);
                    return;
                }
            }
            try {
                Thread.sleep(2000);
            } catch (InterruptedException e) {
                return;
            }
            synchronized (anrThreads) {
                anrThreads.remove(hash);
            }
            if (handled) return;
            Log.e("CrashHandler", "The app stopped responding because of an exception.");
            System.exit(-1);
            Process.killProcess(Process.myPid());
            throw new InternalError();
        }
    }
}
