package lll69.analyze.v2;

import android.content.Context;
import android.content.DialogInterface;
import android.view.LayoutInflater;
import android.view.View;
import android.widget.ArrayAdapter;
import android.widget.Spinner;

import java.util.Arrays;
import java.util.Collections;
import java.util.Comparator;
import java.util.List;

import androidx.appcompat.app.AlertDialog;
import lll69.analyze.R;

public class SortDialog extends AlertDialog implements DialogInterface.OnClickListener {
    Spinner sortMethodSpinner;
    Spinner sortDirectionSpinner;
    private OnClickListener listener;
    static final Comparator<FileItem> SIZE_COMPARATOR = ((o1, o2) -> Long.compare(o1.size, o2.size));
    static final Comparator<FileItem> SIZE_COMPARATOR_REVERSE = ((o1, o2) -> Long.compare(o2.size, o1.size));
    static final Comparator<FileItem> DEPTH_COMPARATOR = ((o1, o2) -> Short.compare(o1.depth, o2.depth));
    static final Comparator<FileItem> DEPTH_COMPARATOR_REVERSE = ((o1, o2) -> Short.compare(o2.depth, o1.depth));
    static final Comparator<FileItem> LAST_MOD_COMPARATOR = ((o1, o2) -> Long.compare(o1.lastModified, o2.lastModified));
    static final Comparator<FileItem> LAST_MOD_COMPARATOR_REVERSE = ((o1, o2) -> Long.compare(o2.lastModified, o1.lastModified));
    static final Comparator<FileItem> NAME_COMPARATOR = new Comparator<FileItem>() {
        @Override
        public int compare(FileItem o1, FileItem o2) {
            String name1 = String.valueOf(o1.name);
            String name2 = String.valueOf(o2.name);
            String nameLow1 = StringCache.getLow(name1);
            String nameLow2 = StringCache.getLow(name2);
            int result = nameLow1.compareTo(nameLow2);
            if (result != 0) {
                return result;
            }
            return name1.compareTo(name2);
        }
    };
    static final Comparator<FileItem> NAME_COMPARATOR_REVERSE = Collections.reverseOrder(NAME_COMPARATOR);
    private static final List<Comparator<FileItem>> comparators = Arrays.asList(
            null,
            NAME_COMPARATOR,
            SIZE_COMPARATOR,
            DEPTH_COMPARATOR,
            LAST_MOD_COMPARATOR
    );
    private static final List<Comparator<FileItem>> reversedComparators = Arrays.asList(
            null,
            NAME_COMPARATOR_REVERSE,
            SIZE_COMPARATOR_REVERSE,
            DEPTH_COMPARATOR_REVERSE,
            LAST_MOD_COMPARATOR_REVERSE
    );

    public SortDialog(Context context) {
        super(context);
        View view = LayoutInflater.from(context).inflate(R.layout.dialog_sort, null, false);
        setView(view);
        setTitle(R.string.sort);
        setButton(BUTTON_NEGATIVE, context.getString(R.string.cancel), (OnClickListener) this);
        setButton(BUTTON_POSITIVE, context.getString(R.string.ok), (OnClickListener) this);
        sortMethodSpinner = view.findViewById(R.id.sort_method);
        sortDirectionSpinner = view.findViewById(R.id.sort_direction);
        sortMethodSpinner.setAdapter(new ArrayAdapter<>(context, android.R.layout.simple_list_item_1, new String[]{
                context.getString(R.string.sort_null),
                context.getString(R.string.sort_name),
                context.getString(R.string.sort_size),
                context.getString(R.string.sort_depth),
                context.getString(R.string.sort_last_mod)
        }));
        sortDirectionSpinner.setAdapter(new ArrayAdapter<>(context, android.R.layout.simple_list_item_1, new String[]{
                context.getString(R.string.sort_ascending),
                context.getString(R.string.sort_descending)
        }));
    }

    public void setButtonClickListener(OnClickListener listener) {
        this.listener = listener;
    }

    public Comparator<FileItem> selectedComparator() {
        if (sortDirectionSpinner.getSelectedItemPosition() == 0) {
            return comparators.get(sortMethodSpinner.getSelectedItemPosition());
        } else {
            return reversedComparators.get(sortMethodSpinner.getSelectedItemPosition());
        }
    }

    public void selectComparator(Comparator<FileItem> comparator) {
        if (comparator == null) {
            sortMethodSpinner.setSelection(0);
            sortDirectionSpinner.setSelection(0);
        } else {
            int index = comparators.indexOf(comparator);
            if (index != -1) {
                sortMethodSpinner.setSelection(index);
                sortDirectionSpinner.setSelection(0);
            }
            index = reversedComparators.indexOf(comparator);
            if (index != -1) {
                sortMethodSpinner.setSelection(index);
                sortDirectionSpinner.setSelection(1);
            }
        }
    }

    @Override
    public void onClick(DialogInterface dialog, int which) {
        if (listener != null) {
            listener.onClick(dialog, which);
        }
    }
}
