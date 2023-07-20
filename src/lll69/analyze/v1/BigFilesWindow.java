package lll69.analyze.v1;

import java.awt.*;
import java.awt.event.WindowListener;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.PriorityQueue;

import javax.swing.*;
import javax.swing.event.ListSelectionEvent;
import javax.swing.event.ListSelectionListener;

import lll69.analyze.v1.view.DirItemBase;
import lll69.analyze.v1.view.FileItemBase;

import static lll69.analyze.v1.DetailsWindow.toStringVector;

public class BigFilesWindow extends JDialog implements ListSelectionListener {
    //*
    static int count = 2048;
    final JList<String> itemList;
    final JScrollPane scrollPane;
    final DirItemBase dirItem;
    ArrayList<FileItemBase> items;
    final boolean update;
    boolean closed = false;

    public BigFilesWindow(Window window, DirItemBase it, boolean update) {
        super(window, (count == Integer.MAX_VALUE ? "" : count + "个") + "大文件");
        if (this instanceof DeepFilesWindow) {
            setTitle((count == Integer.MAX_VALUE ? "" : count + "个") + "深文件");
        }
        setSize(400, 800);
        this.update = update;
        dirItem = it;
        add(scrollPane = new JScrollPane());
        scrollPane.add(itemList = new JList<>());
        scrollPane.setViewportView(itemList);
        itemList.addListSelectionListener(this);

        update();
        if (update) new UpdateThread().start();
    }

    void update() {
        PriorityQueue<FileItemBase> bigFiles = this instanceof DeepFilesWindow
                ? BigFiles.getDeepFiles(dirItem, count) : BigFiles.getBigFiles(dirItem, count);
        FileItemBase[] itemArray = new FileItemBase[bigFiles.size()];
        for (int i = itemArray.length - 1; i >= 0; i--) {
            itemArray[i] = bigFiles.poll();
        }
        items = new ArrayList<>(Arrays.asList(itemArray));
        itemList.setListData(toStringVector(items, true));
    }

    @Override
    public void valueChanged(ListSelectionEvent e) {
        int index = itemList.getSelectedIndex();
        if (index >= 0 && index < items.size()) {
            DirItemBase item = items.get(index).getParent();
            FileItemBase fItem = items.get(index);
            if (item != null) {
                JDialog window;
                if (false && item instanceof DirItem)
                    window = new DetailsWindow(this, (DirItem) Utils.getRealParent(item), update, (DirItem) item);
                else
                    window = new DetailsWindow2(this, Utils.getRealParent(item), update, fItem);
                window.removeWindowListener((WindowListener) window);
                window.setDefaultCloseOperation(DISPOSE_ON_CLOSE);
                window.setLocation(getLocation());
                window.show();
            }
        }
        itemList.removeSelectionInterval(index, index);
    }

    class UpdateThread extends Thread {
        @Override
        public void run() {

            while (!closed) {
                try {
                    Thread.sleep(256);
                } catch (Exception e) {
                    e.printStackTrace();
                    return;
                }
                if (!closed) update();
            }
        }
    }

    public static class DeepFilesWindow extends BigFilesWindow {

        public DeepFilesWindow(Window window, DirItemBase it, boolean update) {
            super(window, it, update);
        }
    }
}
