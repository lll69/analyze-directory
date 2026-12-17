package lll69.analyze.v2;

import com.google.gson.Gson;
import com.google.gson.JsonNull;

import java.io.File;
import java.io.FileWriter;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.LinkOption;
import java.nio.file.attribute.BasicFileAttributes;
import java.nio.file.attribute.PosixFileAttributes;
import java.nio.file.attribute.PosixFilePermission;
import java.util.*;
import java.util.concurrent.atomic.AtomicInteger;

import static lll69.analyze.v2.FileItemGson.copyFrom;

public class AnalyzeThread extends Thread {
    public static boolean useAttr;
    public static boolean usePosix;
    public static boolean savePermissions = true;

    static {
        try {
            Class.forName(BasicFileAttributes.class.getName());
            useAttr = true;
            if (File.separatorChar == '/') {
                try {
                    Class.forName(PosixFileAttributes.class.getName());
                    Objects.requireNonNull(Files.readAttributes(new File("/").toPath(), PosixFileAttributes.class));
                    usePosix = true;
                } catch (Throwable e) {
                    usePosix = false;
                }
            } else {
                usePosix = false;
            }
        } catch (Throwable e) {
            useAttr = false;
        }
    }

    String file;
    char separator = File.separatorChar;
    volatile short currentDepth;
    volatile int cdCount;
    final AtomicInteger cdCurrent = new AtomicInteger();
    volatile int dirCount;
    final AtomicInteger dirCurrent = new AtomicInteger();
    volatile boolean finished, cancelled;
    volatile boolean paused, cancelling;
    volatile File currentFile;
    ArrayList<FileItem> items;
    ArrayDeque<Struct> usedFiles;
    final HashSet<IAnalyzeFrame> windows = new HashSet<>();

    private static class Struct {
        File f;
        FileItem fi;
        int index;

        Struct(File file, FileItem item, int index) {
            this.f = file;
            this.fi = item;
            this.index = index;
        }
    }

    private static void fillItem(FileItem item, File file) {
        item.name = StringCache.intern(file.getName());
        boolean filled = false;
        if (useAttr) {
            try {
                Class<? extends BasicFileAttributes> cls = usePosix ? PosixFileAttributes.class : BasicFileAttributes.class;
                BasicFileAttributes attr = Files.readAttributes(file.toPath(), cls, LinkOption.NOFOLLOW_LINKS);
                if (attr.isDirectory()) item.flags |= FileItem.DIR;
                if (attr.isSymbolicLink() || attr.isOther()) item.flags |= FileItem.LINK;
                if (savePermissions && attr instanceof PosixFileAttributes) {
                    for (PosixFilePermission perm : ((PosixFileAttributes) attr).permissions()) {
                        switch (perm) {
                            case OWNER_READ:
                                item.flags |= FileItem.OWNER_READ;
                                break;
                            case OWNER_WRITE:
                                item.flags |= FileItem.OWNER_WRITE;
                                break;
                            case OWNER_EXECUTE:
                                item.flags |= FileItem.OWNER_EXECUTE;
                                break;
                            case GROUP_READ:
                                item.flags |= FileItem.GROUP_READ;
                                break;
                            case GROUP_WRITE:
                                item.flags |= FileItem.GROUP_WRITE;
                                break;
                            case GROUP_EXECUTE:
                                item.flags |= FileItem.GROUP_EXECUTE;
                                break;
                            case OTHERS_READ:
                                item.flags |= FileItem.OTHERS_READ;
                                break;
                            case OTHERS_WRITE:
                                item.flags |= FileItem.OTHERS_WRITE;
                                break;
                            case OTHERS_EXECUTE:
                                item.flags |= FileItem.OTHERS_EXECUTE;
                                break;
                        }
                    }
                }
                if ((item.flags & FileItem.TYPE_MASK) == FileItem.FILE) {
                    item.size = attr.size();
                }
                item.lastModified = attr.lastModifiedTime().toMillis();
                filled = true;
            } catch (Exception ignored) {
            }
        }
        if (!filled) {
            try {
                if (file.isDirectory())
                    item.flags |= FileItem.DIR;
                else
                    item.size = file.length();
                item.lastModified = file.lastModified();
            } catch (Exception e) {
                e.printStackTrace();
            }
        }
    }

