package lll69.analyze.v2;

import android.content.Context;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.TextView;

import java.util.List;

import androidx.recyclerview.widget.RecyclerView;

public class ArrayRAdapter<T, VH extends ArrayRAdapter<T, VH>.ItemHolder> extends RecyclerView.Adapter<VH> {
    private final Context context;
    private final LayoutInflater inflater;
    private List<T> list;
    private final int layout, textId;

    public ArrayRAdapter(Context context, List<T> list, int layout, int textId) {
        this.context = context;
        inflater = LayoutInflater.from(context);
        this.list = list;
        this.layout = layout;
        this.textId = textId;
    }

    public void setList(List<T> list) {
        this.list = list;
    }

    public T getItem(int position){
        return list.get(position);
    }

    protected View createView(ViewGroup parent) {
        return inflater.inflate(layout, parent, false);
    }

    public VH onCreateViewHolder(ViewGroup parent, int viewType) {
        return (VH) new ItemHolder(createView(parent));
    }

    @Override
    public void onBindViewHolder(VH holder, int position) {
        holder.text.setText(String.valueOf(getItem(position)));
    }

    @Override
    public int getItemCount() {
        return list.size();
    }

    public class ItemHolder extends RecyclerView.ViewHolder {
        final TextView text;

        public ItemHolder(View itemView) {
            super(itemView);
            text = itemView.findViewById(textId);
        }
    }
}
