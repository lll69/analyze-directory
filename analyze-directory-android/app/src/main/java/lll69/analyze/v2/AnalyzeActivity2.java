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

package lll69.analyze.v2;

import android.app.ProgressDialog;
import android.content.*;
import android.net.Uri;
import android.os.Bundle;
import android.text.TextUtils;
import android.view.*;
import android.widget.ArrayAdapter;
import android.widget.ProgressBar;
import android.widget.TextView;
import android.widget.Toast;

import com.google.android.material.appbar.MaterialToolbar;
import com.google.android.material.tabs.TabLayout;

import java.io.File;
import java.io.FileOutputStream;
import java.io.IOException;
import java.text.DateFormat;
import java.util.*;
import java.util.concurrent.SynchronousQueue;
import java.util.concurrent.ThreadPoolExecutor;
import java.util.concurrent.TimeUnit;
import java.util.zip.GZIPOutputStream;

import androidx.annotation.Nullable;
import androidx.appcompat.app.AlertDialog;
import androidx.appcompat.widget.SearchView;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.swiperefreshlayout.widget.SwipeRefreshLayout;
import androidx.viewpager.widget.ViewPager;

import lll69.analyze.App;
import lll69.analyze.BaseActivity;
import lll69.analyze.R;

import static lll69.analyze.v2.AnalyzeService2.EXTRA_PATH;

public class AnalyzeActivity2 extends BaseActivity implements Runnable, ViewPager.OnPageChangeListener, OnItemClickListener, OnItemLongClickListener, PathEditorView.OnItemClickListener {
    static final Comparator<FileItem> COMPARATOR = SortDialog.SIZE_COMPARATOR_REVERSE;
    static final Comparator<FileItem> COMPARATOR_REVERSE = SortDialog.SIZE_COMPARATOR;
    static final FileItem[] EMPTY_FILE_ITEM = new FileItem[0];
    public static final String EXTRA_IS_VIEW_JSON = "is_json";
    public static int BIG_FILES_COUNT = 8192;
    public static int DEEP_FILES_COUNT = 8192;
    final ThreadPoolExecutor searchFilesExecutor = new ThreadPoolExecutor(1, 1, 0, TimeUnit.MICROSECONDS, new SynchronousQueue<>(), new ThreadPoolExecutor.DiscardPolicy());
    IAnalyzeThreadNative thread;
    ArrayList<FileItem> items;
    MaterialToolbar toolbar;
    ViewPager pager;
    PageAdapter adapter;
    Adapter filesAdapter;
    Adapter bigFilesAdapter;
    Adapter deepFilesAdapter;
    Adapter searchFilesAdapter;
    String path;
    char separator;
    boolean end, copyFinished;
    boolean filterFile = true, filterDir = true;

    Toast showingToast;

