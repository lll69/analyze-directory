

package lll69.fileexplorer;

import android.annotation.SuppressLint;
import android.content.Context;
import android.content.res.ColorStateList;
import android.graphics.drawable.Drawable;
import android.os.AsyncTask;
import android.text.TextUtils;
import android.view.View;
import android.webkit.MimeTypeMap;
import android.widget.CheckBox;
import android.widget.ImageView;

import com.ipaulpro.afilechooser.utils.FileUtils;

import java.io.File;
import java.io.Serializable;
import java.text.Collator;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.List;

import androidx.annotation.NonNull;
import androidx.core.content.ContextCompat;
import androidx.core.widget.ImageViewCompat;

import lll69.analyze.R;
import lll69.util.Singleton;

public class FilesAdapter extends BaseTextAdapter<FilesAdapter.ItemHolder, FilesAdapter.ItemInfo> implements BaseAdapter.OnItemLongClickListener {
    public static final String TAG = "FilesAdapter";
    private boolean isSelecting = false;
    private boolean canSelect = true;
    private boolean notify = false;
    private boolean checkboxAlwaysVisible = false;
    private final ArrayList<AsyncTask<File, Void, Drawable>> iconTasks = new ArrayList<>();
    private final HashMap<File, Drawable> appIcons = new HashMap<>();

    public FilesAdapter(ArrayList<ItemInfo> list, Context context) {
        super(list, R.layout.item_icon_text);
        setOnItemLongClickListener(this);
        this.context = context;
    }

    public static ArrayList<ItemInfo> convertList(FilesAdapter adapter, File[] files) {
        ArrayList<ItemInfo> list = new ArrayList<>();
        for (File file : files) {
            list.add(adapter.new ItemInfo(file));
        }
        return list;
    }

    public void setCheckboxAlwaysVisible(boolean checkboxAlwaysVisible) {
        this.checkboxAlwaysVisible = checkboxAlwaysVisible;
    }

    public class ItemInfo extends IconTextAdapter.TextInfo implements Serializable {
        public File file;
        FileUtil.FileSize size;
        String fileName;
        String type;
        Drawable smallIcon;
        Runnable refreshIcons = () -> {
        };
        boolean isDirectory;

        public ItemInfo(File file) {
            this.file = file;
            title = fileName = file.getName();
            isDirectory = file.isDirectory();
            if (!isDirectory) {
                iconRes = R.drawable.ic_insert_drive_file_48dp;
                try {
                    setFileIcon();
                } catch (Exception e) {
                    e.printStackTrace();
                }
                try {
                    size = FileUtil.getSize(file);
                    summary = (Math.round(size.sizeDouble * 100) / 100) + size.sizeUnit;
                } catch (Exception e) {
                    e.printStackTrace();
                }
            } else {
                iconRes = R.drawable.ic_folder_48dp;
                summaryRes = R.string.folder;
                try {
                    setFolderSummary(context);
                    summaryRes = 0;
                } catch (Exception e) {
                    e.printStackTrace();
                }
            }
        }

        @SuppressLint("StaticFieldLeak")
        private void setFileIcon() {
            String ext = FileUtil.getExtension(fileName);
            if (ext == null) return;
            type = MimeTypeMap.getSingleton().getMimeTypeFromExtension(ext);

            if (TextUtils.isEmpty(type))
                type = "application//";
            if (type.startsWith("text/"))
                iconRes = R.drawable.ic_text_snippet_48dp;
            else if (type.startsWith("audio/"))
                iconRes = R.drawable.ic_music_note_48dp;
            else if (type.startsWith("image/"))
                iconRes = R.drawable.ic_image_48dp;
            else if (type.startsWith("video/"))
                iconRes = R.drawable.ic_movie_48dp;
            else if (type.startsWith("application/")) {
                String t = type.substring("application/".length());

                if ("vnd.android.package-archive".equals(t))
                    iconRes = R.drawable.ic_android_48dp;
                else if ("zip".equals(t) || "gz".equals(ext) || "xz".equals(ext) || "rar".equals(t) || "x-gtar".equals(t) || "x-tar".equals(t))
                    iconRes = R.drawable.ic_archive_48dp;
                else if ("ttf".equals(ext) || "ttc".equals(ext) || "eot".equals(ext) || "otf".equals(ext) || "woff".equals(ext)) {
                    iconRes = R.drawable.ic_font_download_48dp;
                }
            }
        }

        void setFolderSummary(Context context) {
            int filesCount = file.listFiles(FileUtils.sFileFilter).length;
            int foldersCount = file.listFiles(FileUtils.sDirFilter).length;
            summary = context.getString(R.string.folder_details, foldersCount, filesCount);
        }

