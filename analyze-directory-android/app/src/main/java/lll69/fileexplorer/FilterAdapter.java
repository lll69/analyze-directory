

package lll69.fileexplorer;

import java.util.ArrayList;
import java.util.Collections;

import androidx.annotation.CallSuper;
import androidx.recyclerview.widget.RecyclerView;


public abstract class FilterAdapter<VH extends RecyclerView.ViewHolder, ITEM> extends BaseAdapter<VH, ITEM> {
    protected ArrayList<ITEM> filterList = null;

    protected FilterAdapter(ArrayList<ITEM> list) {
        super(list);
    }

    protected FilterAdapter(ArrayList<ITEM> list, int layout) {
        super(list, layout);
    }

    public void notifyDataChanged() {
        filter();
        super.notifyDataChanged();
    }

    public ArrayList<ITEM> getFilterList() {
        return filterList == null ? getList() : filterList;
    }

    @Override
    public int getItemCount() {
        return filterList == null ? super.getItemCount() : filterList.size();
    }

    @Override
    public ITEM getItem(int position) {
        return filterList == null ? super.getItem(position) : filterList.get(position);
    }

    @Override
    public int getItemPosition(ITEM item) {
        return filterList == null ? super.getItemPosition(item) : filterList.indexOf(item);
    }

    @Override
    public int getStringItemPosition(String item) {
        ArrayList<ITEM> l = getFilterList();
        for (int i = 0; i < l.size(); i++) {
            if (item.equals(String.valueOf(l.get(i)))) {
                return i;
            }
        }
        return -1;
    }

    protected void filter() {
        if (filterList == null) filterList = new ArrayList<>();
        filterList.clear();
        filterList.addAll(list);
    }
}
