/*
 * Copyright 2026 lll69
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

package lll69.analyze.v2;

import java.io.BufferedOutputStream;
import java.io.FileOutputStream;
import java.io.IOException;
import java.io.OutputStream;
import java.io.OutputStreamWriter;
import java.util.ArrayList;

import lll69.analyze.BuildConfig;

public class AnalyzeThreadJson20 implements IAnalyzeThreadNative {
    private final ReadJson20 data;
    private final ArrayList<FileItem> items;
    private final String path;

    public AnalyzeThreadJson20(ReadJson20 data) {
        this.path = data.path;
        this.data = data;
        this.items = data.items;
    }

    @Override
    public void copyItemNumbers(int start, int end, ArrayList<FileItem> out) {
        // unnecessary since numbers are prefilled
    }

    @Override
    public FileItem[] copyItems(int start, int len) {
        ArrayList<FileItem> itemsOrigin = this.items;
        FileItem[] items = new FileItem[len];
        for (int i = 0; i < len; i++) {
            items[i] = itemsOrigin.get(start + i);
        }
        return items;
    }

    @Override
    public Exception saveJson(String writePath) {
        try (OutputStream out = new FileOutputStream(writePath)) {
            saveJson(out);
        } catch (Exception e) {
            return e;
        }
        return null;
    }

    @Override
    public void saveJson(OutputStream out) throws IOException {
        SaveJson20 writer = new SaveJson20(BuildConfig.VERSION_NAME + "-a");
        writer.items = data.items;
        writer.path = data.path;
        writer.separator = data.separator;
        try (BufferedOutputStream bo = new BufferedOutputStream(out);
             OutputStreamWriter ow = new OutputStreamWriter(bo)) {
            writer.write(ow);
        }
    }

    @Override
    public int getCount() {
        return items.size();
    }

    public char getSeparator() {
        return data.separator.charAt(0);
    }

    @Override
    public String getPath() {
        return path;
    }

    @Override
    public boolean isStart() {
        return true;
    }

    @Override
    public boolean isEnd() {
        return true;
    }
}