    PathEditorView pathEditorView;
    TextView titleText;
    SearchView searchView;
    Menu menu;
    MenuItem searchItem, sortItem, filesOnlyItem, dirsOnlyItem;
    String searchKey;
    FileItem currentDir;
    PropertyDialogAndroid propertyDialog;
    DateFormat dateFormat;
    Date dateCache;
    ArrayList<FileItem> currentItems = new ArrayList<>();
    ArrayList<FileItem> bigFileItems = new ArrayList<>();
    ArrayList<FileItem> deepFileItems = new ArrayList<>();
    ArrayList<FileItem> searchFileItems = new ArrayList<>();
    ArrayList<FileItem> searchFileItemsTemp = new ArrayList<>();
    Comparator<FileItem> currentFilesComparator = COMPARATOR;
    Comparator<FileItem> searchFilesComparator;
    Runnable searchFilesRunnable = new Runnable() {
        @Override
        public void run() {
            String searchKey = AnalyzeActivity2.this.searchKey;
            ArrayList<FileItem> searchFileItems = AnalyzeActivity2.this.searchFileItems;
            ArrayList<FileItem> itemsTemp = AnalyzeActivity2.this.searchFileItemsTemp;
            itemsTemp.clear();

            FileItem[] items = AnalyzeActivity2.this.items.toArray(EMPTY_FILE_ITEM);
            int itemsLen = items.length;
            int includeIndex = Arrays.asList(items).indexOf(currentDir);
            if (includeIndex > 0) {
                boolean[] excluded = new boolean[itemsLen];
                excluded[0] = true;
                excluded[includeIndex] = false;
                for (int i = 1; i < itemsLen; i++) {
                    if (i != includeIndex && excluded[items[i].parent]) {
                        excluded[i] = true;
                    }
                }
                excluded[includeIndex] = true;
                if (searchKey != null) {
                    boolean filterFile = AnalyzeActivity2.this.filterFile;
                    boolean filterDir = AnalyzeActivity2.this.filterDir;
                    if (searchKey.isEmpty()) {
                        for (int i = 0; i < itemsLen; i++) {
                            if (!excluded[i]) {
                                FileItem item = items[i];
                                boolean isDir = (item.flags & FileItem.TYPE_MASK) == FileItem.DIR;
                                if ((filterFile && !isDir) || (filterDir && isDir)) {
                                    itemsTemp.add(item);
                                }
                            }
                        }
                    } else {
                        for (int i = 0; i < itemsLen; i++) {
                            if (!excluded[i]) {
                                FileItem item = items[i];
                                boolean isDir = (item.flags & FileItem.TYPE_MASK) == FileItem.DIR;
                                if ((filterFile && !isDir) || (filterDir && isDir)) {
                                    if (StringCache.getLow(item.name).contains(searchKey)) {
                                        itemsTemp.add(item);
                                    }
                                }
                            }
                        }
                    }
                    if (searchFilesComparator != null) {
                        Collections.sort(itemsTemp, searchFilesComparator);
                    }
                }
            } else {
                if (searchKey != null) {
                    if (searchKey.isEmpty()) {
                        boolean filterFile = AnalyzeActivity2.this.filterFile;
                        boolean filterDir = AnalyzeActivity2.this.filterDir;
                        if (filterFile && filterDir) {
                            itemsTemp.addAll(AnalyzeActivity2.this.items);
                        } else {
                            for (FileItem item : items) {
                                boolean isDir = (item.flags & FileItem.TYPE_MASK) == FileItem.DIR;
                                if ((filterFile && !isDir) || (filterDir && isDir)) {
                                    itemsTemp.add(item);
                                }
                            }
                        }
                    } else {
                        boolean filterFile = AnalyzeActivity2.this.filterFile;
                        boolean filterDir = AnalyzeActivity2.this.filterDir;
                        for (FileItem item : items) {
                            boolean isDir = (item.flags & FileItem.TYPE_MASK) == FileItem.DIR;
                            if ((filterFile && !isDir) || (filterDir && isDir)) {
                                if (StringCache.getLow(item.name).contains(searchKey)) {
                                    itemsTemp.add(item);
                                }
                            }
                        }
                    }
                    if (searchFilesComparator != null) {
                        Collections.sort(itemsTemp, searchFilesComparator);
                    }
                }
            }
            runOnUiThread(new Runnable() {
                @Override
                public void run() {
                    searchFileItems.clear();
                    searchFileItems.addAll(searchFileItemsTemp);
                    searchFilesAdapter.notifyDataSetChanged();
                    adapter.refreshViews[3].setRefreshing(false);
                }
            });
        }
    };