    public AnalyzeThread() {
        super("AnalyzeThread");
    }

    private Struct newStruct(File file, FileItem item, int index) {
        if (usedFiles.isEmpty()) {
            return new Struct(file, item, index);
        }
        Struct result = usedFiles.pollFirst();
        result.f = file;
        result.fi = item;
        result.index = index;
        return result;
    }

    @Override
    public void run() {
        this.items = new ArrayList<>();
        ArrayList<FileItem> items = this.items;
        ArrayDeque<Struct> files = new ArrayDeque<>();
        usedFiles = new ArrayDeque<>();
        File f = new File(this.file);
        if (f.isDirectory()) {
            FileItem item = new FileItem();
            item.parent = -1;
            fillItem(item, f);
            files.add(newStruct(f, item, 0));
            items.add(item);
            if (separator == '/' && "/".equals(f.getAbsolutePath())) {
                HashSet<String> excludeFiles = new HashSet<>();
                excludeFiles.add("dev");
                excludeFiles.add("proc");
                excludeFiles.add("sys");
                excludeFiles.add("media");
                excludeFiles.add("mnt");
                Struct file = files.pollFirst();
                File[] children = file.f.listFiles();
                if (children != null) {
                    file.fi.childCount = children.length;
                    dirCurrent.set(0);
                    dirCount = children.length;
                    for (File child : children) {
                        dirCurrent.getAndIncrement();
                        if (excludeFiles.contains(child.getName())) {
                            file.fi.childCount--;
                            continue;
                        }
                        fillChild(items, files, file, child);
                    }
                }
            }
        }
        loop:
        while (!files.isEmpty()) {
            Struct file = files.pollFirst();
            currentFile = file.f;
            if (file.fi.depth != currentDepth) {
                currentDepth = file.fi.depth;
                cdCurrent.set(0);
                cdCount = files.size();
            }
            cdCurrent.getAndIncrement();
            switch (file.fi.flags & FileItem.TYPE_MASK) {
                case FileItem.DIR:
                    dirCurrent.set(0);
                    dirCount = 0;
                    File[] children = file.f.listFiles();
                    if (children != null) {
                        file.fi.childCount = children.length;
                        dirCurrent.set(0);
                        dirCount = children.length;
                        for (File child : children) {
                            dirCurrent.getAndIncrement();
                            fillChild(items, files, file, child);
                        }
                    }
                    break;
                case FileItem.FILE:
                    FileItem item = file.fi;
                    long size = item.size;
                    long lastModified = item.lastModified;
                    while (item.parent != -1) {
                        item = items.get(item.parent);
                        item.size += size;
                        item.lastModified = Math.max(item.lastModified, lastModified);
                    }
                    break;
            }
            file.fi = null;
            file.f = null;
            usedFiles.addLast(file);
            if (paused) {
                while (paused) {
                    if (cancelling) {
                        cancelled = true;
                        break loop;
                    }
                    try {
                        Thread.sleep(200);
                    } catch (InterruptedException e) {
                        break loop;
                    }
                }
            }
        }
        files.clear();
        usedFiles.clear();
        usedFiles = null;
        currentFile = null;
        finished = true;
    }

    private void fillChild(ArrayList<FileItem> items, ArrayDeque<Struct> files, Struct file, File child) {
        FileItem item;
        item = new FileItem();
        fillItem(item, child);
        item.parent = file.index;
        item.depth = (short) (file.fi.depth + 1);
        items.add(item);
        switch (item.flags & FileItem.TYPE_MASK) {
            case FileItem.FILE:
                long itemSize = item.size;
                while (item.parent != -1) {
                    (item = items.get(item.parent)).size += itemSize;
                }
                break;
            case FileItem.DIR:
                files.add(newStruct(child, item, items.size() - 1));
                break;
        }
    }

    public long[] removeItem(FileItem item) {
        if (!finished && !cancelled) throw new IllegalStateException("Analyze in progress");
        return removeItem(items.indexOf(item));
    }