        @Override
        public String toString() {
            return "ItemInfo{" +
                    "file=" + file +
                    ", fileName='" + fileName + '\'' +
                    ", isFile=" + file.isFile() +
                    '}';
        }
    }

    public static class ItemHolder extends IconTextAdapter.ItemHolder {
        public ImageView image, smallIcon;
        public CheckBox check;

        public ItemHolder(View view) {
            super(view);
            image = view.findViewById(R.id.image);
            smallIcon = view.findViewById(R.id.icon_small);
            check = view.findViewById(R.id.checkbox);
        }
    }

    @Override
    protected ItemHolder getItemHolder(View view) {
        return new ItemHolder(view);
    }

    public boolean canSelect() {
        return canSelect;
    }

    public void setCanSelect(boolean canSelect) {
        this.canSelect = canSelect;
    }

    public boolean isSelecting() {
        return isSelecting;
    }

    @Override
    public void onBindViewHolder(@NonNull ItemHolder holder, int position) {
        ItemInfo info = getItem(position);
        super.onBindViewHolder((BaseTextAdapter.ItemHolder) holder, position);
        if (info.iconRes != 0)
            info.icon = ContextCompat.getDrawable(context, info.iconRes);
        holder.icon.setImageDrawable(info.icon);
        ImageViewCompat.setImageTintList(holder.icon, ColorStateList.valueOf(ContextCompat.getColor(context, R.color.purple_500)));
        info.refreshIcons = () -> {
            holder.icon.setImageDrawable(info.icon);
            holder.smallIcon.setImageDrawable(info.smallIcon);
        };
        isSelecting = false;
        holder.check.setClickable(true);
        holder.check.setFocusable(true);
        holder.check.setLongClickable(true);
        if (isSelecting) {
            holder.check.setVisibility(View.VISIBLE);
        } else {
            holder.check.setChecked(false);
            holder.check.setVisibility(checkboxAlwaysVisible ? View.VISIBLE : View.GONE);
        }
        //holder.check.setLongClickable(true);
        holder.check.setOnCheckedChangeListener(null);
        holder.check.setChecked(false);
        if (false) {
            //holder.itemView.setSelected(true);
            holder.itemView.setActivated(true);
        } else {
            //holder.itemView.setSelected(false);
            holder.itemView.setActivated(false);
        }
        holder.check.setOnCheckedChangeListener((buttonView, isChecked) -> {
            if (isChecked) {
                //selection.select(getItem(holder.getAdapterPosition()).toString());
                //buttonView.setBackground(context.getDrawable(Util.getAttrResId(context, R.attr.colorSurface)));
            } else {
                //selection.deselect(getItem(holder.getAdapterPosition()).toString());
                //buttonView.setBackground(null);
            }
        });
        holder.itemView.setOnClickListener(new HolderOnClickListener(holder));
        //holder.itemView.setOnLongClickListener(new HolderOnLongClickListener(holder));
    }

    @Override
    public void onBindViewHolder(@NonNull ItemHolder holder, int position, @NonNull List<Object> payloads) {
        if (!checkboxAlwaysVisible)
            for (Object p : payloads)
                if (SELECTION_REFRESH_EVENT.equals(p) && false)
                    return;
        super.onBindViewHolder(holder, position, payloads);
    }

    @Override
    public void setList(ArrayList<ItemInfo> list) {
        super.setList(list);
        for (AsyncTask<File, Void, Drawable> task : iconTasks) {
            task.cancel(true);
        }
        appIcons.clear();
    }

    @Override
    protected void filter() {
        super.filter();
    }

    public static class SortByName implements Comparator<ItemInfo> {
        public static final Singleton<SortByName> singleton = new Singleton<SortByName>() {
            @Override
            protected SortByName create() {
                return new SortByName();
            }
        };

        @Override
        public int compare(ItemInfo o1, ItemInfo o2) {
            int result = o1.isDirectory == o2.isDirectory ? 0 : o1.isDirectory ? -1 : 1;
            if (result != 0) return result;
            result = o1.fileName.compareToIgnoreCase(o2.fileName);
            if (result != 0) return result;
            return o1.fileName.compareTo(o2.fileName);
        }
    }

    @Override
    public boolean onItemLongClick(View item, int position, long id) {
        if (true) {
            return false;
        }
        if (!isSelecting) {
            isSelecting = true;
            notifyDataChanged();
            return true;
        }
        return false;
    }
}