    @Override
    protected void onCreate(@Nullable Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        path = getIntent().getStringExtra(EXTRA_PATH);
        boolean isViewJson = getIntent().getBooleanExtra(EXTRA_IS_VIEW_JSON, false);
        if (TextUtils.isEmpty(path)) {
            finish();
            return;
        } else if (!isViewJson) {
            path = new File(path).getPath();
        }
        setContentView(R.layout.activity_analyze2);
        setSupportActionBar(toolbar = findViewById(R.id.toolbar));

        dateFormat = DateFormat.getDateTimeInstance();
        dateCache = new Date();

        pathEditorView = findViewById(R.id.path_editor);
        pathEditorView.setListener(this);
        titleText = findViewById(R.id.title_text);
        searchView = new SearchView(this);
        searchView.setIconified(false);
        searchView.setIconifiedByDefault(false);
        pager = findViewById(R.id.pager);
        pager.setAdapter(adapter = new PageAdapter(this));
        pager.addOnPageChangeListener(this);
        TabLayout tabs = findViewById(R.id.tabs);
        tabs.setupWithViewPager(pager);
        filesAdapter = new Adapter(this, currentItems);
        filesAdapter.setItemClickListener(this);
        filesAdapter.setItemLongClickListener(this);
        bigFilesAdapter = new Adapter(this, bigFileItems);
        bigFilesAdapter.setItemClickListener(this);
        bigFilesAdapter.setItemLongClickListener(this);
        deepFilesAdapter = new Adapter(this, deepFileItems);
        deepFilesAdapter.setItemClickListener(this);
        deepFilesAdapter.setItemLongClickListener(this);
        searchFilesAdapter = new Adapter(this, searchFileItems);
        searchFilesAdapter.setItemClickListener(this);
        searchFilesAdapter.setItemLongClickListener(this);
        adapter.fileList.setAdapter(filesAdapter);
        adapter.fileList.setLayoutManager(new LinearLayoutManager(this, LinearLayoutManager.VERTICAL, false));
        adapter.refreshViews[0].setOnRefreshListener(new SwipeRefreshLayout.OnRefreshListener() {
            @Override
            public void onRefresh() {
                updateFilesList();
                adapter.refreshViews[0].setRefreshing(false);
            }
        });
        adapter.bigFiles.setAdapter(bigFilesAdapter);
        adapter.bigFiles.setLayoutManager(new LinearLayoutManager(this, LinearLayoutManager.VERTICAL, false));
        adapter.refreshViews[1].setOnRefreshListener(new SwipeRefreshLayout.OnRefreshListener() {
            @Override
            public void onRefresh() {
                updateBigFileList();
                adapter.refreshViews[1].setRefreshing(false);
            }
        });
        adapter.deepFiles.setAdapter(deepFilesAdapter);
        adapter.deepFiles.setLayoutManager(new LinearLayoutManager(this, LinearLayoutManager.VERTICAL, false));
        adapter.refreshViews[2].setOnRefreshListener(new SwipeRefreshLayout.OnRefreshListener() {
            @Override
            public void onRefresh() {
                updateDeepFileList();
                adapter.refreshViews[2].setRefreshing(false);
            }
        });
        adapter.searchFiles.setAdapter(searchFilesAdapter);
        adapter.searchFiles.setLayoutManager(new LinearLayoutManager(this, LinearLayoutManager.VERTICAL, false));
        adapter.refreshViews[3].setOnRefreshListener(new SwipeRefreshLayout.OnRefreshListener() {
            @Override
            public void onRefresh() {
                updateSearchFileList();
            }
        });

        items = new ArrayList<>();
        if (isViewJson) {
            this.thread = App.getApp().threadList2.get(path);
            if (this.thread == null) {
                finish();
                return;
            }
            path = this.thread.getPath();
            separator = this.thread.getSeparator();
            pathEditorView.setSeparator(separator);
            updatePage();
        } else {
            IAnalyzeThreadNative thread = App.getApp().threadList2.get(path);
            if (thread == null) {
                startService(new Intent(this, AnalyzeService2.class).putExtra(EXTRA_PATH, path));
            }
        }
        toolbar.post(this);
    }

    void updatePage() {
        if (thread != null) {
            switch (pager.getCurrentItem()) {
                case 0:
                    updateFilesList();
                    break;
                case 1:
                    updateBigFileList();
                    break;
                case 2:
                    updateDeepFileList();
                    break;
                case 3:
                    updateSearchFileList();
                    break;
            }
            PropertyDialogAndroid propertyDialog = this.propertyDialog;
            if (propertyDialog != null && propertyDialog.isShowing()) {
                propertyDialog.refresh();
            }
        }
    }

