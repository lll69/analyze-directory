package lll69.fileexplorer;

import android.view.View;

import java.util.ArrayList;

import androidx.annotation.NonNull;

public class TextAdapter extends BaseTextAdapter<BaseTextAdapter.ItemHolder, BaseTextAdapter.TextInfo> {

    public TextAdapter(ArrayList<TextInfo> list) {
        super(list);
    }

    public TextAdapter(ArrayList<TextInfo> list, int layout) {
        super(list, layout);
    }

    @Override
    protected ItemHolder getItemHolder(View view) {
        return new ItemHolder(view);
    }

}
