

package lll69.fileexplorer;

import android.content.ClipboardManager;
import android.content.Context;
import android.content.DialogInterface;
import android.content.res.TypedArray;
import android.text.TextUtils;
import android.util.AttributeSet;
import android.view.Gravity;
import android.view.KeyEvent;
import android.view.View;
import android.view.inputmethod.InputMethodManager;
import android.widget.EditText;
import android.widget.LinearLayout;
import android.widget.Toast;

import com.google.android.material.textview.MaterialTextView;

import java.io.File;
import java.util.ArrayList;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.appcompat.app.AlertDialog;
import androidx.appcompat.widget.AppCompatImageView;
import androidx.appcompat.widget.AppCompatTextView;
import androidx.core.content.ContextCompat;
import lll69.analyze.R;

import static android.content.DialogInterface.BUTTON_NEUTRAL;
import static android.content.DialogInterface.BUTTON_POSITIVE;
import static lll69.analyze.App.assertion;

/**
 * <p>显示文件夹路径</p>
 */
public class FolderPath extends LinearLayout implements View.OnClickListener {
    public static final char FILE_SEP = '/';
    public static final String FILE_SEP_STR = "/";
    private String mPath = FILE_SEP_STR;
    private OnNavigatedListener listener;
    private final ArrayList<View> views = new ArrayList<>();
    private final Context context;
    private TypedArray attr;

    public interface OnNavigatedListener {
        void onNavigated(String path, boolean fromUser);
    }

    public FolderPath(Context context) {
        this(context, null);
    }

    public FolderPath(Context context, @Nullable AttributeSet attrs) {
        this(context, attrs, 0);
    }

    public FolderPath(Context context, @Nullable AttributeSet attrs, int defStyleAttr) {
        this(context, attrs, defStyleAttr, 0);
    }

    public FolderPath(Context context, AttributeSet attrs, int defStyleAttr, int defStyleRes) {
        super(context, attrs, defStyleAttr, defStyleRes);
        this.context = context;
        setOrientation(HORIZONTAL);
        setGravity(Gravity.CENTER_VERTICAL);
        TypedArray attributes = context.obtainStyledAttributes(attrs, R.styleable.FolderPath, defStyleAttr, defStyleRes);
        if (attributes != null) {
            setPath(attributes.getString(R.styleable.FolderPath_path));
            attributes.recycle();
        }
        if (isInEditMode())
            setPath("/storage/////emulated/////////////0/////");
        else
            refreshPath(mPath, true);
    }

    public void setOnNavigatedListener(OnNavigatedListener listener) {
        this.listener = listener;
    }

    void newTextView(String text, String path) {
        AppCompatTextView textView = new MaterialTextView(context);
        //textView.setBackground(context.getDrawable(R.attr.selectableItemBackground));
        textView.setPadding(5, 5, 5, 5);
        textView.setTag(path);
        textView.setText(text);
        textView.setBackgroundDrawable(attr.getDrawable(0));
        textView.setTextAppearance(R.style.TextAppearance_AppCompat_Title);
        //textView.setTextColor(Color.parseColor("#ffffffff"));
        //textView.setTextSize(TypedValue.COMPLEX_UNIT_SP, 20);
        textView.setOnClickListener(this);
        addView(textView);
        views.add(textView);
    }

    public String getPath() {
        return mPath;
    }

    public void refreshPath(boolean raiseEvent) {
        if (raiseEvent && listener != null)
            listener.onNavigated(mPath, false);
    }

    private void refreshPath(@NonNull String path, boolean raiseEvent) {
        mPath = path;
        insertViews(raiseEvent);
    }

    public void setPath(@Nullable String path) {
        setPath(path, true);
    }

    private String filterPath(String path) {
        if (path == null) {
            path = FILE_SEP_STR;
        }
        if (!path.startsWith(FILE_SEP_STR)) {
            path = FILE_SEP + path;
        }
        if (!path.endsWith(FILE_SEP_STR)) {
            path += FILE_SEP;
        }
        StringBuilder b = new StringBuilder(path.length());
        for (char c : path.toCharArray()) {
            if (c == FILE_SEP && b.length() != 0 && b.charAt(b.length() - 1) == FILE_SEP)
                continue;
            b.append(c);
        }
        path = b.toString();
        return path;
    }

    public void setPath(@Nullable String path, boolean raiseEvent) {
        path = filterPath(path);
        if (!path.equals(mPath)) {
            refreshPath(path, raiseEvent);
        }
    }

