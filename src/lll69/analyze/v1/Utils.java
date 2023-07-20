/*
 * Copyright 2022 lll69
 *
 * Licensed under the Apache License, Version 2.0 (the "License");
 * you may not use this file except in compliance with the License.
 * You may obtain a copy of the License at
 *
 *     http://www.apache.org/licenses/LICENSE-2.0
 *
 * Unless required by applicable law or agreed to in writing, software
 * distributed under the License is distributed on an "AS IS" BASIS,
 * WITHOUT WARRANTIES OR CONDITIONS OF ANY KIND, either express or implied.
 * See the License for the specific language governing permissions and
 * limitations under the License.
 */

package lll69.analyze.v1;

import java.io.File;
import java.lang.reflect.Method;
import java.nio.file.FileSystem;
import java.nio.file.FileSystems;
import java.nio.file.LinkOption;
import java.nio.file.Path;
import java.nio.file.attribute.BasicFileAttributes;
import java.nio.file.attribute.PosixFileAttributes;
import java.nio.file.attribute.PosixFilePermission;
import java.util.Set;
import java.util.concurrent.Callable;

import lll69.analyze.v1.view.DirItemBase;
import lll69.analyze.v1.view.FileItemBase;
import lll69.analyze.v2.Utils2;

public class Utils {
    public static final String VERSION = Utils2.VERSION;
    public static final String MAX_JSON_VERSION = "1.2";
    public static final File[] EMPTY_FILE = new File[0];
    public static final long KB = 1024;
    public static final long MB = KB * KB;
    public static final long GB = MB * KB;
    public static final long TB = GB * KB;
    public static final Method toPath = tryGet(null, () -> File.class.getDeclaredMethod("toPath"));
    public static final Method readAttributes = tryGet(null, () ->
            Class.forName("java.nio.file.spi.FileSystemProvider").getDeclaredMethod("readAttributes", Path.class, Class.class, LinkOption[].class));
    public static final Object isPosix = tryGet(null, () -> readAttributes == null || !"/".equals(FileItem.SEPARATOR) ? null :
            FileSystems.getDefault().provider().readAttributes(new File("/").toPath(), PosixFileAttributes.class, LinkOption.NOFOLLOW_LINKS));

    public static int maxLevel = Integer.MAX_VALUE;
    public static boolean changeTheme = true;

    public static <T> T tryGet(T defaultValue, Callable<T> get) {
        try {
            T value = get.call();
            return value == null ? defaultValue : value;
        } catch (Throwable e) {
            e.printStackTrace();
        }
        return defaultValue;
    }

    public static String formatSize(double size, int digit) {
        if (size >= TB)
            return String.format(String.format("%%.%dfTB", digit), size / TB);
        else if (size >= GB)
            return String.format(String.format("%%.%dfGB", digit), size / GB);
        else if (size >= MB)
            return String.format(String.format("%%.%dfMB", digit), size / MB);
        else if (size >= KB)
            return String.format(String.format("%%.%dfKB", digit), size / KB);
        return ((long) size) + "B";
    }

    public static boolean isLink(File file) {
        try {
            FileSystem f = FileSystems.getDefault();
            BasicFileAttributes attr = f.provider().readAttributes(f.getPath(file.getPath()), BasicFileAttributes.class, LinkOption.NOFOLLOW_LINKS);
            return attr.isSymbolicLink() || attr.isOther();
        } catch (Throwable e) {
            return false;
        }
    }

    public static BasicFileAttributes getFileAttr(File file) {
        try {
            FileSystem f = FileSystems.getDefault();
            return f.provider().readAttributes(f.getPath(file.getPath()),
                    (Class<? extends BasicFileAttributes>) (isPosix != null ? PosixFileAttributes.class : BasicFileAttributes.class),
                    LinkOption.NOFOLLOW_LINKS);
        } catch (Throwable e) {
            return null;
        }
    }

    public static void setMaxLevel(int maxLevel) {
        Utils.maxLevel = maxLevel;
    }

    public static DirItemBase getRealParent(FileItemBase item) {
        DirItemBase dir = item instanceof DirItemBase ? (DirItemBase) item : item.getParent();
        while (dir != null && dir.getParent() != null) {
            dir = dir.getParent();
        }
        return dir;
    }

    private static char perm(Set<PosixFilePermission> p, PosixFilePermission i) {
        String n = i.name();
        char c = Character.toLowerCase(n.charAt(n.indexOf("_") + 1));
        c = c == 'e' ? 'x' : c;
        return p.contains(i) ? c : '-';
    }

    public static char[] getPermission(Object obj) {
        if (obj instanceof PosixFileAttributes) {
            PosixFileAttributes attr = (PosixFileAttributes) obj;
            Set<PosixFilePermission> p = attr.permissions();
            return new char[]{
                    attr.isSymbolicLink() ? 'l' : attr.isDirectory() ? 'd' : '-',
                    perm(p, PosixFilePermission.OWNER_READ),
                    perm(p, PosixFilePermission.OWNER_WRITE),
                    perm(p, PosixFilePermission.OWNER_EXECUTE),
                    perm(p, PosixFilePermission.GROUP_READ),
                    perm(p, PosixFilePermission.GROUP_WRITE),
                    perm(p, PosixFilePermission.GROUP_EXECUTE),
                    perm(p, PosixFilePermission.OTHERS_READ),
                    perm(p, PosixFilePermission.OTHERS_WRITE),
                    perm(p, PosixFilePermission.OTHERS_EXECUTE)
            };
        }
        BasicFileAttributes attr = (BasicFileAttributes) obj;
        return new char[]{attr.isSymbolicLink() ? 'l' : attr.isOther() ? 'o' : '-', attr.isDirectory() ? 'd' : '-'};
    }
}