    @Override
    public void run() {
        if (thread == null) {
            end = false;
            for (IAnalyzeThreadNative thread : App.getApp().threadList2.values()) {
                if (thread.getPath().equals(path)) {
                    this.thread = thread;
                    separator = thread.getSeparator();
                    pathEditorView.setSeparator(separator);
                    setTitle(getString(R.string.analyze_details_no_progress, path));
                    titleText.setText(R.string.analyzing);
                    break;
                }
            }
        }
        if (thread != null) {
            if (!end) {
                if (thread.isEnd()) {
                    end = true;
                    finishAnalyzeNative();
                }
                updatePage();
            }
        }
        if (!end) {
            toolbar.postDelayed(this, 500);
        }
    }

    void updateItems() {
        if (end) {
            if (copyFinished) {
                return;
            }
            copyFinished = true;
        }
        ArrayList<FileItem> items = this.items;
        if (items == null || thread == null) return;
        int size = items.size();
        int itemCount = thread.getCount();
        thread.copyItemNumbers(0, size, items);
        if (size < itemCount) {
            items.addAll(new ArrayWrapper<>(thread.copyItems(size, itemCount - size)));
        }
    }

    void updateFilesList() {
        updateItems();
        ArrayList<FileItem> items = this.items;
        int itemSize = items.size();
        if (this.currentDir == null && itemSize > 0) {
            this.currentDir = items.get(0);
            pathEditorView.showPath(this, items, this.currentDir);
        }
        FileItem currentDir = this.currentDir;
        if (currentDir.parent == -1) {
            if (end) {
                setTitle(getString(R.string.analyze_finished, path));
                titleText.setText(null);
            } else {
                setTitle(getString(R.string.analyze_details_no_progress, path));
                titleText.setText(R.string.analyzing);
            }
        } else {
            setTitle(String.valueOf(currentDir.name));
            if (end) {
                titleText.setText(null);
            } else {
                titleText.setText(R.string.analyzing);
            }
        }
        ArrayList<FileItem> currentItems = this.currentItems;
        Utils2N.getAllChild(items, currentDir, currentItems);
        if (currentFilesComparator != null) {
            Collections.sort(currentItems, currentFilesComparator);
        }
        filesAdapter.setList(currentItems);
        filesAdapter.notifyDataSetChanged();
    }

    void updateBigFileList() {
        updateItems();
        ArrayList<FileItem> items = this.items;
        int itemsLen = items.size();
        int includeIndex = items.indexOf(currentDir);
        PriorityQueue<FileItem> queue = new PriorityQueue<>(BIG_FILES_COUNT + 1, COMPARATOR_REVERSE);
        if (includeIndex > 0) {
            boolean[] excluded = new boolean[itemsLen];
            excluded[0] = true;
            excluded[includeIndex] = false;
            for (int i = 1; i < itemsLen; i++) {
                if (i != includeIndex && excluded[items.get(i).parent]) {
                    excluded[i] = true;
                }
            }
            excluded[includeIndex] = true;
            for (int i = 0; i < itemsLen; i++) {
                if (!excluded[i]) {
                    FileItem item = items.get(i);
                    if ((item.flags & FileItem.TYPE_MASK) == FileItem.FILE) {
                        queue.add(item);
                        if (queue.size() > BIG_FILES_COUNT)
                            queue.poll();
                    }
                }
            }
        } else {
            for (int i = 0; i < itemsLen; i++) {
                FileItem item = items.get(i);
                if ((item.flags & FileItem.TYPE_MASK) == FileItem.FILE) {
                    queue.add(item);
                    if (queue.size() > BIG_FILES_COUNT)
                        queue.poll();
                }
            }
        }
        ArrayList<FileItem> sortedList = this.bigFileItems;
        sortedList.clear();
        sortedList.ensureCapacity(queue.size());
        while (!queue.isEmpty()) {
            sortedList.add(queue.poll());
        }
        Collections.reverse(sortedList);
        bigFilesAdapter.setList(sortedList);
        bigFilesAdapter.notifyDataSetChanged();
    }

