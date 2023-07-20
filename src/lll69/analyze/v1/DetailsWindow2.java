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

package lll69.analyze.v1;

import java.awt.*;
import java.awt.datatransfer.StringSelection;
import java.awt.event.*;
import java.io.File;
import java.util.ArrayList;
import java.util.Collections;
import java.util.Comparator;
import java.util.Vector;

import javax.swing.*;
import javax.swing.event.ListSelectionEvent;
import javax.swing.event.ListSelectionListener;

import lll69.analyze.v1.view.DirItemBase;
import lll69.analyze.v1.view.FileItemBase;

import static lll69.analyze.v1.Utils.formatSize;

public class DetailsWindow2 extends JDialog implements ListSelectionListener, WindowListener {
    public static final String EXPLORER = DetailsWindow.EXPLORER;
    public static final String NAUTILUS = DetailsWindow.NAUTILUS;
    final JList<String> itemList;
    final JScrollPane scrollPane;
    final JPanel configPanel;
    final JPanel panel;
    final DirItemBase dirItem;
    final JComboBox<String> typeBox;
    final JTextArea pathArea;
    ArrayList<FileItemBase> items;
    Vector<String> itemsVector;
    boolean update = false;
    boolean closed = false;
    boolean showDir = true, showFile = true;
    FileItemBase openItem;
    char split;

    public DetailsWindow2(Window window, DirItemBase it, boolean update, FileItemBase openItem) {
        this(window, it, update);
        this.openItem = openItem;
    }

    public DetailsWindow2(Window window, DirItemBase it, boolean update) {
        this(window, it);
        this.update = update;
        if (update) new UpdateThread().start();
    }

    public DetailsWindow2(Window window, DirItemBase it) {
        super(window, it.getName() + " 大小:" + formatSize(it.getSize(), 3), ModalityType.APPLICATION_MODAL);
        setDefaultCloseOperation(DO_NOTHING_ON_CLOSE);
        setSize(400, 800);
        dirItem = it;
        split = it.getPath().contains("/") ? '/' : '\\';
        add(configPanel = new JPanel(), BorderLayout.NORTH);
        configPanel.setLayout(new BorderLayout());
        configPanel.add(new JLabel("过滤："), BorderLayout.WEST);
        configPanel.add(typeBox = new JComboBox<>(new String[]{"全部", "文件夹", "文件"}));
        typeBox.addActionListener(new ActionListener() {
            @Override
            public void actionPerformed(ActionEvent e) {
                switch (typeBox.getSelectedIndex()) {
                    case 0:
                        showDir = showFile = true;
                        break;
                    case 1:
                        showDir = true;
                        showFile = false;
                        break;
                    case 2:
                        showDir = false;
                        showFile = true;
                        break;
                    case 3:
                        showDir = showFile = false;
                        break;
                }
                update();
            }
        });
        add(panel = new JPanel());
        panel.setLayout(new BorderLayout());
        pathArea = new JTextArea(it.getPath() + (it.getPath().endsWith(String.valueOf(split)) ? "" : split));
        pathArea.setEditable(false);
        pathArea.setLineWrap(true);
        pathArea.addMouseListener(new MouseAdapter() {
            @Override
            public void mouseClicked(MouseEvent e) {
                if (e.getClickCount() == 2)
                    new OpenFileThread(split, dirItem).start();
            }
        });
        panel.add(pathArea, BorderLayout.NORTH);
        panel.add(scrollPane = new JScrollPane());
        scrollPane.add(itemList = new JList<>());
        scrollPane.setViewportView(itemList);
        update();
        //itemList.addListSelectionListener(this);

        itemList.addMouseListener(new MouseAdapter() {
            @Override
            public void mouseClicked(MouseEvent e) {
                if (e.getClickCount() == 2) valueChanged(null);
            }
        });
        itemList.addKeyListener(new KeyAdapter() {
            @Override
            public void keyPressed(KeyEvent e) {
                if (e.getKeyCode() == KeyEvent.VK_ENTER) valueChanged(null);
            }
        });
        JPopupMenu menu = new JPopupMenu();
        menu.add("复制路径").addActionListener(e -> {
            if (String.valueOf(split).equals(FileItem.SEPARATOR)) {
                int i = itemList.getSelectedIndex();
                if (i != -1)
                    Toolkit.getDefaultToolkit().getSystemClipboard().setContents(new StringSelection(items.get(i).getPath()), null);
                else
                    Toolkit.getDefaultToolkit().getSystemClipboard().setContents(new StringSelection(dirItem.getPath()), null);
            }
        });
        menu.add("打开文件").addActionListener(e -> new Thread(() -> {
            if (String.valueOf(split).equals(FileItem.SEPARATOR)) try {
                int i = itemList.getSelectedIndex();
                if (i != -1)
                    Desktop.getDesktop().open(new File(items.get(i).getPath()));
            } catch (Throwable t) {
                JOptionPane.showMessageDialog(this, t.toString(), "错误", JOptionPane.ERROR_MESSAGE);
            }
        }).start());
        itemList.setComponentPopupMenu(menu);
        addWindowListener(this);
    }

