

package lll69.fileexplorer;

import androidx.annotation.NonNull;
import androidx.recyclerview.widget.RecyclerView;

import android.content.Context;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;

import java.util.ArrayList;

public abstract class BaseAdapter<VH extends RecyclerView.ViewHolder, ITEM> extends RecyclerView.Adapter<VH> {
    public static final String SELECTION_REFRESH_EVENT = "selection_refresh_event";
    protected ArrayList<ITEM> list;
    protected int layout = -1;
    protected Context context;
    protected RecyclerView recyclerView;
    protected ArrayList<VH> holders = null;

    public interface OnItemClickListener {
        default void onItemClick(View item, int position) {
            onItemClick(item, position, position);
        }

        void onItemClick(View item, int position, long id);
    }

    public interface OnItemLongClickListener {
        default boolean onItemLongClick(View item, int position) {
            return onItemLongClick(item, position, position);
        }

        boolean onItemLongClick(View item, int position, long id);
    }

    protected BaseAdapter(ArrayList<ITEM> list) {
        super();
        this.list = list;
    }

    protected BaseAdapter(ArrayList<ITEM> list, int layout) {
        super();
        this.list = list;
        this.layout = layout;
    }

    public ArrayList<ITEM> getList() {
        return list;
    }

    protected void setList(ArrayList<ITEM> list) {
        this.list = list;
    }

    @Override
    public int getItemCount() {
        return list.size();
    }


    protected abstract VH getItemHolder(View view);


    @NonNull
    @Override
    public VH onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        if (context == null) {
            context = parent.getContext();
        }
        //Log.d(getClass().getSimpleName(), "onCreateViewHolder");
        //Log.d(parent.getContext().getClass().getSimpleName(), "onCreateViewHolder");
        return getItemHolder(LayoutInflater.from(context).inflate(layout, parent, false));

    }

    protected void notifyDataChanged() {
        notifyDataSetChanged();
    }

    @Override
    public abstract void onBindViewHolder(@NonNull VH holder, int position);

    protected OnItemClickListener itemClickListener;
    protected OnItemLongClickListener itemLongClickListener;

    public void setOnItemClickListener(OnItemClickListener itemClickListener) {
        this.itemClickListener = itemClickListener;
    }

    public void setOnItemLongClickListener(OnItemLongClickListener itemLongClickListener) {
        this.itemLongClickListener = itemLongClickListener;
    }

    @Override
    public long getItemId(int position) {
        return position;
    }

    public ITEM getItem(int position) {
        return list.get(position);
    }

    public int getItemPosition(ITEM item) {
        return list.indexOf(item);
    }

    public int getStringItemPosition(String item) {
        for (int i = 0; i < list.size(); i++) {
            if (item.equals(String.valueOf(list.get(i)))) {
                return i;
            }
        }
        return -1;
    }

    @Override
    public void onAttachedToRecyclerView(@NonNull RecyclerView recyclerView) {
        super.onAttachedToRecyclerView(recyclerView);
        this.recyclerView = recyclerView;
    }

    @Override
    public void onDetachedFromRecyclerView(@NonNull RecyclerView recyclerView) {
        this.recyclerView = null;
        super.onDetachedFromRecyclerView(recyclerView);
    }

    @Override
    public void onViewAttachedToWindow(@NonNull VH holder) {
        super.onViewAttachedToWindow(holder);
        if (holders != null) {
            holders.add(holder);
        }
    }

    @Override
    public void onViewDetachedFromWindow(@NonNull VH holder) {
        super.onViewDetachedFromWindow(holder);
        if (holders != null) {
            holders.remove(holder);
        }
    }

    protected class OnClickListener implements View.OnClickListener {
        @Override
        public void onClick(View v) {

        }
    }

    protected class HolderOnClickListener implements View.OnClickListener {
        private final RecyclerView.ViewHolder holder;

        public HolderOnClickListener(@NonNull RecyclerView.ViewHolder holder) {
            this.holder = holder;
        }

        public RecyclerView.ViewHolder getViewHolder() {
            return holder;
        }

        @Override
        public void onClick(View v) {
            int position = holder.getAdapterPosition();
            if (itemClickListener != null)
                itemClickListener.onItemClick(v, position, getItemId(position));
        }
    }

    protected class HolderOnLongClickListener implements View.OnLongClickListener {
        private final RecyclerView.ViewHolder holder;

        public HolderOnLongClickListener(@NonNull RecyclerView.ViewHolder holder) {
            this.holder = holder;
        }

        public RecyclerView.ViewHolder getViewHolder() {
            return holder;
        }

        @Override
        public boolean onLongClick(View v) {
            int position = holder.getAdapterPosition();
            if (itemLongClickListener != null)
                return itemLongClickListener.onItemLongClick(v, position, getItemId(position));
            return false;
        }
    }
}
