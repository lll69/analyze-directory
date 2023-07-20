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
import java.nio.file.attribute.BasicFileAttributes;

import lll69.analyze.v1.view.FileItemBase;

import static lll69.analyze.v1.Utils.EMPTY_FILE;
import static lll69.analyze.v1.Utils.tryGet;

public class FileItem implements FileItemBase {
    public static final String SEPARATOR = File.separator;
    public final AnalyzeThread analyzeThread;
    public final DirItem parent;
    public final long fileSize;
    public final boolean isFile;
    public final boolean isLink;
    public final int level;
    public final String path, name;
    public final File[] fileList;
    public final char[] permission;
    private volatile boolean calc = false;

    public static FileItem get(File file, DirItem parent) {
        if (!Utils.isLink(file) && !tryGet(true, file::isFile)) {
            return new DirItem(file, parent);
        }
        return new FileItem(file, parent);
    }

    public FileItem(File file, DirItem parent) {
        this(file, parent, parent.level + 1, parent.analyzeThread);
    }

    FileItem(File file, DirItem parent, int level, AnalyzeThread thread) {
        this.parent = parent;
        this.level = level;
        analyzeThread = thread;
        path = file.getPath();
        name = file.getName();
        analyzeThread.currentFile = path;
        analyzeThread.currentType = "";
        {
            boolean success = false;
            boolean isLink = false, isFile = false;
            long fileSize = 0;
            char[] permission = new char[0];
            try {
                if (Utils.readAttributes != null) {
                    BasicFileAttributes attr = Utils.getFileAttr(file);
                    if (attr != null) {
                        isLink = attr.isSymbolicLink() || attr.isOther();
                        isFile = isLink || attr.isRegularFile();
                        fileSize = attr.size();
                        permission = Utils.getPermission(attr);
                        success = true;
                    }
                }
            } catch (Throwable e) {
                e.printStackTrace();
            }
            if (!success) {
                isLink = false;
                isFile = tryGet(false, file::isFile);
                fileSize = tryGet(0L, file::length);
            }
            this.isLink = isLink;
            this.isFile = isFile;
            this.fileSize = fileSize;
            this.permission = permission;
        }
        if (isFile) {
            analyzeThread.currentType = "";
            fileList = EMPTY_FILE;
        } else {
            analyzeThread.currentType = " listing";
            fileList = level > Utils.maxLevel ? EMPTY_FILE : tryGet(EMPTY_FILE, file::listFiles);
        }
        analyzeThread.currentFile = path;
        analyzeThread.count++;
        analyzeThread.onNewFile(this);
    }

    public File getFile() {
        return new File(path);
    }

    public double getProgress() {
        return 1;
    }

    public long calcSize() {
        analyzeThread.currentFile = path;
        analyzeThread.currentType = "";
        if (!calc) {
            calc = true;
            addSize(fileSize < 0 ? 0 : fileSize);
        }
        return fileSize < 0 ? 0 : fileSize;
    }

    @Override
    public String getPath() {
        return path;
    }

    @Override
    public String getName() {
        return name;
    }

    @Override
    public DirItem getParent() {
        return parent;
    }

    @Override
    public int getLevel() {
        return level;
    }

    @Override
    public boolean isFile() {
        return isFile;
    }

    @Override
    public long getSize() {
        return fileSize < 0 ? 0 : fileSize;
    }

    protected void addSize(long size) {
        if (parent != null) {
            parent.addSize(size);
        }
    }
}