    void updateDeepFileList() {
        updateItems();
        ArrayList<FileItem> items = this.items;
        int itemsLen = items.size();
        ArrayList<FileItem> sortedList = this.deepFileItems;
        sortedList.clear();
        int includeIndex = items.indexOf(currentDir);
        if (includeIndex <= 0) {
            if (itemsLen > DEEP_FILES_COUNT) {
                sortedList.addAll(items.subList(itemsLen - DEEP_FILES_COUNT, itemsLen));
            } else {
                sortedList.addAll(items);
            }
        } else {
            boolean[] excluded = new boolean[itemsLen];
            excluded[0] = true;
            excluded[includeIndex] = false;
            for (int i = 1; i < itemsLen; i++) {
                if (i != includeIndex && excluded[items.get(i).parent]) {
                    excluded[i] = true;
                }
            }
            excluded[includeIndex] = true;
            int addedCount = 0;
            sortedList.ensureCapacity(DEEP_FILES_COUNT);
            for (int i = itemsLen - 1; i >= 0 && addedCount < DEEP_FILES_COUNT; i--) {
                if (!excluded[i]) {
                    addedCount++;
                    sortedList.add(items.get(i));
                }
            }
        }
        Collections.reverse(sortedList);
        deepFilesAdapter.setList(sortedList);
        deepFilesAdapter.notifyDataSetChanged();
    }

    void updateSearchFileList() {
        searchFilesExecutor.execute(searchFilesRunnable);
    }

    @Override
    public void onPageSelected(int position) {
        if (menu != null) {
            menu.setGroupVisible(R.id.filter_group, position == 3);
            searchItem.setVisible(position == 3);
            sortItem.setVisible(position == 0 || position == 3);
        }
        updatePage();
    }

    @Override
    public void onPageScrollStateChanged(int state) {
    }

    @Override
    public void onPageScrolled(int position, float positionOffset, int positionOffsetPixels) {
    }

    String formatDate(long date) {
        dateCache.setTime(date);
        return dateFormat.format(dateCache);
    }

    void finishAnalyzeNative() {
        setTitle(getString(R.string.analyze_finished, path));
        titleText.setText(null);
        this.<ProgressBar>findViewById(R.id.progress).setVisibility(View.GONE);
        updateItems();
    }

    void copyText(String text) {
        ((ClipboardManager) getSystemService(CLIPBOARD_SERVICE)).setPrimaryClip(ClipData.newPlainText(null, text));
        if (showingToast != null) {
            showingToast.cancel();
        }
        (showingToast = Toast.makeText(this, getString(R.string.copied_format, text), Toast.LENGTH_SHORT)).show();
    }

    public void showItemDialog(FileItem item) {
        showItemDialog(item, false, false);
    }

