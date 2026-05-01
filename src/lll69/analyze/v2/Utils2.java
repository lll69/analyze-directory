package lll69.analyze.v2;

import java.util.AbstractList;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;

public class Utils2 {
    public static final String VERSION = "2.1";
    public static final String MAX_JSON_VERSION = "2.0";
    public static final long KB = 1024;
    public static final long MB = KB * KB;
    public static final long GB = MB * KB;
    public static final long TB = GB * KB;
    public static boolean changeTheme = true;

    public static String getPath(AnalyzeThread thread, FileItem item, boolean endSep) {
        return getPath(thread, item, null, thread.separator, false, endSep);
    }

    public static String getPath(AnalyzeThread thread, FileItem item, char separator, boolean endSep) {
        return getPath(thread, item, null, separator, true, endSep);
    }

    public static String getPath(AnalyzeThread thread, FileItem item, FileItem base, char separator, boolean replaceSep, boolean endSep) {
        String sepStr = String.valueOf(separator);
        ArrayList<FileItem> itemPath = new ArrayList<>();
        while (item != base && item.parent >= 0) {
            itemPath.add(item);
            item = thread.items.get(item.parent);
        }
        boolean notFirst = false;
        StringBuilder builder = new StringBuilder();
        if (base == null) {
            builder.append(replaceSep ? thread.file.replace(thread.separator, separator) : thread.file);
            if (endSep && !thread.file.endsWith(sepStr)) builder.append(separator);
        }
        for (int i = itemPath.size() - 1; i >= 0; i--) {
            if (!endSep && (notFirst || !thread.file.endsWith(sepStr)))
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

    public static String getPath(String baseFile, List<FileItemGson> baseItems, char baseSep, FileItemGson item, boolean endSep) {
        return getPath(baseFile, baseItems, baseSep, item, null, baseSep, false, endSep);
    }

    public static String getPath(String baseFile, List<FileItemGson> baseItems, char baseSep, FileItemGson item, FileItemGson base, char separator, boolean replaceSep, boolean endSep) {
        String sepStr = String.valueOf(separator);
        ArrayList<FileItemGson> itemPath = new ArrayList<>();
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
            String name = itemPath.get(i).name;
            builder.append(name);
            if (endSep)
                builder.append(separator);
        }
        return builder.toString();
    }

    public static FileItem getParent(AnalyzeThread thread, FileItem item) {
        return item.parent < 0 ? null : thread.items.get(item.parent);
    }

    public static ArrayList<FileItemGson> getAllChild(List<FileItemGson> allItems, FileItemGson item) {
        ArrayList<FileItemGson> result = new ArrayList<>(item.childCount);
        int count = 0;
        int index = allItems.indexOf(item), i = index;
        if (index == -1) return result;
        for (int size = allItems.size(); i < size && count < item.childCount; i++) {
            FileItemGson child = allItems.get(i);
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

    public static String formatSize(long size, boolean showByte) {
        double sizeDouble = size;
        if (showByte) {
            if (size >= TB)
                return String.format("%.3fT(%d)", sizeDouble / TB, size);
            else if (size >= GB)
                return String.format("%.3fG(%d)", sizeDouble / GB, size);
            else if (size >= MB)
                return String.format("%.3fM(%d)", sizeDouble / MB, size);
            else if (size >= KB)
                return String.format("%.3fK(%d)", sizeDouble / KB, size);
        } else {
            if (size >= TB)
                return String.format("%.3fT", sizeDouble / TB);
            else if (size >= GB)
                return String.format("%.3fG", sizeDouble / GB);
            else if (size >= MB)
                return String.format("%.3fM", sizeDouble / MB);
            else if (size >= KB)
                return String.format("%.3fK", sizeDouble / KB);
        }
        return size + "B";
    }

    public static String formatSize(long size, int digit, boolean showByte) {
        double sizeDouble = size;
        if (size >= TB)
            return String.format("%." + digit + "fT", sizeDouble / TB) + (showByte ? "(" + size + ")" : "");
        else if (size >= GB)
            return String.format("%." + digit + "fG", sizeDouble / GB) + (showByte ? "(" + size + ")" : "");
        else if (size >= MB)
            return String.format("%." + digit + "fM", sizeDouble / MB) + (showByte ? "(" + size + ")" : "");
        else if (size >= KB)
            return String.format("%." + digit + "fK", sizeDouble / KB) + (showByte ? "(" + size + ")" : "");
        return size + "B";
    }

    public static String getPermissionString(int flags) {
        int permission = flags & FileItem.PERMISSION_MASK;
        if (permission == 0) {
            return "---------";
        }
        char[] result = "---------".toCharArray();
        if ((permission & FileItem.OWNER_READ) != 0) {
            result[0] = 'r';
        }
        if ((permission & FileItem.OWNER_WRITE) != 0) {
            result[1] = 'w';
        }
        if ((permission & FileItem.OWNER_EXECUTE) != 0) {
            result[2] = 'x';
        }
        if ((permission & FileItem.GROUP_READ) != 0) {
            result[3] = 'r';
        }
        if ((permission & FileItem.GROUP_WRITE) != 0) {
            result[4] = 'w';
        }
        if ((permission & FileItem.GROUP_EXECUTE) != 0) {
            result[5] = 'x';
        }
        if ((permission & FileItem.OTHERS_READ) != 0) {
            result[6] = 'r';
        }
        if ((permission & FileItem.OTHERS_WRITE) != 0) {
            result[7] = 'w';
        }
        if ((permission & FileItem.OTHERS_EXECUTE) != 0) {
            result[8] = 'x';
        }
        return String.valueOf(result);
    }

    public static void removeItem(ArrayList<FileItem> itemList, int removeIndex) {
        FileItem[] items = itemList.toArray(AnalyzeFrame.EMPTY_FILE_ITEM);
        int itemsLen = items.length;
        boolean[] excluded = new boolean[itemsLen];
        int[] offsets = new int[itemsLen];
        excluded[removeIndex] = true;
        for (int i = removeIndex + 1; i < itemsLen; i++) {
            if (excluded[items[i].parent]) {
                excluded[i] = true;
            }
        }
        offsets[removeIndex] = -1;
        for (int i = removeIndex + 1; i < itemsLen; i++) {
            if (excluded[i]) {
                offsets[i] = offsets[i - 1] - 1;
            } else {
                offsets[i] = offsets[i - 1];
            }
        }
        for (int i = removeIndex + 1; i < itemsLen; i++) {
            if (excluded[i]) {
                items[i-offsets[i]] = items[i];
            }
        }
        int removedSize = itemsLen + offsets[itemsLen - 1];
        itemList.clear();
        itemList.addAll(new AbstractList<FileItem>() {
            @Override
            public FileItem get(int index) {
                return items[index];
            }

            @Override
            public int size() {
                return removedSize;
            }

            @Override
            public Object[] toArray() {
                return Arrays.copyOf(items, removedSize);
            }
        });
    }
}
