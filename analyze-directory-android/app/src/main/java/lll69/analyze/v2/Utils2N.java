package lll69.analyze.v2;

import java.util.AbstractList;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;

public class Utils2N {
    public static FileItem getParent(ArrayList<FileItem> items, FileItem item) {
        return item.parent < 0 ? null : items.get(item.parent);
    }

    public static String getPath(IAnalyzeThreadNative thread, ArrayList<FileItem> items, FileItem item, boolean endSep) {
        return getPath(thread, items, item, null, thread.getSeparator(), false, endSep);
    }

    public static String getPath(IAnalyzeThreadNative thread, ArrayList<FileItem> items,FileItem item, char separator, boolean endSep) {
        return getPath(thread, items, item, null, separator, true, endSep);
    }

    public static String getPath(IAnalyzeThreadNative thread, ArrayList<FileItem> items,FileItem item, FileItem base, char separator, boolean replaceSep, boolean endSep) {
        String sepStr = String.valueOf(separator);
        ArrayList<FileItem> itemPath = new ArrayList<>();
        while (item != base && item.parent >= 0) {
            itemPath.add(item);
            item = items.get(item.parent);
        }
        boolean notFirst = false;
        StringBuilder builder = new StringBuilder();
        String threadPath = thread.getPath();
        if (base == null) {
            builder.append(replaceSep ? threadPath.replace(thread.getSeparator(), separator) : threadPath);
            if (endSep && !threadPath.endsWith(sepStr)) builder.append(separator);
        }
        for (int i = itemPath.size() - 1; i >= 0; i--) {
            if (!endSep && (notFirst || !threadPath.endsWith(sepStr)))
                builder.append(separator);
            notFirst = true;
            Object name = itemPath.get(i).name;
            if (name instanceof char[])
                builder.append((char[]) name);
            else
                builder.append(name);
            if (endSep)
                builder.append(separator);
        }
        return builder.toString();
    }

    public static String getPath(String baseFile, List<FileItem> baseItems, char baseSep, FileItem item, boolean endSep) {
        return getPath(baseFile, baseItems, baseSep, item, null, baseSep, false, endSep);
    }

    public static String getPath(String baseFile, List<FileItem> baseItems, char baseSep, FileItem item, FileItem base, char separator, boolean replaceSep, boolean endSep) {
        String sepStr = String.valueOf(separator);
        ArrayList<FileItem> itemPath = new ArrayList<>();
        while (item != base && item.parent >= 0) {
            itemPath.add(item);
            item = baseItems.get(item.parent);
        }
        boolean notFirst = false;
        StringBuilder builder = new StringBuilder();
        if (base == null) {
            builder.append(replaceSep ? baseFile.replace(baseSep, separator) : baseFile);
            if (endSep && !baseFile.endsWith(sepStr)) builder.append(separator);
        }
        for (int i = itemPath.size() - 1; i >= 0; i--) {
            if (!endSep && (notFirst || !baseFile.endsWith(sepStr)))
                builder.append(separator);
            notFirst = true;
            Object name = itemPath.get(i).name;
            builder.append(name);
            if (endSep)
                builder.append(separator);
        }
        return builder.toString();
    }

    public static ArrayList<FileItem> getAllChild(List<FileItem> allItems, FileItem item, ArrayList<FileItem> result) {
        if(result == null) {
            result = new ArrayList<>(item.childCount);
        } else {
            result.clear();
        }
        int count = 0;
        int index = allItems.indexOf(item), i = index;
        if (index == -1) return result;
        for (int size = allItems.size(); i < size && count < item.childCount; i++) {
            FileItem child = allItems.get(i);
            if (child.parent == index) {
                result.add(child);
                count++;
            }
        }
        return result;
    }

    public static ArrayList<FileItem> getAllChild(AnalyzeThread thread, FileItem item) {
        ArrayList<FileItem> result = new ArrayList<>(item.childCount);
        int count = 0;
        int index = thread.items.indexOf(item), i = index;
        if (index == -1) return result;
        for (int size = thread.items.size(); i < size && count < item.childCount; i++) {
            FileItem child = thread.items.get(i);
            if (child.parent == index) {
                result.add(child);
                count++;
            }
        }
        return result;
    }
}
