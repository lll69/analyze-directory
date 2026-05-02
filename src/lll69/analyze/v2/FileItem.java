package lll69.analyze.v2;

import androidx.annotation.Keep;

@Keep
public class FileItem {
    public static final int FILE = 0, DIR = 1, LINK = 2, FILE_LINK = 2, DIR_LINK = 3;
    public static final int TYPE_MASK = 3;

    public static final int PERMISSION_SHIFT = 2;
    public static final int OWNER_READ = 1 << (8 + PERMISSION_SHIFT);
    public static final int OWNER_WRITE = 1 << (7 + PERMISSION_SHIFT);
    public static final int OWNER_EXECUTE = 1 << (6 + PERMISSION_SHIFT);
    public static final int GROUP_READ = 1 << (5 + PERMISSION_SHIFT);
    public static final int GROUP_WRITE = 1 << (4 + PERMISSION_SHIFT);
    public static final int GROUP_EXECUTE = 1 << (3 + PERMISSION_SHIFT);
    public static final int OTHERS_READ = 1 << (2 + PERMISSION_SHIFT);
    public static final int OTHERS_WRITE = 1 << (1 + PERMISSION_SHIFT);
    public static final int OTHERS_EXECUTE = 1 << PERMISSION_SHIFT;
    public static final int PERMISSION_MASK = OWNER_READ | OWNER_WRITE | OWNER_EXECUTE |
            GROUP_READ | GROUP_WRITE | GROUP_EXECUTE |
            OTHERS_READ | OTHERS_WRITE | OTHERS_EXECUTE;

    public int flags;

    public CharSequence name;

    public long size;
    public short depth;
    public int parent, childCount;

    public long lastModified;
}
