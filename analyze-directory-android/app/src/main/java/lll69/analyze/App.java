package lll69.analyze;

import android.app.Application;
import android.content.Context;
import android.os.StrictMode;
import android.preference.PreferenceManager;

import java.util.ArrayList;
import java.util.HashMap;

import static lll69.analyze.MainActivity.MAX_LEVEL;

import lll69.analyze.v1.AnalyzeService;
import lll69.analyze.v1.Utils;
import lll69.analyze.v2.AnalyzeService2;
import lll69.analyze.v2.AnalyzeThreadNative;

public class App extends Application {
    private static App app;
    public ArrayList<AnalyzeService.TaskThread> threadList = new ArrayList<>();
    public HashMap<String, AnalyzeThreadNative> threadList2 = new HashMap<>();

    @Override
    public void onCreate() {
        super.onCreate();
        app = this;
        disableStrictMode();
        Utils.setMaxLevel(App.readIntPref(this, MAX_LEVEL, Integer.MAX_VALUE));
    }

    public static App getApp() {
        return app;
    }

    public static void disableStrictMode() {
        // file:// Uri
        try {
            if (StrictMode.getVmPolicy() != StrictMode.VmPolicy.LAX)
                StrictMode.setVmPolicy(StrictMode.VmPolicy.LAX);
        } catch (Throwable e) {
            e.printStackTrace();
        }
    }

    public static void assertion(boolean assertion) throws AssertionError {
        if (!assertion) throw new AssertionError();
    }

    public static void writeIntPref(Context context, String pref, int value) {
        PreferenceManager.getDefaultSharedPreferences(context).edit().putInt(pref, value).apply();
    }

    public static int readIntPref(Context context, String pref, int defValue) {
        return PreferenceManager.getDefaultSharedPreferences(context).getInt(pref, defValue);
    }
}
