

package lll69.fileexplorer;

import android.text.TextUtils;
import android.view.View;
import android.widget.TextView;

import java.lang.annotation.Annotation;
import java.util.ArrayList;
import java.util.Comparator;

import androidx.annotation.NonNull;
import androidx.recyclerview.widget.RecyclerView;
import lll69.analyze.R;


public abstract class BaseTextAdapter<VH extends BaseTextAdapter.ItemHolder, ITEM extends BaseTextAdapter.TextInfo> extends FilterAdapter<VH, ITEM> {

    public static class TextInfo {
        public String title, summary;
        public Object tag;
        public int titleRes, summaryRes;

        public TextInfo() {

        }

        public TextInfo(String title) {
            this.title = title;
        }

        public TextInfo(String title, String summary) {
            this.title = title;
            this.summary = summary;
        }

        public TextInfo(String title, Object tag) {
            this.title = title;
            this.tag = tag;
        }

        public TextInfo(String title, String summary, Object tag) {
            this.title = title;
            this.summary = summary;
            this.tag = tag;
        }

        public static class SortTitle implements Comparator<TextInfo> {
            @Override
            public int compare(TextAdapter.TextInfo o1, TextAdapter.TextInfo o2) {
                return o1.title.compareTo(o2.title);
            }
        }
    }

    public static class ItemHolder extends RecyclerView.ViewHolder {
        public TextView title, summary;

        public ItemHolder(View view) {
            super(view);
            title = view.findViewById(R.id.title);
            summary = view.findViewById(R.id.summary);
        }
    }

    public BaseTextAdapter(ArrayList<ITEM> list) {
        this(list, R.layout.item_icon_text);
    }

    public BaseTextAdapter(ArrayList<ITEM> list, int layout) {
        super(list, layout);
    }

    @Override
    public void onBindViewHolder(@NonNull ItemHolder holder, int position) {
        TextInfo info = list.get(position);
        if (info.titleRes != 0)
            info.title = context.getString(info.titleRes);
        holder.title.setText(info.title);
        if (info.summaryRes != 0)
            info.summary = context.getString(info.summaryRes);
        if (TextUtils.isEmpty(info.summary)) {
            holder.summary.setVisibility(View.GONE);
        } else {
            holder.summary.setText(info.summary);
        }
        holder.itemView.setOnClickListener(new HolderOnClickListener(holder));
    }

    @Override
    public void setList(ArrayList<ITEM> list) {
        super.setList(list);
    }
}
