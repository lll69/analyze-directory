package lll69.analyze.v2;

import android.app.ProgressDialog;
import android.content.*;
import android.net.Uri;
import android.os.Bundle;
import android.os.Handler;
import android.os.Message;
import android.os.ParcelFileDescriptor;
import android.view.Menu;
import android.view.MenuItem;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ArrayAdapter;
import android.widget.TextView;
import android.widget.Toast;

import com.google.gson.Gson;
import com.google.gson.JsonParseException;

import java.io.File;
import java.io.FileNotFoundException;
import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.nio.charset.Charset;
import java.util.ArrayList;
import java.util.Collections;
import java.util.Comparator;
import java.util.List;
import java.util.zip.GZIPInputStream;

import androidx.annotation.Nullable;
import androidx.appcompat.app.AlertDialog;
import androidx.appcompat.app.AppCompatActivity;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import lll69.analyze.v2.AnalyzeService2;
import lll69.analyze.App;
import lll69.analyze.R;

public class ViewJsonActivity2 extends AppCompatActivity {
    RecyclerView recyclerView;
    Adapter adapter;
    GsonData20 data;
    ArrayList<FileItemGson> itemData;
    FileItemGson currentItem;

    @Override
    protected void onCreate(@Nullable Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_view2);
        setSupportActionBar(findViewById(R.id.toolbar));
        recyclerView = findViewById(R.id.recyclerView);
        adapter = new Adapter(this, Collections.emptyList());
        recyclerView.setAdapter(adapter);
        recyclerView.setLayoutManager(new LinearLayoutManager(this, LinearLayoutManager.VERTICAL, false));
        openJson();
    }

    @Override
    public boolean onCreateOptionsMenu(Menu menu) {
        getMenuInflater().inflate(R.menu.menu_view2, menu);
        return true;
    }

    @Override
    public boolean onOptionsItemSelected(MenuItem item) {
        switch (item.getItemId()) {
            case R.id.open_json:
                openJson();
                break;
            case R.id.view_new:
                viewNew();
                break;
        }
        return true;
    }

    private void viewNew() {
        if (data != null) {
            String randomPath = "./\0/" + Math.random();
            App.getApp().threadList2.put(randomPath, new AnalyzeThreadJson(data));
            startActivity(new Intent(this, AnalyzeActivity2.class).putExtra(AnalyzeActivity2.EXTRA_IS_VIEW_JSON, true)
                    .putExtra(AnalyzeService2.EXTRA_PATH, randomPath));
        }
    }

    private void openJson() {
        startActivityForResult(new Intent(Intent.ACTION_GET_CONTENT).setType("*/*").addCategory(Intent.CATEGORY_DEFAULT), 1);
    }

    @SuppressWarnings("HandlerLeak")
    private void loadJson(Uri uri, boolean isGz) {
        final InputStreamWithProgress in;
        final long size;
        final ProgressDialog dialog = new ProgressDialog(this);
        dialog.setCancelable(false);
        dialog.setTitle(R.string.load_json);
        dialog.setProgressStyle(ProgressDialog.STYLE_HORIZONTAL);
        try {
            ParcelFileDescriptor pfd = getContentResolver().openFileDescriptor(uri, "r");
            size = pfd.getStatSize();
            in = new InputStreamWithProgress(new ParcelFileDescriptor.AutoCloseInputStream(pfd));
        } catch (FileNotFoundException e) {
            e.printStackTrace();
            Toast.makeText(this, getString(R.string.error) + '\n' + e, Toast.LENGTH_SHORT).show();
            return;
        }
        dialog.setButton(DialogInterface.BUTTON_NEGATIVE, getString(R.string.cancel), new DialogInterface.OnClickListener() {
            @Override
            public void onClick(DialogInterface dialog, int which) {
                try {
                    in.close();
                } catch (IOException e) {
                    e.printStackTrace();
                }
            }
        });
        long sizeLong = size;
        int shift = 0;
        while (sizeLong > Integer.MAX_VALUE) {
            sizeLong >>= 1;
            shift++;
        }
        int sizeInt = (int) sizeLong;
        int sizeShift = shift;
        Handler handler = new Handler() {
            @Override
            public void handleMessage(Message msg) {
                switch (msg.what) {
                    case 1:
                        long progress = in.getProgress();
                        dialog.setMax(sizeInt);
                        dialog.setProgress((int) (progress >> sizeShift));
                        if (progress >= size) {
                            dialog.dismiss();
                        } else {
                            sendEmptyMessageDelayed(1, 200);
                        }
                        break;
                    case 2:
                        Toast.makeText(ViewJsonActivity2.this, getString(R.string.error) + '\n' + msg.obj, Toast.LENGTH_SHORT).show();
                        break;
                    case 3:
                        onReadData((GsonData20) msg.obj);
                        break;
                }
            }
        };
        dialog.show();
        handler.sendEmptyMessage(1);
        new Thread() {
            @Override
            public void run() {
                GsonData20 readData;
                try {
                    InputStream wrappedIn = isGz ? new GZIPInputStream(in) : in;
                    InputStreamReader ir = new InputStreamReader(wrappedIn, Charset.forName("UTF-8"));
                    readData = new Gson().fromJson(ir, GsonData20.class);
                } catch (JsonParseException | IOException e) {
                    in.progress = size;
                    handler.obtainMessage(2, e).sendToTarget();
                    return;
                } finally {
                    try {
                        in.close();
                    } catch (IOException e) {
                        handler.obtainMessage(2, e).sendToTarget();
                    }
                }
                handler.obtainMessage(3, readData).sendToTarget();
            }
        }.start();
    }

    void onReadData(GsonData20 data) {
        this.data = data;
        if (Utils2.MAX_JSON_VERSION.compareTo(data.version) < 0 || "2.0".compareTo(data.version) > 0) {
            Toast.makeText(this, getString(R.string.json_error_version, data.version), Toast.LENGTH_SHORT).show();
            return;
        }
        if (data.data == null || data.data.isEmpty()) {
            Toast.makeText(this, R.string.json_error_no_data, Toast.LENGTH_SHORT).show();
            return;
        }
        this.itemData = data.data;
        viewNew();
        displayItem(data.data.get(0));
    }

    @Override
    protected void onActivityResult(int requestCode, int resultCode, Intent data) {
        super.onActivityResult(requestCode, resultCode, data);
        if (requestCode == 1 && resultCode == RESULT_OK) {
            Uri uri = data.getData();
            new AlertDialog.Builder(this)
                    .setTitle(R.string.load_json_v2)
                    .setAdapter(new ArrayAdapter<String>(this, android.R.layout.simple_list_item_1, new String[]{
                            getString(R.string.load_json_as_json),
                            getString(R.string.load_json_as_gz),
                    }), new DialogInterface.OnClickListener() {
                        @Override
                        public void onClick(DialogInterface dialogInterface, int i) {
                            if (i == 0)
                                loadJson(uri, false);
                            else if (i == 1)
                                loadJson(uri, true);
                        }
                    })
                    .show();
        }
    }

    void onItemClick(int position) {
        FileItemGson item = adapter.getItem(position);
        if ((item.flags & FileItem.TYPE_MASK) == FileItem.DIR) {
            displayItem(item);
            return;
        }
        String permission = Utils2.getPermissionString(item.flags);
        String path = Utils2.getPath(data.path, itemData, data.separator.charAt(0), item, false);
        File itemFile = File.separator.equals(data.separator) ? new File(path) : null;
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
        new AlertDialog.Builder(this)
                .setAdapter(new ArrayAdapter<>(this, android.R.layout.simple_list_item_1, options), new DialogInterface.OnClickListener() {
                    @Override
                    public void onClick(DialogInterface dialog, int which) {
                        switch (optionIds.get(which)) {
                            case R.string.copy_file_name:
                                ((ClipboardManager) getSystemService(CLIPBOARD_SERVICE)).setPrimaryClip(ClipData.newPlainText(null, item.name));
                                break;
                            case R.string.copy_full_path:
                                ((ClipboardManager) getSystemService(CLIPBOARD_SERVICE)).setPrimaryClip(ClipData.newPlainText(null, path));
                                break;
                            case R.string.copy_permission_format:
                                ((ClipboardManager) getSystemService(CLIPBOARD_SERVICE)).setPrimaryClip(ClipData.newPlainText(null, permission));
                                break;
                            case R.string.open_file:
                                try {
                                    startActivity(new Intent(Intent.ACTION_VIEW).setDataAndType(Uri.fromFile(itemFile), "*/*"));
                                } catch (ActivityNotFoundException ignored) {
                                }
                                break;
                        }
                    }
                })
                .setNegativeButton(R.string.cancel, null)
                .show();
    }

    private void displayItem(FileItemGson item) {
        currentItem = item;
        String path = Utils2.getPath(data.path, itemData, data.separator.charAt(0), item, false);
        setTitle(path);
        ArrayList<FileItemGson> children = Utils2.getAllChild(itemData, item);
        Collections.sort(children, new Comparator<FileItemGson>() {
            @Override
            public int compare(FileItemGson o1, FileItemGson o2) {
                return Long.compare(o2.size, o1.size);
            }
        });
        adapter.setList(children);
        adapter.notifyDataSetChanged();
    }

    @Override
    public void onBackPressed() {
        if (currentItem != null) {
            int parent = currentItem.parent;
            if (parent != -1) {
                FileItemGson parentItem = itemData.get(parent);
                displayItem(parentItem);
                return;
            }
        }
        new AlertDialog.Builder(this)
                .setMessage(R.string.exit_alert)
                .setPositiveButton(R.string.ok, new DialogInterface.OnClickListener() {
                    @Override
                    public void onClick(DialogInterface dialog, int which) {
                        finish();
                    }
                })
                .setNegativeButton(R.string.cancel, null)
                .show();
    }

    public class Adapter extends ArrayRAdapter<FileItemGson, Adapter.Holder> {
        public Adapter(Context context, List<FileItemGson> list) {
            super(context, list, R.layout.simple_list_item_2, android.R.id.text1);
        }

        @Override
        public Holder onCreateViewHolder(ViewGroup parent, int viewType) {
            return new Holder(createView(parent));
        }

        @Override
        public void onBindViewHolder(Holder holder, int position) {
            FileItemGson item = getItem(position);
            holder.text.setText(item.name);
            if ((item.flags & FileItem.TYPE_MASK) == FileItem.DIR) {
                holder.text.append(data.separator);
            }
            holder.summary.setText(Utils2.formatSize(item.size, 3, true));
            holder.itemView.setOnClickListener(new View.OnClickListener() {
                @Override
                public void onClick(View v) {
                    onItemClick(holder.getAdapterPosition());
                }
            });
        }

        public class Holder extends ArrayRAdapter<FileItemGson, Holder>.ItemHolder {
            final TextView summary;

            public Holder(View itemView) {
                super(itemView);
                summary = itemView.findViewById(android.R.id.text2);
            }
        }
    }
}
