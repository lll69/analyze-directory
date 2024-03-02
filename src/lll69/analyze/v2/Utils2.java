package lll69.analyze.v2;

import java.util.ArrayList;

public class Utils2 {
    public static final String VERSION = "2.0";
    public static final String MAX_JSON_VERSION = "2.0";
    public static final long KB = 1024;
    public static final long MB = KB * KB;
    public static final long GB = MB * KB;
    public static final long TB = GB * KB;
    public static boolean changeTheme = true;

    public static String getPath(AnalyzeThread thread, FileItem item, boolean endSep) {
        ArrayList<FileItem> itemPath = new ArrayList<>();
        while (item.parent >= 0) {
            itemPath.add(item);
            item = thread.items.get(item.parent);
        }
        boolean first = true;
        StringBuilder builder = new StringBuilder(thread.file);
        if (endSep && !thread.file.endsWith(String.valueOf(thread.separator))) builder.append(thread.separator);
        for (int i = itemPath.size() - 1; i >= 0; i--) {
            if (!endSep && (!first || !thread.file.endsWith(String.valueOf(thread.separator))))
                builder.append(thread.separator);
            first = false;
            Object name = itemPath.get(i).name;
            if (name instanceof char[])
                builder.append((char[]) name);
            else
                builder.append(name);
            if (endSep)
                builder.append(thread.separator);
        }
        return builder.toString();
    }

    public static FileItem getParent(AnalyzeThread thread, FileItem item) {
        return item.parent < 0 ? null : thread.items.get(item.parent);
    }

    public static ArrayList<FileItem> getAllChild(AnalyzeThread thread, FileItem item) {
        ArrayList<FileItem> result = new ArrayList<>(item.childCount);
        int count = 0;
        int index = thread.items.indexOf(item), i = index;
        if (index == -1) return result;
        for (int size = thread.items.size(); i < size && count < item.childCount; i++) {
            FileItem child = thread.items.get(i);
            if (child.parent == index) result.add(child);
        }
        return result;
    }

    public static String formatSize(long size, int digit, boolean showByte) {
        double sizeDouble = size;
        if (size >= TB)
            return String.format(String.format("%%.%dfTB", digit), sizeDouble / TB) + (showByte ? "(" + size + ")" : "");
        else if (size >= GB)
            return String.format(String.format("%%.%dfGB", digit), sizeDouble / GB) + (showByte ? "(" + size + ")" : "");
        else if (size >= MB)
            return String.format(String.format("%%.%dfMB", digit), sizeDouble / MB) + (showByte ? "(" + size + ")" : "");
        else if (size >= KB)
            return String.format(String.format("%%.%dfKB", digit), sizeDouble / KB) + (showByte ? "(" + size + ")" : " ");
        return size + "B";
    }
}
