package lll69.analyze;

import android.app.Activity;
import android.content.Context;
import android.content.Intent;
import android.os.Bundle;
import android.view.ActionMode;
import android.view.View;
import android.widget.ScrollView;
import android.widget.TextView;

import static android.view.ViewGroup.LayoutParams.MATCH_PARENT;
import static android.view.ViewGroup.LayoutParams.WRAP_CONTENT;

public final class CrashActivity extends Activity {
    public static final String EXTRA_IS_CRASH = "is_crash";
    public static final String EXTRA_SUMMARY = "summary";
    public static final String EXTRA_INFO = "info";
    public static final String EXTRA_HASH = "hash";

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        try {
            super.onCreate(savedInstanceState);
        } catch (Throwable e) {
            e.printStackTrace();
        }
        ScrollView sv = new ScrollView(this);
        TextView tv = new CrashTextView(this);
        tv.setLayoutParams(new ScrollView.LayoutParams(MATCH_PARENT, WRAP_CONTENT));
        sv.addView(tv);
        setContentView(sv);
        try {
            final String infoOrigin = getIntent().getStringExtra(EXTRA_INFO);
            String summary = getIntent().getStringExtra(EXTRA_SUMMARY);
            summary = getString(R.string.crash_info) + summary;
            tv.setText(summary);
            if (infoOrigin == null) {
                tv.setTextIsSelectable(true);
            } else {
                tv.setOnLongClickListener(new View.OnLongClickListener() {
                    @Override
                    public boolean onLongClick(View v) {
                        tv.setOnLongClickListener(null);
                        tv.setText(infoOrigin);
                        tv.setTextIsSelectable(true);
                        return true;
                    }
                });
            }
        } catch (Throwable e) {
            e.printStackTrace();
        }
    }

    @Override
    protected void onStart() {
        super.onStart();
        try {
            Intent intent = getIntent();
            if (intent.hasExtra(EXTRA_HASH)) {
                CrashHandler.handledANR(intent.getIntExtra(EXTRA_HASH, -1));
            }
        } catch (Throwable e) {
            e.printStackTrace();
        }
    }

    @SuppressWarnings("AppCompatCustomView")
    private static class CrashTextView extends TextView {
        public CrashTextView(Context context) {
            super(context);
        }

        @Override
        public ActionMode startActionMode(ActionMode.Callback callback, int type) {
            return super.startActionMode(callback, ActionMode.TYPE_PRIMARY);
        }
    }
}
