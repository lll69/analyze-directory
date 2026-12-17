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

package lll69.analyze;

import android.app.NotificationChannel;
import android.app.NotificationManager;
import android.content.ClipData;
import android.content.ClipboardManager;
import android.content.DialogInterface;
import android.content.Intent;
import android.content.pm.PackageManager;
import android.net.Uri;
import android.os.Build;
import android.os.Bundle;
import android.os.Environment;
import android.provider.Settings;
import android.view.Menu;
import android.view.MenuItem;
import android.view.View;
import android.view.inputmethod.EditorInfo;
import android.widget.*;

import java.io.File;
import java.util.ArrayList;

import androidx.annotation.Nullable;
import androidx.appcompat.app.AlertDialog;
import androidx.core.app.ActivityCompat;
import androidx.core.content.ContextCompat;

import lll69.analyze.v1.AnalyzeActivity;
import lll69.analyze.v1.Utils;
import lll69.analyze.v2.AnalyzeActivity2;
import lll69.analyze.v2.AnalyzeService2;
import lll69.analyze.v2.ViewJsonActivity2;
import lll69.fileexplorer.FileExplorerView;
import lll69.fileexplorer.FolderPath;

import static android.Manifest.permission.READ_EXTERNAL_STORAGE;
import static android.Manifest.permission_group.STORAGE;
import static android.os.Build.VERSION_CODES.O;
import static lll69.analyze.App.assertion;

public class MainActivity extends BaseActivity implements AdapterView.OnItemClickListener {
    private static final int REQUEST_ANALYZE = 1;
    public static final String MAX_LEVEL = "max_level";
    public static final String CHOOSE = "choose";
    public static final String NOTIFY = "notify";
    public static final String OPEN_JSON_V2 = "open_json_v2";
    public static final String COPY_COMMAND = "copy_command";
    ListView listView;
    ArrayList<String> items;
    String pathToRequestPermission;
    boolean useV1;

