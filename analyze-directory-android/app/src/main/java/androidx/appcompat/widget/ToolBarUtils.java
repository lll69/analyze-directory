package androidx.appcompat.widget;

import android.annotation.SuppressLint;
import android.widget.TextView;

public class ToolBarUtils {
    @SuppressWarnings("RestrictedApi")
    public static TextView getTitleTextView(Toolbar toolbar) {
        return toolbar.getTitleTextView();
    }

    @SuppressWarnings("RestrictedApi")
    public static TextView getSubtitleTextView(Toolbar toolbar) {
        return toolbar.getSubtitleTextView();
    }
}