    public void showItemDialog(FileItem item, boolean showListOption, boolean openDirectly) {
        String permission = Utils2.getPermissionString(item.flags);
        String path = Utils2N.getPath(this.path, items, separator, item, false);
        File itemFile = separator == File.separatorChar ? new File(path) : null;
        ArrayList<Integer> optionIds = new ArrayList<>();
        ArrayList<String> options = new ArrayList<>();
        options.add(getString(R.string.copy_file_name));
        optionIds.add(R.string.copy_file_name);
        options.add(getString(R.string.copy_full_path));
        optionIds.add(R.string.copy_full_path);
        if ((item.flags & FileItem.PERMISSION_MASK) != 0) {
            options.add(getString(R.string.copy_permission_format, permission));
            optionIds.add(R.string.copy_permission_format);
        }
        if (itemFile != null && itemFile.exists()) {
            options.add(getString(R.string.open_file));
            optionIds.add(R.string.open_file);
        }
        if (showListOption && item.parent != -1) {
            options.add(getString(R.string.show_in_list));
            optionIds.add(R.string.show_in_list);
        }
        options.add(getString(R.string.properties));
        optionIds.add(R.string.properties);
        new AlertDialog.Builder(this)
                .setAdapter(new ArrayAdapter<>(this, android.R.layout.simple_list_item_1, options), new DialogInterface.OnClickListener() {
                    @Override
                    public void onClick(DialogInterface dialog, int which) {
                        switch (optionIds.get(which)) {
                            case R.string.copy_file_name:
                                copyText(String.valueOf(item.name));
                                break;
                            case R.string.copy_full_path:
                                copyText(path);
                                break;
                            case R.string.copy_permission_format:
                                copyText(permission);
                                break;
                            case R.string.open_file:
                                App.disableStrictMode();
                                try {
                                    startActivity(new Intent(Intent.ACTION_VIEW).setDataAndType(Uri.fromFile(itemFile), "*/*"));
                                } catch (ActivityNotFoundException ignored) {
                                }
                                break;
                            case R.string.show_in_list:
                                if (openDirectly && (item.flags & FileItem.TYPE_MASK) == FileItem.DIR) {
                                    currentDir = item;
                                    pathEditorView.showPath(AnalyzeActivity2.this, items, currentDir);
                                    updateFilesList();
                                } else {
                                    currentDir = items.get(item.parent);
                                    pathEditorView.showPath(AnalyzeActivity2.this, items, currentDir);
                                    updateFilesList();
                                    adapter.fileList.scrollToPosition(currentItems.indexOf(item));
                                }
                                pager.setCurrentItem(0);
                                break;
                            case R.string.properties:
                                showPropertyDialog(item);
                                break;
                        }
                    }
                })
                .setNegativeButton(R.string.cancel, null)
                .show();
    }

    public void showPropertyDialog(FileItem item) {
        PropertyDialogAndroid dialog = this.propertyDialog;
        if (dialog == null) {
            dialog = new PropertyDialogAndroid(this);
            this.propertyDialog = dialog;
        }
        dialog.showItem(item, items, thread);
        dialog.show();
    }

    @Override
    protected void onDestroy() {
        super.onDestroy();
        if (toolbar != null)
            toolbar.removeCallbacks(this);
        searchFilesExecutor.shutdownNow();
    }

    @Override
    public void onItemClick(Adapter adapter, View item, int position) {
        if (adapter == filesAdapter) {
            FileItem clickedItem = currentItems.get(position);
            if ((clickedItem.flags & FileItem.TYPE_MASK) == FileItem.DIR) {
                this.currentDir = clickedItem;
                pathEditorView.showPath(this, items, this.currentDir);
                updateFilesList();
            } else {
                showItemDialog(clickedItem);
            }
        } else if (adapter == bigFilesAdapter) {
            FileItem clickedItem = bigFileItems.get(position);
            showItemDialog(clickedItem, true, true);
        } else if (adapter == deepFilesAdapter) {
            FileItem clickedItem = deepFileItems.get(position);
            showItemDialog(clickedItem, true, true);
        } else if (adapter == searchFilesAdapter) {
            FileItem clickedItem = searchFileItems.get(position);
            showItemDialog(clickedItem, true, true);
        }
    }

    @Override
    public boolean onItemLongClick(Adapter adapter, View item, int position) {
        if (adapter == filesAdapter) {
            FileItem clickedItem = currentItems.get(position);
            showItemDialog(clickedItem);
            return true;
        } else if (adapter == bigFilesAdapter) {
            FileItem clickedItem = bigFileItems.get(position);
            showItemDialog(clickedItem, true, true);
            return true;
        } else if (adapter == deepFilesAdapter) {
            FileItem clickedItem = deepFileItems.get(position);
            showItemDialog(clickedItem, true, true);
            return true;
        } else if (adapter == searchFilesAdapter) {
            FileItem clickedItem = searchFileItems.get(position);
            showItemDialog(clickedItem, true, true);
            return true;
        }
        return false;
    }

    @Override
    public void onBackPressed() {
        if (pager.getCurrentItem() == 0) {
            if (currentDir != null && currentDir.parent != -1) {
                currentDir = items.get(currentDir.parent);
                pathEditorView.showPath(this, items, currentDir);
                updateFilesList();
            } else {
                finish();
            }
        } else {
            pager.setCurrentItem(0);
        }
    }

