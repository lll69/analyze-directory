package lll69.analyze;

import java.util.Comparator;
import java.util.LinkedList;
import java.util.PriorityQueue;
import java.util.Queue;

import lll69.analyze.view.DirItemBase;
import lll69.analyze.view.FileItemBase;

public class BigFiles {
    public static PriorityQueue<FileItemBase> getBigFiles(DirItemBase root, int count) {
        PriorityQueue<FileItemBase> bigFiles = new PriorityQueue<>(Math.min(64, count + 1), new Comparator<FileItemBase>() {
            @Override
            public int compare(FileItemBase o1, FileItemBase o2) {
                return Long.compare(o1.getSize(), o2.getSize());
            }
        });
        Queue<DirItemBase> dirs = new LinkedList<>();
        dirs.add(root);
        while (!dirs.isEmpty()) {
            DirItemBase dir = dirs.poll();
            for (FileItemBase fi : dir.getFileItems().toArray(new FileItemBase[0])) {
                if (fi instanceof DirItemBase) {
                    dirs.add((DirItemBase) fi);
                } else if (fi.getSize() > 0) {
                    bigFiles.add(fi);
                    while (bigFiles.size() > count) {
                        bigFiles.poll();
                    }
                }
            }
        }
        return bigFiles;
    }

    public static PriorityQueue<FileItemBase> getDeepFiles(DirItemBase root, int count) {
        PriorityQueue<FileItemBase> deepFiles = new PriorityQueue<>(Math.min(64, count), new Comparator<FileItemBase>() {
            @Override
            public int compare(FileItemBase o1, FileItemBase o2) {
                int res = Integer.compare(o1.getLevel(), o2.getLevel());
                if (res != 0) {
                    return res;
                }
                return Long.compare(o1.getSize(), o2.getSize());
            }
        });
        Queue<DirItemBase> dirs = new LinkedList<>();
        dirs.add(root);
        while (!dirs.isEmpty()) {
            DirItemBase dir = dirs.poll();
            for (FileItemBase fi : dir.getFileItems().toArray(new FileItemBase[0])) {
                if (fi instanceof DirItemBase) {
                    dirs.add((DirItemBase) fi);
                } else if (fi.getSize() > 0) {
                    deepFiles.add(fi);
                    while (deepFiles.size() > count) {
                        deepFiles.poll();
                    }
                }
            }
        }
        return deepFiles;
    }
}