    @Override
    protected void onCreate(@Nullable Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_main);
        items = new ArrayList<>();
        items.add(Environment.getExternalStorageDirectory().getPath());
        items.add(Environment.getExternalStorageDirectory().getPath() + "/Android/" + '\u200b' + "data");
        items.add(CHOOSE);
        items.add(OPEN_JSON_V2);
        items.add(COPY_COMMAND);
        listView = findViewById(R.id.list);
        listView.setAdapter(new ArrayAdapter<String>(this,
                android.R.layout.simple_list_item_1, android.R.id.text1, items) {
            @Override
            public String getItem(int position) {
                String item = super.getItem(position);
                if (CHOOSE.equals(item)) {
                    item = getString(R.string.choose_directory);
                } else if (OPEN_JSON_V2.equals(item)) {
                    item = getString(R.string.load_json_v2);
                } else if (COPY_COMMAND.equals(item)) {
                    item = getString(R.string.copy_analyze_command);
                } else if (position == 0) {
                    item = getString(R.string.internal_storage);
                } else if (position == 1) {
                    item = getString(R.string.internal_storage_android_data);
                }
                return item;
            }
        });
        listView.setOnItemClickListener(this);
        if (Build.VERSION.SDK_INT >= O)
            ((NotificationManager) getSystemService(NOTIFICATION_SERVICE)).createNotificationChannel(new NotificationChannel(NOTIFY, "Notification", NotificationManager.IMPORTANCE_DEFAULT));
    }

    @Override
    public void onItemClick(AdapterView<?> parent, View view, int position, long id) {
        String path = items.get(position);
        if (COPY_COMMAND.equals(path)) {
            open(COPY_COMMAND);
            return;
        }
        try {
            if (ContextCompat.checkSelfPermission(this, READ_EXTERNAL_STORAGE) != PackageManager.PERMISSION_GRANTED) {
                pathToRequestPermission = path;
                ActivityCompat.requestPermissions(this, new String[]{READ_EXTERNAL_STORAGE}, REQUEST_ANALYZE);
                Toast.makeText(this, getString(R.string.grant_permission,
                        getPackageManager().getPermissionGroupInfo(STORAGE, 0)
                                .loadLabel(getPackageManager())), Toast.LENGTH_SHORT).show();
            } else {
                open(path);
            }
        } catch (Exception e) {
            e.printStackTrace();
        }
    }

    @Override
    public void onRequestPermissionsResult(int requestCode, String[] permissions, int[] grantResults) {
        super.onRequestPermissionsResult(requestCode, permissions, grantResults);
        if (requestCode == REQUEST_ANALYZE) {
            if (ContextCompat.checkSelfPermission(this, READ_EXTERNAL_STORAGE) != PackageManager.PERMISSION_GRANTED) {
                if (ActivityCompat.shouldShowRequestPermissionRationale(this, READ_EXTERNAL_STORAGE)) {
                    try {
                        Toast.makeText(this, getString(R.string.grant_permission,
                                getPackageManager().getPermissionGroupInfo(STORAGE, 0)
                                        .loadLabel(getPackageManager())), Toast.LENGTH_SHORT).show();
                        startActivity(new Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS).setData(Uri.parse("package:" + BuildConfig.APPLICATION_ID)));
                    } catch (Exception ignored) {
                    }
                }
            } else if (pathToRequestPermission != null) {
                open(pathToRequestPermission);
            }
        }
    }

    void open(String path) {
        if (CHOOSE.equals(path)) {
            LinearLayout l = new LinearLayout(this);
            l.setOrientation(LinearLayout.VERTICAL);
            HorizontalScrollView scrollView = new HorizontalScrollView(this);
            FolderPath p = new FolderPath(this);
            scrollView.addView(p);
            scrollView.setFillViewport(true);
            l.addView(scrollView);
            p.setPath(items.get(0) + "/");
            p.setOnClickListener(new FolderPath.InputPathListener(this));
            FileExplorerView v = new FileExplorerView(this);
            l.addView(v);
            v.bind(p);
            v.onRefresh();
            AlertDialog d = new AlertDialog.Builder(this)
                    .setView(l)
                    .setPositiveButton(R.string.ok, (dialog, which) -> {
                        try {
                            File f = new File(p.getPath());
                            assertion(f.canRead());
                            f.listFiles();
                            startActivity(new Intent(this, useV1 ? AnalyzeActivity.class : AnalyzeActivity2.class)
                                    .putExtra(AnalyzeService2.EXTRA_PATH, f.getPath()));
                        } catch (Throwable e) {
                            e.printStackTrace();
                            Toast.makeText(this, R.string.permission_denied, Toast.LENGTH_SHORT).show();
                        }
                    })
                    .setNegativeButton(R.string.cancel, null)
                    .create();
            d.show();
        } else if (OPEN_JSON_V2.equals(path)) {
            startActivity(new Intent(this, ViewJsonActivity2.class));
        } else if (COPY_COMMAND.equals(path)) {
            String command = new File(getApplicationInfo().nativeLibraryDir, "libanalyze_exec.so").getPath();
            ((ClipboardManager) getSystemService(CLIPBOARD_SERVICE)).setPrimaryClip(ClipData.newPlainText(null, command));
            Toast.makeText(this, getString(R.string.copied_format, command), Toast.LENGTH_SHORT).show();
        } else {
            startActivity(new Intent(this, useV1 ? AnalyzeActivity.class : AnalyzeActivity2.class)
                    .putExtra(AnalyzeService2.EXTRA_PATH, path));
        }
    }

    @Override
    public boolean onCreateOptionsMenu(Menu menu) {
        getMenuInflater().inflate(R.menu.main_menu, menu);
        menu.findItem(R.id.set_enter_v1).setChecked(useV1);
        return true;
    }

    @Override
    public boolean onOptionsItemSelected(MenuItem item) {
        switch (item.getItemId()) {
            case R.id.set_max_level_v1:
                openSettings();
                break;
            case R.id.set_enter_v1:
                item.setChecked(useV1 = !item.isChecked());
                break;
            default:
                return false;
        }
        return true;
    }

    void openSettings() {
        EditText ed = new EditText(this);
        ed.setInputType(EditorInfo.TYPE_CLASS_NUMBER);
        new AlertDialog.Builder(this)
                .setTitle(R.string.max_level)
                .setMessage(R.string.max_level_summary)
                .setView(ed)
                .setPositiveButton(R.string.ok, (DialogInterface dialog, int which) -> {
                    try {
                        int num = Integer.parseInt(String.valueOf(ed.getText()));
                        if (num < 8) {
                            if (num <= 0) {
                                App.writeIntPref(this, MAX_LEVEL, Integer.MAX_VALUE);
                            } else {
                                Toast.makeText(this, R.string.error_max_level, Toast.LENGTH_SHORT).show();
                            }
                            return;
                        }
                        App.writeIntPref(this, MAX_LEVEL, num);
                    } catch (NumberFormatException e) {
                        e.printStackTrace();
                        Toast.makeText(this, R.string.error, Toast.LENGTH_SHORT).show();
                    }
                    Utils.setMaxLevel(App.readIntPref(this, MAX_LEVEL, Integer.MAX_VALUE));
                })
                .show();
    }
}