    @Override
    public void onItemClick(FileItem item, FileItem nextItem) {
        currentDir = item;
        pathEditorView.showPath(this, items, currentDir);
        updateFilesList();
        adapter.fileList.scrollToPosition(currentItems.indexOf(nextItem));
        pager.setCurrentItem(0);
    }

    @Override
    public boolean onCreateOptionsMenu(Menu menu) {
        getMenuInflater().inflate(R.menu.menu_analyze2, menu);
        this.menu = menu;
        searchItem = menu.findItem(R.id.search);
        sortItem = menu.findItem(R.id.sort);
        filesOnlyItem = menu.findItem(R.id.files_only);
        dirsOnlyItem = menu.findItem(R.id.dirs_only);
        return true;
    }

    @Override
    public boolean onOptionsItemSelected(MenuItem item) {
        int itemId = item.getItemId();
        switch (itemId) {
            case R.id.save:
            case R.id.save_gz: {
                final boolean isGz = itemId == R.id.save_gz;
                final ProgressDialog d = new ProgressDialog(this);
                d.setProgressStyle(ProgressDialog.STYLE_SPINNER);
                d.show();
                new Thread() {
                    @Override
                    public void run() {
                        File saveDir = getExternalFilesDir(null);
                        if (saveDir == null) {
                            saveDir = getFilesDir();
                        }
                        File savedDir = saveDir;
                        Exception result;
                        if (!isGz) {
                            result = thread.saveJson(new File(savedDir,
                                    System.currentTimeMillis() + ".json").getPath());
                        } else {
                            Exception realResult = null;
                            try (
                                    FileOutputStream fo = new FileOutputStream(new File(savedDir,
                                            System.currentTimeMillis() + ".json.gz"));
                                    GZIPOutputStream gzOut = new GZIPOutputStream(fo)
                            ) {
                                thread.saveJson(gzOut);
                            } catch (Exception e) {
                                realResult = e;
                            }
                            result = realResult;
                        }
                        runOnUiThread(new Runnable() {
                            @Override
                            public void run() {
                                d.dismiss();
                                if (result == null) {
                                    Toast.makeText(AnalyzeActivity2.this, getString(R.string.save_success,
                                            String.valueOf(savedDir)), Toast.LENGTH_LONG).show();
                                } else {
                                    Toast.makeText(AnalyzeActivity2.this, getString(R.string.save_failed,
                                            result instanceof AnalyzeNative2.ErrnoException ? result.getMessage() : String.valueOf(result),
                                            String.valueOf(savedDir)), Toast.LENGTH_SHORT).show();
                                }
                            }
                        });
                    }
                }.start();
                break;
            }
            case R.id.search: {
                SearchView searchView = this.searchView;
                ViewParent searchParent = searchView.getParent();
                if (searchParent instanceof ViewGroup) {
                    ((ViewGroup) searchParent).removeView(searchView);
                }
                new AlertDialog.Builder(this)
                        .setTitle(android.R.string.search_go)
                        .setView(searchView)
                        .setNegativeButton(R.string.cancel, null)
                        .setPositiveButton(R.string.ok, new DialogInterface.OnClickListener() {
                            @Override
                            public void onClick(DialogInterface dialog, int which) {
                                String newSearchKey = String.valueOf(searchView.getQuery());
                                if (newSearchKey.isEmpty()) {
                                    if (searchKey == null) {
                                        new AlertDialog.Builder(AnalyzeActivity2.this)
                                                .setMessage(R.string.show_all_alert)
                                                .setNegativeButton(R.string.no, null)
                                                .setPositiveButton(R.string.yes, new DialogInterface.OnClickListener() {
                                                    @Override
                                                    public void onClick(DialogInterface dialog, int which) {
                                                        searchKey = "";
                                                        updateSearchFileList();
                                                    }
                                                })
                                                .show();
                                    } else {
                                        searchKey = null;
                                        updateSearchFileList();
                                    }
                                } else {
                                    searchKey = newSearchKey.toLowerCase(Locale.ENGLISH);
                                    updateSearchFileList();
                                }
                            }
                        })
                        .show();
                break;
            }
            case R.id.files_only:
                filterFile = true;
                dirsOnlyItem.setChecked(false);
                filterDir = item.isChecked();
                item.setChecked(!filterDir);
                updateSearchFileList();
                break;
            case R.id.dirs_only:
                filterDir = true;
                filesOnlyItem.setChecked(false);
                filterFile = item.isChecked();
                item.setChecked(!filterFile);
                updateSearchFileList();
                break;
            case R.id.sort:
                switch (pager.getCurrentItem()) {
                    case 0:
                        SortDialog dialog = new SortDialog(this);
                        dialog.selectComparator(currentFilesComparator);
                        dialog.setButtonClickListener(new DialogInterface.OnClickListener() {
                            @Override
                            public void onClick(DialogInterface d, int which) {
                                if (which == DialogInterface.BUTTON_POSITIVE) {
                                    currentFilesComparator = dialog.selectedComparator();
                                    updateFilesList();
                                }
                            }
                        });
                        dialog.show();
                        break;
                    case 3:
                        dialog = new SortDialog(this);
                        dialog.selectComparator(searchFilesComparator);
                        dialog.setButtonClickListener(new DialogInterface.OnClickListener() {
                            @Override
                            public void onClick(DialogInterface d, int which) {
                                if (which == DialogInterface.BUTTON_POSITIVE) {
                                    searchFilesComparator = dialog.selectedComparator();
                                    updateSearchFileList();
                                }
                            }
                        });
                        dialog.show();
                        break;
                }
                break;
        }
        return super.onOptionsItemSelected(item);
    }

