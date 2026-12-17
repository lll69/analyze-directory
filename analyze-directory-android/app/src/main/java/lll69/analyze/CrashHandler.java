package lll69.analyze;

import android.content.Intent;
import android.os.Looper;
import android.os.Process;
import android.util.Log;

import java.io.PrintWriter;
import java.io.StringWriter;
import java.util.HashMap;

import lll69.util.Singleton;

public final class CrashHandler implements Thread.UncaughtExceptionHandler {
    public static final String TAG = "CrashHandler";
    public final Thread.UncaughtExceptionHandler originalHandler;
    static final HashMap<Integer, ANRThread> anrThreads = new HashMap<>();

    private static final Singleton<CrashHandler> SINGLETON = new Singleton<CrashHandler>() {
        @Override
        protected CrashHandler create() {
            Thread.UncaughtExceptionHandler handler = Thread.getDefaultUncaughtExceptionHandler();
            while (handler instanceof CrashHandler) {
                handler = ((CrashHandler) handler).originalHandler;
            }
            return new CrashHandler(handler);
        }
    };

    public static CrashHandler getInstance() {
        return SINGLETON.get();
    }

    private CrashHandler(Thread.UncaughtExceptionHandler originalHandler) {
        this.originalHandler = originalHandler;
    }

    @Override
    public void uncaughtException(Thread t, Throwable e) {
        final Looper looper = Looper.getMainLooper();
        if (t != looper.getThread()) {
            Log.e(TAG, "", e);
            return;
        }
        while (e != null) {
            if (e instanceof OutOfMemoryError) releaseMemory();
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
                    .putExtra(CrashActivity.EXTRA_HASH, hash)
                    .setFlags(Intent.FLAG_ACTIVITY_NEW_TASK));
        } catch (Throwable th) {
            th.printStackTrace();
        }
    }

    int handleANR(Thread t, Throwable e) {
        final ANRThread thread = new ANRThread(t, e, originalHandler);
        synchronized (anrThreads) {
            anrThreads.put(thread.hash, thread);
        }
        thread.start();
        return thread.hash;
    }

    void releaseMemory() {
        try {
            App app = App.getApp();
            app.threadList.clear();
            app.threadList2.clear();
            System.gc();
        } catch (Throwable ignored) {
        }
    }

    static void handledANR(int hash) {
        synchronized (anrThreads) {
            ANRThread thread = anrThreads.get(hash);
            if (thread != null) thread.handled = true;
        }
    }

    private static class ANRThread extends Thread {
        final Thread.UncaughtExceptionHandler originalHandler;
        boolean handled;
        final Thread baseThread;
        final Throwable cause;
        final int hash;

        ANRThread(Thread baseThread, Throwable cause, Thread.UncaughtExceptionHandler originalHandler) {
            this.baseThread = baseThread;
            this.cause = cause;
            this.originalHandler = originalHandler;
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
            Log.e(TAG, "The app stopped responding because of an exception.");
            originalHandler.uncaughtException(baseThread, cause);
            throw new InternalError();
        }
    }
}
