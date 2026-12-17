package lll69.analyze.v2;

import java.io.OutputStream;
import java.util.ArrayList;

public class AnalyzeThreadJson implements IAnalyzeThreadNative {
    public static final int ENOENT = 2;
    private final GsonData20 data;
    private final ArrayList<FileItemGson> items;
    private final String path;

    public AnalyzeThreadJson(GsonData20 data) {
        this.path = data.path;
        this.data = data;
        this.items = data.data;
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
    public Exception saveJson(String writePath) {
        return new AnalyzeNative2.ErrnoException(ENOENT);
    }

    @Override
    public void saveJson(OutputStream out) {
        throw new AnalyzeNative2.ErrnoException(ENOENT);
    }

    @Override
    public int getCount() {
        return items.size();
    }

    public char getSeparator(){
        return data.separator.charAt(0);
    }

    @Override
    public String getPath() {
        return path;
    }

    @Override
    public boolean isStart() {
        return true;
    }

    @Override
    public boolean isEnd() {
        return true;
    }
}
