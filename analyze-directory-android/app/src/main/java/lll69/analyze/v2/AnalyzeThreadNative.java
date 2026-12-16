package lll69.analyze.v2;

import java.io.File;
import java.util.ArrayList;

public class AnalyzeThreadNative extends Thread implements IAnalyzeThreadNative {
    private static final int TEMP_ARRAY_LEN = 1000;
    public volatile boolean start = false, end = false;
    private final AnalyzeNative2 analyzer;
    public final String path;
    public int dirCount;
    private final long[] tempLongArray;
    private final int[] tempIntArray;

    public AnalyzeThreadNative(String path) {
        super("AnalyzeThreadNative");
        this.path = new File(path).getPath();
        analyzer = new AnalyzeNative2();
        tempLongArray = new long[TEMP_ARRAY_LEN];
        tempIntArray = new int[TEMP_ARRAY_LEN];
    }

    AnalyzeThreadNative(GsonData20 data) {
        super("AnalyzeThreadNative");
        this.path = data.path;
        analyzer = null;
        tempLongArray = null;
        tempIntArray = null;
    }

    @Override
    public void run() {
        start = true;
        dirCount = analyzer.analyzePath(path);
        end = true;
    }

    @Override
    public void copyItemNumbers(int start, int end, ArrayList<FileItem> out) {
        long[] tempLongArr = tempLongArray;
        int[] tempIntArr = tempIntArray;
        int i;
        while (start < end) {
            int minLen = Math.min(end - start, TEMP_ARRAY_LEN);
            analyzer.copySizes(tempLongArr, start, minLen);
            analyzer.copyChildCounts(tempIntArr, start, minLen);
            for (i = 0; i < minLen; i++) {
                FileItem item = out.get(start + i);
                item.size = tempLongArr[i];
                item.childCount = tempIntArr[i];
            }
            analyzer.copyLastModifiedTimes(tempLongArr, start, minLen);
            for (i = 0; i < minLen; i++) {
                FileItem item = out.get(start + i);
                item.lastModified = tempLongArr[i];
            }
            start += minLen;
        }
    }

    @Override
    public FileItem[] copyItems(int start, int len) {
        FileItem[] items = new FileItem[len];
        analyzer.copyItems(items, start, len);
        return items;
    }

    @Override
    public int saveJson(String writePath) {
        return analyzer.saveJson(writePath);
    }

    @Override
    public int getCount() {
        return analyzer.getCount();
    }

    @Override
    public char getSeparator() {
        return File.separatorChar;
    }

    @Override
    public String getPath() {
        return path;
    }

    @Override
    public boolean isStart() {
        return start;
    }

    @Override
    public boolean isEnd() {
        return end;
    }
}
