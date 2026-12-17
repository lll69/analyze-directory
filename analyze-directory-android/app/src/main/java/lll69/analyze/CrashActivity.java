/*
 * Copyright 2022-2026 lll69
 *
 * Licensed under the Apache License, Version 2.0 (the "License");
 * you may not use this file except in compliance with the License.
 * You may obtain a copy of the License at
 *
 *     http://www.apache.org/licenses/LICENSE-2.0
 *
 * Unless required by applicable law or agreed to in writing, software
 * distributed under the License is distributed on an "AS IS" BASIS,
 * WITHOUT WARRANTIES OR CONDITIONS OF ANY KIND, either express or implied.
 * See the License for the specific language governing permissions and
 * limitations under the License.
 */

package lll69.analyze;

import android.app.Activity;
import android.content.Context;
import android.content.Intent;
import android.os.Bundle;
import android.os.Process;
import android.text.method.ScrollingMovementMethod;
import android.view.ActionMode;
import android.view.View;
import android.view.ViewGroup;
import android.widget.LinearLayout;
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
        ScrollView sv = null;
        try {
            // ScrollView initializes EdgeEffect in constructor so OutOfMemoryError is possible
            sv = new ScrollView(this);
        } catch (OutOfMemoryError ignored) {
        }
        TextView tv = new CrashTextView(this);
        if (sv == null) {
            try {
                tv.setMovementMethod(ScrollingMovementMethod.getInstance());
            } catch (OutOfMemoryError ignored) {
            }
            setContentView(tv);
        } else {
            try {
                tv.setLayoutParams(new ScrollView.LayoutParams(MATCH_PARENT, WRAP_CONTENT));
            } catch (OutOfMemoryError ignored) {
            }
            try {
                sv.addView(tv);
                setContentView(sv);
            } catch (OutOfMemoryError e) {
                try {
                    tv.setMovementMethod(ScrollingMovementMethod.getInstance());
                } catch (OutOfMemoryError ignored) {
                }
                setContentView(tv);
            }
        }
        try {
            Intent intent = getIntent();
            final String infoOrigin = intent.getStringExtra(EXTRA_INFO);
            String summary = intent.getStringExtra(EXTRA_SUMMARY);
            summary = getString(R.string.crash_info) + summary;
            tv.setText(summary);
            if (infoOrigin == null) {
                tv.setTextIsSelectable(true);
            } else {
                tv.setOnClickListener(new View.OnClickListener() {
                    @Override
                    public void onClick(View v) {
                        tv.setOnClickListener(null);
                        tv.setOnLongClickListener(null);
                        tv.setText(infoOrigin);
                        tv.setTextIsSelectable(true);
                    }
                });
            }
        } catch (Throwable e) {
            e.printStackTrace();
        }
        try {
            tv.setOnLongClickListener(new View.OnLongClickListener() {
                @Override
                public boolean onLongClick(View v) {
                    System.exit(-1);
                    Process.killProcess(Process.myPid());
                    throw new InternalError();
                }
            });
        } catch (OutOfMemoryError ignored) {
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

    @Override
    public void onBackPressed() {
        finish();
    }

    @SuppressWarnings("AppCompatCustomView")
    private static final class CrashTextView extends TextView {
        public CrashTextView(Context context) {
            super(context);
        }

        @Override
        public ActionMode startActionMode(ActionMode.Callback callback, int type) {
            return super.startActionMode(callback, ActionMode.TYPE_PRIMARY);
        }
    }
}
