package lll69.analyze.v2;

import java.util.ArrayList;
import java.util.Arrays;

import javax.swing.*;

public class PropertyDialog extends JDialog {
    final AnalyzeFrame owner;
    final JTextArea textArea;
    final JScrollPane scrollPane;
    FileItem item;

    public PropertyDialog(AnalyzeFrame owner, FileItem item) {
        super(owner, false);
        this.owner = owner;
        setTitle("属性");
        textArea = new JTextArea();
        textArea.setEditable(false);
        textArea.setLineWrap(true);
        scrollPane = new JScrollPane(textArea);
        scrollPane.setHorizontalScrollBarPolicy(ScrollPaneConstants.HORIZONTAL_SCROLLBAR_NEVER);
        add(scrollPane);
        setSize(400, 300);
        this.item = item;
        synchronized (owner.propertyDialogs) {
            owner.propertyDialogs.add(this);
        }
        initProperty(owner, item, null);
    }

    public void initProperty(AnalyzeFrame frame, FileItem item, FileItem[] items) {
        StringBuilder builder = new StringBuilder();
        builder.append("名称：\t").append(StringCache.get(item.name)).append('\n');
        if ((item.flags & FileItem.TYPE_MASK) == FileItem.DIR) {
            builder.append("总大小：\t");
        } else {
            builder.append("大小：\t");
        }
        builder.append(Utils2.formatSize(item.size, true)).append('\n');
        builder.append("类型：\t");
        switch (item.flags & FileItem.TYPE_MASK) {
            case FileItem.FILE:
                builder.append("文件");
                break;
            case FileItem.DIR:
                builder.append("文件夹");
                break;
            case FileItem.FILE_LINK:
                builder.append("文件链接");
                break;
            case FileItem.DIR_LINK:
                builder.append("文件夹链接");
                break;
        }
        builder.append('\n');
        long lastModified = item.lastModified;
        if(lastModified != 0){
            builder.append("修改日期：\t");
            builder.append(frame.formatDate(lastModified));
            builder.append('\n');
        }
        if ((item.flags & FileItem.PERMISSION_MASK) != 0) {
            builder.append("权限：\t");
            builder.append(Utils2.getPermissionString(item.flags));
            builder.append('\n');
        }
        if (frame.thread != null) {
            ArrayList<FileItem> itemList = frame.thread.items;
            if (itemList != null) {
                if ((item.flags & FileItem.TYPE_MASK) == FileItem.DIR) {
                    if (items == null) {
                        items = itemList.toArray(AnalyzeFrame.EMPTY_FILE_ITEM);
                    }
                    int includeIndex = Arrays.asList(items).indexOf(item);
                    int itemsLen = items.length;
                    boolean[] excluded = new boolean[itemsLen];
                    excluded[0] = true;
                    excluded[includeIndex] = false;
                    for (int i = 1; i < itemsLen; i++) {
                        if (i != includeIndex && excluded[items[i].parent]) {
                            excluded[i] = true;
                        }
                    }
                    excluded[includeIndex] = true;
                    int fileCount = 0;
                    int dirCount = 0;
                    int linkCount = 0;
                    for (int i = 0; i < itemsLen; i++) {
                        if (!excluded[i]) {
                            switch (items[i].flags & FileItem.TYPE_MASK) {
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
                    builder.append("包含：\t");
                    if (linkCount == 0) {
                        builder.append(String.format("%d个文件夹，%d个文件", dirCount, fileCount));
                    } else {
                        builder.append(String.format("%d个文件夹，%d个文件，%d个链接", dirCount, fileCount, linkCount));
                    }
                    builder.append('\n');
                }
                builder.append("路径：\t").append(Utils2.getPath(frame.thread, item, false)).append('\n');
            }
        }
        builder.append(String.format("深度：\t%d", item.depth));
        textArea.setText(builder.toString());
    }

    @Override
    public void dispose() {
        super.dispose();
        synchronized (owner.propertyDialogs) {
            owner.propertyDialogs.remove(this);
        }
    }
}
