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
import java.util.ArrayList;

import lll69.analyze.v1.view.DirItemBase;
import lll69.analyze.v1.view.FileItemBase;

public class DirItem extends FileItem implements DirItemBase {
    public ArrayList<FileItem> fileItems = new ArrayList<>();
    public long calcSize = -1;
    public long tempSize = 0;
    volatile boolean end = false;
    public long count = 0;
    public long dirCount = 0;

    public DirItem(File file, DirItem parent) {
        super(file, parent);
        dir();
    }

    public DirItem(File file, AnalyzeThread thread) {
        super(file, null, 0, thread);
    }

    @Override
    public long calcSize() {
        if (fileList.length == 0) return 0;
        if (calcSize >= 0) return calcSize;
        analyzeThread.currentFile = path;
        analyzeThread.currentType = "";
        calcSize = 0;
        fileItems = new ArrayList<>(fileList.length);
        for (int i = 0; i < fileList.length; i++) {
            if (analyzeThread.pause) {
                analyzeThread.paused = true;
                while (analyzeThread.pause) {
                    try {
                        Thread.sleep(1000);
                    } catch (InterruptedException e) {
                        throw new InterruptedError(e);
                    }
                }
                analyzeThread.paused = false;
            }
            fileItems.add(get(fileList[i], this));
        }
        for (int i = 0; i < fileItems.size(); i++) {
            FileItem fileItem = fileItems.get(i);
            if (fileItem != null)
                calcSize += fileItem.calcSize();
        }
        return tempSize = calcSize;
    }

    @Override
    public long getSize() {
        return tempSize;
    }

    @Override
    public double getProgress() {
        if (end) return 1;
        if (fileList.length == 0) return 1;
        if (fileItems == null) return 0;
        double progress = 0;
        ArrayList<FileItem> fileItems = new ArrayList<>(this.fileItems);
        for (int i = 0; i < fileItems.size(); i++) {
            FileItem fileItem = fileItems.get(i);
            progress += (fileItem == null ? 1 : fileItem.getProgress()) / fileList.length;
        }
        return progress;
    }

    @Override
    protected void addSize(long size) {
        count++;
        tempSize += size;
        super.addSize(size);
    }

    protected void dir() {
        dirCount++;
        if (parent != null) {
            parent.dir();
        }
    }

    @Override
    public ArrayList<? extends FileItemBase> getFileItems() {
        return fileItems;
    }

    @Override
    public int getCount() {
        return (int) count;
    }

    @Override
    public int getDirCount() {
        return (int) dirCount;
    }
}
