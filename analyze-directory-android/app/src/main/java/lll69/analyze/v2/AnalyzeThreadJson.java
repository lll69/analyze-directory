package lll69.analyze.v2;

import java.util.ArrayList;

public class AnalyzeThreadJson extends AnalyzeThreadNative implements IAnalyzeThreadNative {
    public static final int ENOENT = 2;
    private final GsonData20 data;
    private final ArrayList<FileItemGson> items;

    public AnalyzeThreadJson(GsonData20 data) {
        super(data);
        this.data = data;
        this.items = data.data;
        start = end = true;
    }

    @Override
    public void run() {
    }

    @Override
    public void copyItemNumbers(int start, int end, ArrayList<FileItem> out) {
        ArrayList<FileItemGson> items = this.items;
        for (int i = start; i < end; i++) {
            FileItem item = out.get(i);
            FileItemGson inItem = items.get(i);
            item.size = inItem.size;
            item.childCount = inItem.childCount;
            item.lastModified = inItem.lastModified;
        }
    }

    @Override
    public FileItem[] copyItems(int start, int len) {
        ArrayList<FileItemGson> itemsOrigin = this.items;
        FileItem[] items = new FileItem[len];
        for (int i = 0; i < len; i++) {
            FileItemGson.copyTo(itemsOrigin.get(start + i), items[i] = new FileItem());
        }
        return items;
    }

    @Override
    public int saveJson(String writePath) {
        return ENOENT;
    }

    @Override
    public int getCount() {
        return items.size();
    }

    public char getSeparator(){
        return data.separator.charAt(0);
    }
}