    public long[] removeItem(int idx) {
        if (!finished && !cancelled) throw new IllegalStateException("Analyze in progress");
        if (idx <= 0) throw new IllegalArgumentException("Cannot delete root");
        ArrayList<FileItem> oldItems = this.items;
        int oldItemsLen = oldItems.size();
        if (idx >= oldItemsLen) throw new IndexOutOfBoundsException(idx + " >= " + oldItemsLen);
        boolean[] willNotDelete = new boolean[oldItemsLen];
        int[] idxOffsets = new int[oldItemsLen];
        int deletedCount = 0;
        willNotDelete[0] = true;
        willNotDelete[idx] = false;
        FileItem item;
        for (int i = 1; i < oldItemsLen; i++) {
            item = oldItems.get(i);
            if (i != idx && willNotDelete[item.parent]) {
                willNotDelete[i] = true;
                idxOffsets[i] = idxOffsets[i - 1];
            } else {
                deletedCount++;
                idxOffsets[i] = idxOffsets[i - 1] + 1;
            }
        }
        item = oldItems.get(idx);
        long deletedSize = item.size;
        oldItems.get(item.parent).childCount--;
        while (item.parent >= 0) {
            (item = oldItems.get(item.parent)).size -= deletedSize;
        }
        ArrayList<FileItem> newItems = new ArrayList<>(oldItemsLen - deletedCount);
        newItems.add(oldItems.get(0));
        for (int i = 1; i < oldItemsLen; i++) {
            if (willNotDelete[i]) {
                item = oldItems.get(i);
                item.parent -= idxOffsets[item.parent];
                newItems.add(item);
            }
        }
        this.items = newItems;
        return new long[]{deletedCount, deletedSize};
    }

    public static void main(String[] args) throws IOException {
        Scanner scanner = new Scanner(System.in);
        String path, jsonPath;
        if (args.length == 2) {
            path = args[0];
            jsonPath = args[1];
        } else {
            System.out.print("输入文件夹路径: ");
            path = scanner.nextLine();
            System.out.print("输入保存JSON路径: ");
            jsonPath = scanner.nextLine();
        }
        System.out.println("文件夹路径: " + path);
        System.out.println("JSON路径: " + jsonPath);
        File dir = new File(path);
        if (!dir.isDirectory()) {
            System.out.println("文件夹不存在,退出");
            return;
        }
        File jsonFile = new File(jsonPath);
        if (!writeTest(jsonFile)) {
            System.out.println("JSON无法写入,退出");
            return;
        }
        AnalyzeThread thread = new AnalyzeThread();
        thread.file = dir.getPath();
        thread.start();
        System.out.println();
        while (!thread.finished && !thread.cancelled) {
            try {
                Thread.sleep(500);
            } catch (InterruptedException e) {
                e.printStackTrace();
                System.exit(1);
            }
            String desc = String.format("\r当前第%d层，%d/%d个文件 %s", thread.currentDepth, thread.cdCurrent.get(),
                    thread.cdCount, thread.currentFile == null ? "" : thread.currentFile.toString());
            System.out.print(desc);
        }
        System.out.println("\n分析完成,写入文件");
        GsonData20 data = new GsonData20(Utils2.VERSION + "-j");
        data.path = dir.getPath();
        data.data = new ArrayList<>();
        for (FileItem fi : thread.items) {
            FileItemGson out = new FileItemGson();
            copyFrom(out, fi);
            data.data.add(out);
        }
        FileWriter writer = new FileWriter(jsonFile);
        new Gson().toJson(data, GsonData20.class, writer);
        writer.flush();
        writer.close();
        System.out.println("写入完成\n");
    }

    static boolean writeTest(File file) {
        try {
            FileWriter writer = new FileWriter(file);
            writer.write(new Gson().toJson(JsonNull.INSTANCE));
            writer.close();
            writer = new FileWriter(file);
            writer.write("test");
            writer.close();
            if (!file.delete()) throw new IOException("Cannot delete");
            return true;
        } catch (Throwable e) {
            e.printStackTrace();
        }
        return false;
    }
}
