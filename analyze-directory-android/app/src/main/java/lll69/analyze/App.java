package lll69.analyze;

import android.app.Application;
import android.os.StrictMode;

import java.util.ArrayList;

public class App extends Application {
    private static App app;
    public ArrayList<AnalyzeService.TaskThread> threadList = new ArrayList<>();

    @Override
    public void onCreate() {
        super.onCreate();
        app = this;
        disableStrictMode();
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
}