    @Override
    public void valueChanged(ListSelectionEvent e) {
        int index = itemList.getSelectedIndex();
        if (index >= 0 && index < items.size()) {
            FileItemBase item = items.get(index);
            if (item instanceof DirItemBase) {
                DetailsWindow2 window = new DetailsWindow2(this, (DirItemBase) item, update);
                window.showFile = showFile;
                window.showDir = showDir;
                window.setLocation(getLocation());
                window.show();
            } else {
                new OpenFileThread(split, item).start();
            }
        }
        //itemList.removeSelectionInterval(index, index);
    }

    @Override
    public void windowClosing(WindowEvent e) {
        if (dirItem.getLevel() == 0) {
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
        ArrayList<FileItemBase> temp = new ArrayList<>(dirItem.getFileItems());
        if (showDir && showFile) {
            items = temp;
        } else {
            items = new ArrayList<>(dirItem.getFileItems().size());
            for (FileItemBase item : temp) {
                if (item instanceof DirItemBase) {
                    if (showDir) {
                        items.add(item);
                    }
                } else {
                    if (showFile) {
                        items.add(item);
                    }
                }
            }
        }
        Collections.sort(items, Collections.reverseOrder(new Comparator<FileItemBase>() {
            @Override
            public int compare(FileItemBase o1, FileItemBase o2) {
                return Long.compare(o1.getSize(), o2.getSize());
            }
        }));
        itemList.setListData(itemsVector = DetailsWindow.toStringVector(items, false, String.valueOf(split)));
        setTitle(dirItem.getName() + String.format(" 大小:%s,文件数:%d,文件夹数:%d", Utils.formatSize(dirItem.getSize(), 3),
                dirItem.getCount(), dirItem.getDirCount() - 1));
    }

    @Override
    public void show() {
        typeBox.setSelectedIndex(3 - (showDir ? 2 : 0) - (showFile ? 1 : 0));
        new Thread() {
            @Override
            public void run() {
                try {
                    Thread.sleep(64);
                } catch (InterruptedException e) {
                    e.printStackTrace();
                }
                if (openItem != null) {
                    FileItemBase item = openItem;
                    while (item != null && item.getParent() != DetailsWindow2.this.dirItem) {
                        item = item.getParent();
                    }
                    if (item instanceof DirItemBase) {
                        DetailsWindow2 window = new DetailsWindow2(DetailsWindow2.this, (DirItemBase) item, update, openItem);
                        window.showFile = showFile;
                        window.showDir = showDir;
                        window.setLocation(getLocation());
                        window.show();
                    } else if (item != null) {
                        itemList.setSelectedValue(itemList.getModel().getElementAt(items.indexOf(item)), true);
                    }
                }
                openItem = null;
            }
        }.start();
        super.show();
    }

    @Override
    public void windowOpened(WindowEvent e) {
        pathArea.requestFocus();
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
