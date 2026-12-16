package lll69.analyze.v2;

import android.content.Context;
import android.os.Bundle;
import android.view.View;
import android.widget.TextView;

import java.util.ArrayList;

import androidx.appcompat.app.AlertDialog;

import lll69.analyze.R;

public class PropertyDialogAndroid extends AlertDialog {
    private AnalyzeActivity2 context;
    private FileItem item;
    private IAnalyzeThreadNative thread;
    private ArrayList<FileItem> items;
    private final String nameString, sizeString, typeString, containsString,
            fileString, dirString, linkString, permString, pathString, depthString, lastModString;

    public PropertyDialogAndroid(AnalyzeActivity2 context) {
        super(context);
        this.context = context;
        setTitle(R.string.properties);
        setMessage("");
        setButton(BUTTON_POSITIVE, context.getString(R.string.ok), (OnClickListener) null);
        nameString = context.getString(R.string.property_name);
        sizeString = context.getString(R.string.property_size);
        typeString = context.getString(R.string.property_type);
        containsString = context.getString(R.string.property_contains);
        fileString = context.getString(R.string.type_file);
        dirString = context.getString(R.string.type_dir);
        linkString = context.getString(R.string.type_link);
        permString = context.getString(R.string.property_permission);
        pathString = context.getString(R.string.property_path);
        depthString = context.getString(R.string.property_depth);
        lastModString = context.getString(R.string.property_last_mod);
    }

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        View messageView = findViewById(android.R.id.message);
        if (messageView instanceof TextView) {
            ((TextView) messageView).setTextIsSelectable(true);
        }
    }

    public void refresh() {
        if (item != null) {
            showItem(item, items, thread);
        }
    }

    public void showItem(FileItem item, ArrayList<FileItem> itemList, IAnalyzeThreadNative thread) {
        this.item = item;
        this.items = itemList;
        this.thread = thread;
        StringBuilder builder = new StringBuilder();
        builder.append(nameString).append(String.valueOf(item.name)).append('\n');
        builder.append(sizeString);
        builder.append(Utils2.formatSize(item.size, true)).append('\n');
        builder.append(typeString);
        switch (item.flags & FileItem.TYPE_MASK) {
            case FileItem.FILE:
                builder.append(fileString);
                break;
            case FileItem.DIR:
                builder.append(dirString);
                break;
            case FileItem.FILE_LINK:
            case FileItem.DIR_LINK:
                builder.append(linkString);
                break;
        }
        builder.append('\n');
        if (item.lastModified != 0) {
            builder.append(lastModString);
            builder.append(context.formatDate(item.lastModified));
            builder.append('\n');
        }
        if ((item.flags & FileItem.PERMISSION_MASK) != 0) {
            builder.append(permString);
            builder.append(Utils2.getPermissionString(item.flags));
            builder.append('\n');
        }
        if (itemList != null && thread != null) {
            if ((item.flags & FileItem.TYPE_MASK) == FileItem.DIR) {
                int includeIndex = itemList.indexOf(item);
                int itemsLen = itemList.size();
                boolean[] excluded = new boolean[itemsLen];
                excluded[0] = true;
                excluded[includeIndex] = false;
                for (int i = 1; i < itemsLen; i++) {
                    if (i != includeIndex && excluded[itemList.get(i).parent]) {
                        excluded[i] = true;
                    }
                }
                excluded[includeIndex] = true;
                int fileCount = 0;
                int dirCount = 0;
                int linkCount = 0;
                for (int i = 0; i < itemsLen; i++) {
                    if (!excluded[i]) {
                        switch (itemList.get(i).flags & FileItem.TYPE_MASK) {
                            case FileItem.FILE:
                                fileCount++;
                                break;
                            case FileItem.DIR:
                                dirCount++;
                                break;
                            case FileItem.FILE_LINK:
                            case FileItem.DIR_LINK:
                                linkCount++;
                                break;
                        }
                    }
                }
                builder.append(containsString);
                if (linkCount == 0) {
                    builder.append(getContext().getString(R.string.property_folder_file, dirCount, fileCount));
                } else {
                    builder.append(getContext().getString(R.string.property_folder_file_link, dirCount, fileCount, linkCount));
                }
                builder.append('\n');
            }
            builder.append(pathString).append(Utils2N.getPath(thread, items, item, false)).append('\n');
        }
        builder.append(String.format(depthString, item.depth));
        setMessage(builder);
    }
}
