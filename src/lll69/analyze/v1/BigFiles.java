package lll69.analyze.v1;

import java.util.Comparator;
import java.util.LinkedList;
import java.util.PriorityQueue;
import java.util.Queue;

import lll69.analyze.v1.view.DirItemBase;
import lll69.analyze.v1.view.FileItemBase;

public class BigFiles {
    public static final Comparator<FileItemBase> comp = new Comparator<FileItemBase>() {
        @Override
        public int compare(FileItemBase o1, FileItemBase o2) {
            return Long.compare(o1.getSize(), o2.getSize());
        }
    };

    public static PriorityQueue<FileItemBase> getBigFiles(DirItemBase root, int count) {
        PriorityQueue<FileItemBase> bigFiles = new PriorityQueue<>(Math.min(64, count + 1), comp);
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

    public static class SearchResult {
        public final PriorityQueue<FileItemBase> searchFiles;
        public final PriorityQueue<DirItemBase> searchDirs;
        public final PriorityQueue<FileItemBase> allResults;

        public SearchResult(PriorityQueue<FileItemBase> searchFiles, PriorityQueue<DirItemBase> searchDirs, PriorityQueue<FileItemBase> allResults) {
            this.searchFiles = searchFiles;
            this.searchDirs = searchDirs;
            this.allResults = allResults;
        }

        public int size() {
            return searchFiles.size() + searchDirs.size();
        }
    }

    public static SearchResult search(DirItemBase root, String key, int count) {
        PriorityQueue<FileItemBase> searchFiles = new PriorityQueue<>(Math.min(64, count), comp);
        PriorityQueue<DirItemBase> searchDirs = new PriorityQueue<>(Math.min(64, count), comp);
        PriorityQueue<FileItemBase> allResults = new PriorityQueue<>(Math.min(64, count), comp);
        boolean all = key == null || "".equals(key);
        if (key != null) key = key.toLowerCase();
        Queue<DirItemBase> dirs = new LinkedList<>();
        dirs.add(root);
        while (!dirs.isEmpty()) {
            DirItemBase dir = dirs.poll();
            for (FileItemBase fi : dir.getFileItems().toArray(new FileItemBase[0])) {
                if (fi instanceof DirItemBase) {
                    dirs.add((DirItemBase) fi);
                    if (all || fi.getName().toLowerCase().contains(key)) {
                        searchDirs.add((DirItemBase) fi);
                        while (searchDirs.size() > count) {
                            searchDirs.poll();
                        }
                        allResults.add(fi);
                        while (allResults.size() > count) {
                            allResults.poll();
                        }
                    }
                } else {
                    if (all || fi.getName().toLowerCase().contains(key)) {
                        searchFiles.add(fi);
                        while (searchFiles.size() > count) {
                            searchFiles.poll();
                        }
                        allResults.add(fi);
                        while (allResults.size() > count) {
                            allResults.poll();
                        }
                    }
                }
            }
        }
        return new SearchResult(searchFiles, searchDirs, allResults);
    }

}
