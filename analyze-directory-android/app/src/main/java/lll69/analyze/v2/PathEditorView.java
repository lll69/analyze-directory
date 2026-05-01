package lll69.analyze.v2;

import android.content.Context;
import android.util.AttributeSet;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewParent;
import android.widget.Button;
import android.widget.HorizontalScrollView;
import android.widget.LinearLayout;

import java.io.File;
import java.util.ArrayList;

import androidx.annotation.Nullable;
import lll69.analyze.R;

public class PathEditorView extends LinearLayout implements View.OnClickListener, View.OnLongClickListener {
    private final Context context;
    private AnalyzeActivity2 activity;
    private final LayoutInflater inflater;
    private char separator = File.separatorChar;

    public PathEditorView(Context context, @Nullable AttributeSet attrs) {
        super(context, attrs);
        this.context = context;
        inflater = LayoutInflater.from(context);
        setOrientation(HORIZONTAL);
    }

    public void setSeparator(char separator) {
        this.separator = separator;
    }

    private ArrayList<FileItem> pathCache = new ArrayList<>();
    private ArrayList<FileItem> pathSegments = new ArrayList<>();
    private final ArrayList<Button> buttons = new ArrayList<>();
    private FileItem lastItem;
    private OnItemClickListener listener;
    private boolean scrollRequested;

    private Button newButton(int index) {
        Button button = (Button) inflater.inflate(R.layout.buttonbar_button, this, false);
        button.setFocusable(false);
        button.setTag(R.id.item, index);
        button.setOnClickListener(this);
        button.setOnLongClickListener(this);
        return button;
    }

    public void setListener(OnItemClickListener listener) {
        this.listener = listener;
    }

    public void showPath(AnalyzeActivity2 activity, ArrayList<FileItem> allItems, FileItem item) {
        if (lastItem == item) {
            return;
        }
        lastItem = item;
        this.activity = activity;
        ArrayList<FileItem> segments = pathCache;
        do {
            segments.add(0, item);
            item = Utils2N.getParent(allItems, item);
        } while (item != null);

        int segmentSize = segments.size();
        int buttonSize = buttons.size();
        while (buttonSize > segmentSize) {
            Button button = buttons.remove(--buttonSize);
            removeView(button);
        }
        while (buttonSize < segmentSize) {
            Button button = newButton(buttonSize++);
            addView(button);
            buttons.add(button);
        }

        String firstText = activity.path;
        if (firstText.isEmpty() || firstText.charAt(firstText.length() - 1) != separator) {
            firstText += separator;
        }
        buttons.get(0).setText(firstText);
        for (int i = 1; i < segmentSize; i++) {
            buttons.get(i).setText((StringCache.get(segments.get(i).name) + separator));
        }

        (pathCache = pathSegments).clear();
        pathSegments = segments;
        scrollRequested = true;
        requestLayout();
        invalidate();

    }

    @Override
    protected void onLayout(boolean changed, int l, int t, int r, int b) {
        super.onLayout(changed, l, t, r, b);
        if (scrollRequested) {
            scrollRequested = false;
            ViewParent parent = getParent();
            if (parent instanceof HorizontalScrollView) {
                ((HorizontalScrollView) parent).scrollTo(getWidth(), 0);
            }
        }
    }

    @Override
    public void onClick(View v) {
        int index = (Integer) v.getTag(R.id.item);
        FileItem item = pathSegments.get(index);
        FileItem nextItem = null;
        if (index + 1 < pathSegments.size()) {
            nextItem = pathSegments.get(index + 1);
        }
        if (listener != null) {
            listener.onItemClick(item, nextItem);
        }
    }

    @Override
    public boolean onLongClick(View v) {
        if (activity != null) {
            int index = buttons.indexOf(v);
            if (index != -1) {
                activity.showItemDialog(pathSegments.get(index));
                return true;
            }
        }
        return false;
    }

    public interface OnItemClickListener {
        void onItemClick(FileItem item, FileItem nextItem);
    }
}
