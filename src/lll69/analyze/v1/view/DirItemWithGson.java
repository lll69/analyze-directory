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

package lll69.analyze.v1.view;

import java.util.ArrayList;

public class DirItemWithGson extends FileItemWithGson implements DirItemBase {

    public DirItemWithGson() {

    }

    public DirItemWithGson(String path, String name, DirItemWithGson parent, long size, boolean isFile,
                           boolean isLink, int count, int dirCount, String perm, ArrayList<FileItemWithGson> fileItems) {
        this.path = path;
        this.name = name;
        this.parent = parent;
        this.level = parent == null ? 0 : parent.level + 1;
        this.size = size;
        this.isFile = isFile;
        this.isLink = isLink;
        this.count = count;
        this.dirCount = dirCount;
        this.perm = perm;
        this.fileItems = fileItems;
    }

    @Override
    public ArrayList<? extends FileItemBase> getFileItems() {
        return fileItems;
    }

    @Override
    public int getCount() {
        return count;
    }

    @Override
    public int getDirCount() {
        return dirCount;
    }
}
