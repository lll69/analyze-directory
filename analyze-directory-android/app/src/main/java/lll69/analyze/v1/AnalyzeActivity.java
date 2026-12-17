/*
 * Copyright 2022-2026 lll69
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

import android.annotation.SuppressLint;
import android.app.ProgressDialog;
import android.content.ClipData;
import android.content.ClipboardManager;
import android.content.Context;
import android.content.Intent;
import android.os.Bundle;
import android.text.TextUtils;
import android.view.LayoutInflater;
import android.view.Menu;
import android.view.MenuItem;
import android.view.View;
import android.view.ViewGroup;
import android.widget.TextView;
import android.widget.Toast;

import com.google.android.material.appbar.MaterialToolbar;

import java.io.File;
import java.util.ArrayList;
import java.util.Collection;
import java.util.Collections;
import java.util.Comparator;
import java.util.Date;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.appcompat.widget.ToolBarUtils;
import androidx.core.content.res.TypedArrayUtils;
import androidx.core.widget.ContentLoadingProgressBar;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import lll69.analyze.App;
import lll69.analyze.BaseActivity;
import lll69.analyze.R;
import lll69.fileexplorer.FileExplorerView;

import static androidx.recyclerview.widget.RecyclerView.VERTICAL;
import static lll69.analyze.v1.AnalyzeService.EXTRA_PATH;
import static lll69.analyze.v1.Utils.formatSize;

public class AnalyzeActivity extends BaseActivity {
    MaterialToolbar toolbar;
    RecyclerView recyclerView;
    ContentLoadingProgressBar progressBar;
    String path;
    AnalyzeThread thread;
    ProgressThread progressThread;
    ArrayList<FileItem> fileItems = new ArrayList<>();
    DirItem currentItem;
    Adapter adapter;
    boolean end;
    Menu menu;
    final Runnable createMenu = () -> {
        if (menu != null) {
            menu.add(0, R.id.save, 0, R.string.save);
        }
    };

    @Override
    protected void onCreate(@Nullable Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        path = getIntent().getStringExtra(EXTRA_PATH);
        if (TextUtils.isEmpty(path)) {
            finish();
            return;
        } else {
            path = new File(path).getPath();
        }
        setContentView(R.layout.activity_analyze);
        setSupportActionBar(toolbar = findViewById(R.id.toolbar));
        recyclerView = findViewById(R.id.recyclerView);
        progressBar = findViewById(R.id.progress);
        getSupportActionBar().setDisplayHomeAsUpEnabled(true);
        //setTitle(getString(R.string.analyze_details, (currentItem != null ? currentItem.path : path), 0.));
        setTitle(" ");
        toolbar.setTitle(" ");
        toolbar.setSubtitle(" ");
        {
            TextView v = ToolBarUtils.getTitleTextView(toolbar);
            if (v != null) v.setEllipsize(TextUtils.TruncateAt.START);
            v = ToolBarUtils.getSubtitleTextView(toolbar);
            if (v != null) v.setEllipsize(TextUtils.TruncateAt.START);
        }
        thread = null;
        recyclerView.setAdapter(adapter = new Adapter());
        recyclerView.setLayoutManager(new LinearLayoutManager(this, VERTICAL, false));

        refresh(0, true);
        if (thread == null) {
            startService(new Intent(this, AnalyzeService.class).putExtra(EXTRA_PATH, path));
        }
        progressThread = new ProgressThread();
        progressThread.start();
    }

    @Override
    public boolean onOptionsItemSelected(MenuItem item) {
        switch (item.getItemId()) {
            case android.R.id.home:
                onBackPressed();
                break;
            case R.id.save:
                item.setEnabled(false);
                save();
                break;
        }
        return true;
    }

    void save() {
        final SaveResult s = new SaveResult(thread.root, new File(getExternalFilesDir(null),
                new Date().toLocaleString() + ".json"));
        final ProgressDialog d = new ProgressDialog(this);
        d.setProgressStyle(ProgressDialog.STYLE_HORIZONTAL);
        d.setMax((int) (thread.root.count + thread.root.dirCount));
        d.show();
        s.start();
        new Thread() {
            @Override
            public void run() {
                while (!s.end) {
                    try {
                        sleep(16);
                    } catch (InterruptedException e) {
                        e.printStackTrace();
                        return;
                    }
                    runOnUiThread(() -> {
                        d.setProgress((int) s.getWritten());
                    });
                }
                runOnUiThread(() -> {
                    Toast.makeText(AnalyzeActivity.this, getString(R.string.save_success,
                            String.valueOf(getExternalFilesDir(null))), Toast.LENGTH_SHORT).show();
                    d.dismiss();
                });
            }
        }.start();
    }

    void refresh(double progress, boolean refreshList) {
        if (thread == null) {
            for (AnalyzeService.TaskThread thread : App.getApp().threadList)
                if (path.equals(thread.path))
                    this.thread = thread;
        } else {
            if (currentItem == null) currentItem = thread.root;
            if (progress >= 1) {
                toolbar.setSubtitle(null);
                if (!end) {
                    end = true;
                    createMenu.run();
                }
            } else
                toolbar.setSubtitle((currentItem != null && !path.equals(currentItem.path) ? currentItem.path : thread.currentFile + thread.currentType));
        }
        if (progress >= 1) {
            setTitle(getString(R.string.analyze_finished, (currentItem != null ? currentItem.path : path)));
            if (!end) {
                end = true;
                createMenu.run();
            }
        } else
            setTitle(getString(R.string.analyze_details, (currentItem != null ? currentItem.path : path), progress * 100));
        progressBar.setProgress((int) (progress * 10000));
        if (refreshList && currentItem != null) {
            cloneList(fileItems, currentItem.fileItems);
            Collections.sort(fileItems, Collections.reverseOrder(new Comparator<FileItem>() {
                @Override
                public int compare(FileItem o1, FileItem o2) {
                    return Long.compare(o1.getSize(), o2.getSize());
                }
            }));
            adapter.notifyDataSetChanged();
        }
    }

    @Override
    protected void onDestroy() {
        super.onDestroy();
        if (progressThread != null)
            progressThread.interrupt();
    }

    @Override
    public boolean onCreateOptionsMenu(Menu menu) {
        this.menu = menu;
        if (end) createMenu.run();
        return super.onCreateOptionsMenu(menu);
    }

    class ProgressThread extends Thread {
        public ProgressThread() {
            super("ProgressThread");
        }

        @Override
        public void run() {
            int count = 0;
            double progress = 0;
            while (!(progress >= 1 || (thread != null && thread.size >= 0))) {

                try {
                    sleep(64);
                } catch (Exception e) {
                    e.printStackTrace();
                    return;
                }
                count++;
                if (thread != null && thread.root != null) {
                    progress = thread.root.getProgress();
                }
                final double p = progress;
                final int finalCount = count;
                runOnUiThread(() -> refresh(p, finalCount >= 4));
                if (count >= 4) {
                    count = 0;
                }
            }
            if (thread != null && thread.root != null) {
                progress = thread.root.getProgress();
            }
            final double p = progress;
            runOnUiThread(() -> refresh(p, true));
        }

    }

    class Adapter extends RecyclerView.Adapter<ItemHolder> {

        @NonNull
        @Override
        public ItemHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
            return new ItemHolder(LayoutInflater.from(parent.getContext()).inflate(R.layout.simple_list_item_2, parent, false));
        }

        @Override
        public void onBindViewHolder(@NonNull ItemHolder holder, int position) {
            holder.itemView.setOnClickListener(new View.OnClickListener() {
                @Override
                public void onClick(View v) {
                    int position = holder.getAdapterPosition();
                    if (thread != null && thread.root != null && fileItems != null && position >= 0) {
                        FileItem fileItem = fileItems.get(position);
                        if (fileItem instanceof DirItem) {
                            currentItem = (DirItem) fileItem;
                            refresh(thread.root.getProgress(), true);
                        } else {
                            FileExplorerView.openFile(AnalyzeActivity.this, new File(fileItem.path));
                        }
                    }
                }
            });
            holder.itemView.setOnLongClickListener(new View.OnLongClickListener() {
                @Override
                public boolean onLongClick(View v) {
                    int position = holder.getAdapterPosition();
                    if (thread != null && thread.root != null && fileItems != null && position >= 0) {
                        FileItem fileItem = fileItems.get(position);
                        if (false) {
                            currentItem = (DirItem) fileItem;
                            refresh(thread.root.getProgress(), true);
                        } else {
                            ((ClipboardManager) getSystemService(CLIPBOARD_SERVICE))
                                    .setPrimaryClip(ClipData.newPlainText(null, fileItem.path));
                            Toast.makeText(AnalyzeActivity.this, R.string.copied, Toast.LENGTH_SHORT).show();
                        }
                    }
                    return false;
                }
            });
            if (thread == null || thread.root == null) {
                holder.title.setText(null);
                holder.summary.setText(null);
                return;
            }
            FileItem item = fileItems.get(position);
            holder.title.setText(item.name + (item.isFile ? "" : FileItem.SEPARATOR));
            holder.summary.setText(formatSize(item.getSize(), 3));
        }

        @Override
        public int getItemCount() {
            return fileItems.size();
        }
    }

    class ItemHolder extends RecyclerView.ViewHolder {
        public final TextView title, summary;

        public ItemHolder(@NonNull View itemView) {
            super(itemView);
            title = itemView.findViewById(android.R.id.text1);
            summary = itemView.findViewById(android.R.id.text2);
        }
    }

    public static <T> ArrayList<T> cloneList(ArrayList<T> arrayList, Collection<T> list) {
        arrayList.clear();
        arrayList.ensureCapacity(list.size());
        arrayList.addAll(list);
        return arrayList;
    }

    @SuppressLint("RestrictedApi")
    public static int getAttr(Context c, int attr) {
        attr = TypedArrayUtils.getAttr(c, attr, attr);
        return attr;
    }

    @Override
    public void onBackPressed() {
        if (thread != null && thread.root != null && currentItem != null && currentItem.level > 0 && currentItem.parent != null) {
            currentItem = currentItem.parent;
            refresh(thread.root.getProgress(), true);
        } else
            super.onBackPressed();
    }
}