    public class Adapter extends ArrayRAdapter<FileItem, Adapter.Holder> {
        private OnItemClickListener listener;
        private OnItemLongClickListener longClickListener;

        public Adapter(Context context, List<FileItem> list) {
            super(context, list, R.layout.simple_list_item_2, android.R.id.text1);
        }

        @Override
        public Holder onCreateViewHolder(ViewGroup parent, int viewType) {
            return new Holder(createView(parent));
        }

        @Override
        public void onBindViewHolder(Holder holder, int position) {
            FileItem item = getItem(position);
            if ((item.flags & FileItem.TYPE_MASK) == FileItem.DIR) {
                holder.text.setText((String.valueOf(item.name) + separator));
            } else {
                holder.text.setText(String.valueOf(item.name));
            }
            String summaryText = Utils2.formatSize(item.size, true);
            if (item.lastModified != 0) {
                summaryText += "    " + formatDate(item.lastModified);
            }
            holder.summary.setText(summaryText);
        }

        public void setItemClickListener(OnItemClickListener listener) {
            this.listener = listener;
        }

        public void setItemLongClickListener(OnItemLongClickListener longClickListener) {
            this.longClickListener = longClickListener;
        }

        void onItemClick(Holder holder) {
            if (listener != null) {
                listener.onItemClick(this, holder.itemView, holder.getAdapterPosition());
            }
        }

        boolean onItemLongClick(Holder holder) {
            if (longClickListener != null) {
                return longClickListener.onItemLongClick(this, holder.itemView, holder.getAdapterPosition());
            }
            return false;
        }

        public class Holder extends ArrayRAdapter<FileItem, Holder>.ItemHolder implements View.OnClickListener, View.OnLongClickListener {
            final TextView summary;

            public Holder(View itemView) {
                super(itemView);
                summary = itemView.findViewById(android.R.id.text2);
                summary.setAlpha(0.75f);
                itemView.setOnClickListener(this);
                itemView.setOnLongClickListener(this);
            }

            @Override
            public void onClick(View v) {
                onItemClick(this);
            }

            @Override
            public boolean onLongClick(View v) {
                return onItemLongClick(this);
            }
        }
    }
}
