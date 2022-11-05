/*
 * Copyright 2022 lll69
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

import java.awt.*;
import java.awt.event.WindowEvent;
import java.awt.event.WindowListener;
import java.io.File;
import java.util.ArrayList;
import java.util.Collections;
import java.util.Comparator;
import java.util.Vector;

import javax.swing.*;
import javax.swing.event.ListSelectionEvent;
import javax.swing.event.ListSelectionListener;

import lll69.analyze.view.FileItemBase;

import static lll69.analyze.Utils.formatSize;

public class DetailsWindow extends JDialog implements ListSelectionListener, WindowListener {
    public static final String EXPLORER = "c:\\windows\\explorer.exe";
    public static final String NAUTILUS = "/usr/bin/nautilus";
    final JList<String> itemList;
    final JScrollPane scrollPane;
    final JPanel panel;
    final DirItem dirItem;
    ArrayList<FileItem> items;
    boolean update = false;
    boolean closed = false;
    DirItem openItem;

    public DetailsWindow(Window window, DirItem it, boolean update, DirItem openItem) {
        this(window, it, update);
        this.openItem = openItem;
    }

    public DetailsWindow(Window window, DirItem it, boolean update) {
        this(window, it);
        this.update = update;
        if (update) new UpdateThread().start();
    }

    public DetailsWindow(Window window, DirItem it) {
        super(window, it.file.getName() + " 大小:" + formatSize(it.getSize(), 3), ModalityType.APPLICATION_MODAL);
        setDefaultCloseOperation(DO_NOTHING_ON_CLOSE);
        setSize(400, 800);
        dirItem = it;
        add(panel = new JPanel());
        panel.setLayout(new BorderLayout());
        JTextArea pathArea = new JTextArea(it.path + (it.path.endsWith(FileItem.SEPARATOR) ? "" : FileItem.SEPARATOR));
        pathArea.setEditable(false);
        pathArea.setLineWrap(true);
        panel.add(pathArea, BorderLayout.NORTH);
        panel.add(scrollPane = new JScrollPane());
        scrollPane.add(itemList = new JList<>());
        scrollPane.setViewportView(itemList);
        update();
        itemList.addListSelectionListener(this);
        addWindowListener(this);
    }

    public static Vector<String> toStringVector(ArrayList<? extends FileItemBase> items, boolean showLevel, String split) {
        Vector<String> vector = new Vector<>(items.size());
        for (FileItemBase item : items.toArray(new FileItemBase[0])) {
            vector.add(item.getName() + (item.isFile() ? "" : split) + "    " + formatSize(item.getSize(), 3)
                    + (showLevel ? "    " + item.getLevel() + "层" : ""));
        }
        return vector;
    }

    public static Vector<String> toStringVector(ArrayList<? extends FileItemBase> items, boolean showLevel) {
        return toStringVector(items, showLevel, FileItem.SEPARATOR);
    }

    public static Vector<String> toStringVector(ArrayList<? extends FileItemBase> items) {
        return toStringVector(items, false);
    }

    @Override
    public void valueChanged(ListSelectionEvent e) {
        int index = itemList.getSelectedIndex();
        if (index >= 0 && index < items.size()) {
            FileItem item = items.get(index);
            if (item instanceof DirItem) {
                DetailsWindow window = new DetailsWindow(this, (DirItem) item, update);
                window.setLocation(getLocation());
                window.show();
            } else {
                new Thread() {
                    @Override
                    public void run() {
                        try {
                            if ("\\".equals(FileItem.SEPARATOR) && new File(EXPLORER).exists()) {
                                Runtime.getRuntime().exec(new String[]{EXPLORER, "/select,", item.file.getPath()});
                            } else if ("/".equals(FileItem.SEPARATOR) && new File(NAUTILUS).exists()) {
                                Runtime.getRuntime().exec(new String[]{NAUTILUS, "--select", item.file.getPath()});
                            } else {
                                Desktop.getDesktop().open(item.file.getParentFile());
                            }
                        } catch (Throwable t) {
                            t.printStackTrace();
                        }
                    }
                }.start();
            }
        }
        itemList.removeSelectionInterval(index, index);
    }

    @Override
    public void windowClosing(WindowEvent e) {
        if (dirItem.level == 0) {
            if (JOptionPane.showConfirmDialog(this, "确定退出？",
                    UIManager.getString("OptionPane.titleText"), JOptionPane.YES_NO_OPTION) == JOptionPane.YES_OPTION) {
                dispose();
                closed = true;
            }
        } else {
            dispose();
            closed = true;
        }
    }

    void update() {
        items = new ArrayList<>(dirItem.fileItems);
        Collections.sort(items, Collections.reverseOrder(new Comparator<FileItem>() {
            @Override
            public int compare(FileItem o1, FileItem o2) {
                return Long.compare(o1.getSize(), o2.getSize());
            }
        }));
        itemList.setListData(toStringVector(items));
        setTitle(dirItem.file.getName() + " 大小:" + formatSize(dirItem.getSize(), 3));
    }

    @Override
    public void show() {
        new Thread() {
            @Override
            public void run() {
                try {
                    Thread.sleep(64);
                } catch (InterruptedException e) {
                    e.printStackTrace();
                }
                if (openItem != null) {
                    DirItem item = openItem;
                    while (item != null && item.parent != DetailsWindow.this.dirItem) {
                        item = item.parent;
                    }
                    if (item != null) {
                        DetailsWindow window = new DetailsWindow(DetailsWindow.this, item, update, openItem);
                        window.setLocation(getLocation());
                        window.show();
                    }
                }
                openItem = null;
            }
        }.start();
        super.show();
    }

    @Override
    public void windowOpened(WindowEvent e) {

    }

    @Override
    public void windowClosed(WindowEvent e) {

    }

    @Override
    public void windowIconified(WindowEvent e) {

    }

    @Override
    public void windowDeiconified(WindowEvent e) {

    }

    @Override
    public void windowActivated(WindowEvent e) {

    }

    @Override
    public void windowDeactivated(WindowEvent e) {

    }

    class UpdateThread extends Thread {
        @Override
        public void run() {

            while (!closed) {
                try {
                    Thread.sleep(256);
                } catch (Exception e2) {
                    e2.printStackTrace();
                    return;
                }
                if (!closed) update();
            }
        }
    }
}
