package lll69.fileexplorer;

import android.graphics.drawable.Drawable;
import android.view.View;
import android.widget.ImageView;

import java.util.ArrayList;

import androidx.annotation.DrawableRes;
import androidx.annotation.NonNull;
import androidx.core.content.ContextCompat;

import lll69.analyze.R;

public class IconTextAdapter extends BaseTextAdapter<IconTextAdapter.ItemHolder, IconTextAdapter.TextInfo> {
    public IconTextAdapter(ArrayList<TextInfo> list) {
        super(list, 0);
    }

    public static class TextInfo extends TextAdapter.TextInfo {
        public Drawable icon;
        @DrawableRes
        public int iconRes = 0;

        public TextInfo() {
        }

        public TextInfo(String title) {
            super(title);
        }

        public TextInfo(String title, String summary) {
            super(title, summary);
        }

        public TextInfo(String title, Object tag) {
            super(title, tag);
        }

        public TextInfo(String title, String summary, Object tag) {
            super(title, summary, tag);
        }

    }

    public static class ItemHolder extends TextAdapter.ItemHolder {
        public ImageView icon;

        public ItemHolder(View view) {
            super(view);
            icon = view.findViewById(R.id.icon);
        }
    }

    @Override
    protected ItemHolder getItemHolder(View view) {
        return new ItemHolder(view);
    }

    @Override
    public void onBindViewHolder(@NonNull ItemHolder holder, int position) {
        super.onBindViewHolder((BaseTextAdapter.ItemHolder) holder, position);
        TextInfo info = list.get(position);
        if (info.iconRes != 0)
            info.icon = ContextCompat.getDrawable(context, info.iconRes);
        holder.icon.setImageDrawable(info.icon);
    }
}
