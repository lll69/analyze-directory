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

package lll69.fileexplorer;

import android.app.Activity;
import android.content.Context;
import android.content.Intent;
import android.content.pm.ApplicationInfo;
import android.content.res.ColorStateList;
import android.net.Uri;
import android.os.Build;
import android.os.Environment;
import android.util.AttributeSet;
import android.view.View;
import android.webkit.MimeTypeMap;
import android.widget.ImageView;
import android.widget.TextView;
import android.widget.Toast;

import java.io.File;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Objects;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.coordinatorlayout.widget.CoordinatorLayout;
import androidx.core.content.ContextCompat;
import androidx.core.widget.ImageViewCompat;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;
import androidx.swiperefreshlayout.widget.SwipeRefreshLayout;

import lll69.analyze.BuildConfig;
import lll69.analyze.R;
import lll69.fileexplorer.FilesAdapter.ItemInfo;

import static android.content.Intent.ACTION_VIEW;
import static lll69.fileexplorer.FolderPath.FILE_SEP;
import static lll69.fileexplorer.FolderPath.FILE_SEP_STR;

public class FileExplorerView
        extends CoordinatorLayout
        implements FolderPath.OnNavigatedListener,
        BaseAdapter.OnItemClickListener,
        SwipeRefreshLayout.OnRefreshListener {
    public static final String TAG = "FileExplorerView";
    private final RecyclerView recyclerView;
    private FilesAdapter adapter;
    private final Activity activity;
    private final View prompt;
    private final TextView text;
    private final ImageView empty;
    private final SwipeRefreshLayout refresh;
    private FolderPath pathView = null;
    private ColorStateList textColor;
    private OnFileClickListener fileClickListener;

    public FileExplorerView(@NonNull Context context) {
        this(context, null);
    }

    public FileExplorerView(@NonNull Context context, @Nullable AttributeSet attrs) {
        this(context, attrs, 0);
    }

    public FileExplorerView(@NonNull Context context, @Nullable AttributeSet attrs, int defStyleAttr) {
        super(context, attrs, defStyleAttr);
        inflate(context, R.layout.file_explorer_view, this);
        activity = (Activity) context;
        prompt = findViewById(R.id.prompt);
        text = findViewById(R.id.text);
        empty = findViewById(R.id.empty);
        refresh = findViewById(R.id.refresh);
        refresh.setOnRefreshListener(this);
        refresh.setColorSchemeResources(R.color.purple_500);
        textColor = text.getTextColors();
        adapter = new FilesAdapter(new ArrayList<>(), getContext());
        recyclerView = findViewById(R.id.recycler_view);
        recyclerView.setLayoutManager(new LinearLayoutManager(context, RecyclerView.VERTICAL, false));
        recyclerView.setAdapter(adapter);
        adapter.setOnItemClickListener(this);
    }

    public void bind(FolderPath pathView) {
        this.pathView = pathView;
        pathView.setOnNavigatedListener(this);
    }

    public void unbind() {
        pathView.setOnNavigatedListener(null);
        pathView = null;
    }

    @Override
    public void onNavigated(String path, boolean fromUser) {
        refresh.setRefreshing(true);
        new Thread() {
            @Override
            public void run() {
                ArrayList<FilesAdapter.ItemInfo> list;
                try {
                    list = FilesAdapter.convertList(adapter, new File(path).listFiles());
                    ArrayList<ItemInfo> finalList = list;
                    activity.runOnUiThread(() -> {
                        if (finalList.isEmpty()) {
                            text.setText(R.string.empty_folder);
                            text.setTextColor(textColor);

                            ImageViewCompat.setImageTintList(empty, textColor);
                            prompt.setVisibility(VISIBLE);
                        } else {
                            prompt.setVisibility(GONE);
                        }
                    });
                } catch (Exception e) {
                    e.printStackTrace();
                    list = new ArrayList<>();
                    ArrayList<ItemInfo> finalList1 = list;
                    activity.runOnUiThread(() -> {
                        ColorStateList error = ColorStateList.valueOf(ContextCompat.getColor(getContext(), R.color.purple_500));
                        text.setTextColor(error);
                        ImageViewCompat.setImageTintList(empty, error);
                        text.setText(R.string.permission_denied);
                        prompt.setVisibility(VISIBLE);
                        addFiles(path, finalList1);
                    });
                }
                ArrayList<ItemInfo> finalList2 = list;
                activity.runOnUiThread(() -> {
                    adapter.setList(finalList2);
                    Collections.sort(adapter.getList(), FilesAdapter.SortByName.singleton.get());

                    adapter.notifyDataChanged();

                    refresh.setRefreshing(false);
                });
            }
        }.start();
    }

    private void addFiles(String path, ArrayList<ItemInfo> list) {
        File f = new File(path);
        path = f.getPath();
        if (path.equals("/")) {
            list.add(adapter.new ItemInfo(new File("/data")));
            list.add(adapter.new ItemInfo(new File("/dev")));
            list.add(adapter.new ItemInfo(new File("/etc")));
            list.add(adapter.new ItemInfo(new File("/mnt")));
            list.add(adapter.new ItemInfo(new File("/proc")));
            list.add(adapter.new ItemInfo(new File("/sdcard")));
            list.add(adapter.new ItemInfo(new File("/storage")));
            list.add(adapter.new ItemInfo(new File("/system")));
        } else if (path.equals("/storage")) {
            list.add(adapter.new ItemInfo(new File("/storage/emulated")));
        } else if (path.equals("/storage/emulated")) {
            list.add(adapter.new ItemInfo(new File("/storage/emulated/0")));
        } else if (path.equals("/data")) {
            list.add(adapter.new ItemInfo(new File("/data/app")));
            list.add(adapter.new ItemInfo(new File("/data/data")));
            list.add(adapter.new ItemInfo(new File("/data/media")));
            list.add(adapter.new ItemInfo(new File("/data/system")));
            list.add(adapter.new ItemInfo(new File("/data/user")));
            list.add(adapter.new ItemInfo(new File("/data/user_de")));
        } else if (path.equals("/data/app")) {
            List<ApplicationInfo> apps = getContext().getPackageManager().getInstalledApplications(0);
            for (ApplicationInfo app : apps) {
                File apk = new File(app.sourceDir).getParentFile();
                if (apk.exists())
                    list.add(adapter.new ItemInfo(apk));
            }
        } else if (path.equals("/data/user")) {
            list.add(adapter.new ItemInfo(new File("/data/user/0")));
        } else if (path.equals("/data/user_de")) {
            list.add(adapter.new ItemInfo(new File("/data/user_de/0")));
        } else if (path.equals("/data/data") || path.startsWith("/data/user")) {
            if (path.startsWith("/data/user")) {
                String[] s = path.split(FILE_SEP_STR);
                if (s.length == 3) {
                    try {
                        Integer.parseInt(s[2]);
                    } catch (NumberFormatException e) {
                        e.printStackTrace();
                        return;
                    }
                } else return;
            }
            List<ApplicationInfo> apps;
            apps = getContext().getPackageManager().getInstalledApplications(0);
            for (ApplicationInfo app : apps) {
                File apk = new File(path + FILE_SEP + app.packageName);
                if (apk.exists())
                    list.add(adapter.new ItemInfo(apk));
            }
            File apk = new File(path + FILE_SEP + BuildConfig.APPLICATION_ID);
            if (apk.exists())
                list.add(adapter.new ItemInfo(apk));
        } else if (path.equals(new File(Environment.getExternalStorageDirectory(), "Android/data").getPath())) {
            // try to list Android/[U+200B]data
            if (Build.VERSION.SDK_INT >= 29) {
                File newPath = new File(path.replace("Android/data", "Android/" + '\u200b' + "data"));
                list.add(adapter.new ItemInfo(newPath));
            }
        }
    }

    @Override
    public void onItemClick(View item, int position, long id) {
        File file = adapter.getItem(position).file;
        if (!file.isDirectory()) {
            if (fileClickListener != null)
                fileClickListener.onFileClick(file);
            else
                openFile(file);
            return;
        }
        if (pathView != null)
            pathView.setPath(file.getPath());
    }

    public void setFileClickListener(OnFileClickListener fileClickListener) {
        this.fileClickListener = fileClickListener;
    }

    public static void openFile(Context context, File file) {
        //Toast.makeText(getContext(), R.string.open_file, Toast.LENGTH_SHORT).show();
        Intent intent = new Intent(ACTION_VIEW).setDataAndType(
                Uri.fromFile(file),
                MimeTypeMap.getSingleton().getMimeTypeFromExtension(FileUtil.getExtension(file.getPath())));

        intent = Intent.createChooser(intent,
                context.getString(R.string.open_file));
        intent.putExtra(Intent.EXTRA_ALTERNATE_INTENTS, new Intent(ACTION_VIEW, Uri.fromFile(file), context, OpenWithActivity.class));
        try {
            context.startActivity(intent);
        } catch (RuntimeException e) {
            Toast.makeText(context, e.toString(), Toast.LENGTH_SHORT).show();
        }
    }

    public void openFile(File file) {
        openFile(getContext(), file);
    }

    @Override
    public void onRefresh() {
        onNavigated(pathView.getPath(), false);
    }
}
