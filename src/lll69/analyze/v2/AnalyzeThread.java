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
import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Objects;
import java.util.Scanner;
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
    volatile boolean finished, cancelled;
    volatile boolean paused, cancelling;
    volatile File currentFile;
    ArrayList<FileItem> items;
    ArrayDeque<Struct> usedFiles;
    int windowCount = 1;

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
            } catch (Exception e) {
                e.printStackTrace();
            }
        }
    }

    public AnalyzeThread() {
        super("AnalyzeThread");
    }

    private Struct newStruct(File file, FileItem item, int index){
        if(usedFiles.isEmpty()){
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
                    File[] children = file.f.listFiles();
                    if (children != null) {
                        file.fi.childCount = children.length;
                        for (File child : children) {
                            FileItem item = new FileItem();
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
                    }
                    break;
                case FileItem.FILE:
                    System.err.println("FileItem is a file!");
                    FileItem item = file.fi;
                    while (item.parent != -1) {
                        (item = items.get(item.parent)).size += file.fi.size;
                    }
                    break;
            }
            file.fi = null;
            file.f = null;
            usedFiles.addLast(file);
            if (paused) {
                while (paused) {
                    if (cancelling) break loop;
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
        GsonData20 data = new GsonData20(Utils2.VERSION);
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