    private void insertViews(boolean raiseEvent) {
        attr = context.obtainStyledAttributes(new int[]{R.attr.selectableItemBackground, R.style.TextAppearance_AppCompat_Title});
        if (!mPath.equals("")) {
            views.clear();
            removeAllViewsInLayout();
            newTextView(FILE_SEP_STR, FILE_SEP_STR);
            if (mPath.length() != 1) {
                StringBuilder temp = new StringBuilder();
                String path = String.copyValueOf(mPath.toCharArray(), 1, mPath.length() - 1);
                for (int i = 0; i < path.length(); i++) {
                    if (path.charAt(i) == FILE_SEP) {
                        AppCompatImageView imageView = new AppCompatImageView(context);
                        imageView.setImageDrawable(ContextCompat.getDrawable(context, R.drawable.ic_arrow_forward_24dp));
                        imageView.setScaleType(AppCompatImageView.ScaleType.CENTER);
                        addView(imageView);
                        views.add(imageView);
                        newTextView(temp.toString(), String.copyValueOf(mPath.toCharArray(), 0, i + 1));
                        temp.delete(0, temp.length());
                    } else {
                        temp.append(path.charAt(i));
                    }
                }
            }
        }
        attr.recycle();
        requestLayout();
        invalidate();
        if (raiseEvent && listener != null && views.size() > 0) {
            listener.onNavigated(views.get(views.size() - 1).getTag().toString(), true);
        }
    }

    @Override
    public void onClick(@NonNull View v) {
        int index = views.indexOf(v);
        if (index < 0) throw null;
        int i;
        for (i = index + 1; i < views.size(); i++) {
            removeView(views.get(i));
        }
        i = index + 1;
        while (views.size() > i) {
            views.remove(i);
        }
        mPath = filterPath(v.getTag().toString() + FILE_SEP);
        if (listener != null) {
            listener.onNavigated(v.getTag().toString(), true);
        }
    }

    public static class InputPathListener implements OnClickListener {
        private final Context context;

        public InputPathListener(Context context) {
            this.context = context;
        }

        @Override
        public void onClick(View v) {
            if (!(v instanceof FolderPath)) return;
            EditText edit = new EditText(context);
            edit.setText(((FolderPath) v).getPath());
            edit.setSingleLine();
            DialogInterface.OnClickListener listener = (dialog, which) -> {
                if (which == BUTTON_NEUTRAL) {
                    edit.setText(((ClipboardManager) edit.getContext().getSystemService(Context.CLIPBOARD_SERVICE)).getText());
                } else if (which == BUTTON_POSITIVE) {
                    String t = edit.getText().toString();
                    if (TextUtils.isEmpty(t)) t = FILE_SEP_STR;
                    if (t.charAt(0) != FolderPath.FILE_SEP) t = FolderPath.FILE_SEP + t;
                    try {
                        File f = new File(t);
                        assertion(f.exists());
                        ((FolderPath) v).setPath(t);
                    } catch (Throwable e) {
                        e.printStackTrace();
                        Toast.makeText(context, R.string.permission_denied, Toast.LENGTH_SHORT).show();
                    }
                }
            };
            AlertDialog dialog = new AlertDialog.Builder(context)
                    .setTitle(R.string.input_path)
                    .setView(edit)
                    .setPositiveButton(R.string.ok, listener)
                    .setNegativeButton(R.string.cancel, listener)
                    .setNeutralButton(R.string.paste, null)
                    .show();
            dialog.getButton(BUTTON_NEUTRAL)
                    .setOnClickListener((view) ->
                            listener.onClick(dialog, BUTTON_NEUTRAL)
                    );
            edit.setOnKeyListener((arg0, keyCode, event) -> {
                switch (keyCode) {
                    case KeyEvent.KEYCODE_ENTER:
                    case KeyEvent.KEYCODE_NUMPAD_ENTER:
                    case KeyEvent.KEYCODE_DPAD_CENTER:
                        dialog.getButton(BUTTON_POSITIVE).performClick();
                        return true;
                }
                return false;
            });
            dialog.setOnDismissListener(new DialogInterface.OnDismissListener() {
                @Override
                public void onDismiss(DialogInterface dialog) {
                    InputMethodManager m = (InputMethodManager) edit.getContext().getSystemService(Context.INPUT_METHOD_SERVICE);
                    if (m.isActive()) {
                        m.hideSoftInputFromWindow(edit.getWindowToken(), 0);
                    }
                }
            });
        }
    }
}
