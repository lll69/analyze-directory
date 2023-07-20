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

import com.google.gson.annotations.SerializedName;

import java.util.ArrayList;

public class FileItemWithGson implements FileItemBase {
    @SerializedName("count")
    int count;
    @SerializedName("dirCount")
    int dirCount;
    @SerializedName("items")
    public ArrayList<FileItemWithGson> fileItems = new ArrayList<>();
    public DirItemWithGson parent;
    @SerializedName("size")
    public long size;
    @SerializedName("isFile")
    public boolean isFile;
    @SerializedName("isLink")
    public boolean isLink = false;
    public int level;
    @SerializedName("path")
    public String path;
    public String name = null;
    @SerializedName("perm")
    public String perm;

    public FileItemWithGson() {

    }

    public long getSize() {
        return size < 0 ? 0 : size;
    }

    @Override
    public DirItemBase getParent() {
        return parent;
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
    public int getLevel() {
        return level;
    }

    @Override
    public boolean isFile() {
        return isFile;
    }
}
