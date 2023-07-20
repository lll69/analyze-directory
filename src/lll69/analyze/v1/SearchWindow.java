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
import java.awt.event.*;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.PriorityQueue;

import javax.swing.*;
import javax.swing.event.ListSelectionEvent;
import javax.swing.event.ListSelectionListener;

import lll69.analyze.v1.view.DirItemBase;
import lll69.analyze.v1.view.FileItemBase;

public class SearchWindow extends JDialog implements ListSelectionListener, WindowListener {
    public static final String EXPLORER = "c:\\windows\\explorer.exe";
    public static final String NAUTILUS = "/usr/bin/nautilus";
    final JList<String> itemList;
    final JScrollPane scrollPane;
    final JPanel configPanel;
    final JPanel panel;
    final JPanel searchPanel;
    final DirItemBase dirItem;
    final JComboBox<String> typeBox;
    final JTextField searchArea;
    ArrayList<FileItemBase> items;
    String key = "";
    boolean update = false;
    boolean closed = false;
    boolean showDir = true, showFile = true;
    char split;

    public SearchWindow(Window window, DirItemBase it, boolean update) {
        this(window, it);
        this.update = update;
        if (update) new UpdateThread().start();
    }

    public SearchWindow(Window window, DirItemBase it) {
        super(window, "搜索", ModalityType.APPLICATION_MODAL);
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
        panel.add(searchPanel = new JPanel(new BorderLayout()), BorderLayout.NORTH);
        searchPanel.add(searchArea = new JTextField());
        searchArea.setToolTipText("输入搜索词");
        searchArea.addActionListener((arg) -> {
            key = searchArea.getText();
            update();
        });
        JButton searchButton = new JButton("搜索");
        searchButton.addActionListener((arg) -> {
            key = searchArea.getText();
            update();
        });
        searchPanel.add(searchButton, BorderLayout.EAST);
        panel.add(scrollPane = new JScrollPane());
        scrollPane.add(itemList = new JList<>());
        scrollPane.setViewportView(itemList);
        update();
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
        addWindowListener(this);
    }

    @Override
    public void valueChanged(ListSelectionEvent arg0) {
        int index = itemList.getSelectedIndex();
        if (index >= 0 && index < items.size()) {
            FileItemBase item = items.get(index);
            if (false && !(item instanceof DirItemBase)) {
                item = item.getParent();
            }
            if (item != null) {
                if (item instanceof DirItem && dirItem instanceof DirItem) {
                    DetailsWindow window = new DetailsWindow(this, (DirItem) dirItem, update, (DirItem) item);
                    window.setLocation(getLocation());
                    window.removeWindowListener(window);
                    window.setDefaultCloseOperation(DISPOSE_ON_CLOSE);
                    window.show();
                } else {
                    DetailsWindow2 window = new DetailsWindow2(this, dirItem, update, item);
                    window.showFile = showFile;
                    window.showDir = showDir;
                    window.setLocation(getLocation());
                    window.removeWindowListener(window);
                    window.setDefaultCloseOperation(DISPOSE_ON_CLOSE);
                    window.show();
                }
            }
        }
        itemList.removeSelectionInterval(index, index);
    }

    @Override
    public void windowClosing(WindowEvent e) {
        dispose();
    }

    void update() {
        BigFiles.SearchResult result = "".equals(key) ? new BigFiles.SearchResult(null, null, new PriorityQueue<>())
                : BigFiles.search(dirItem, key, Integer.MAX_VALUE);
        PriorityQueue<FileItemBase> queue = result.allResults;
        int i = queue.size() - 1;
        FileItemBase[] itemArray = new FileItemBase[queue.size()];
        for (; !queue.isEmpty(); i--) {
            itemArray[i] = queue.poll();
        }
        ArrayList<FileItemBase> temp = new ArrayList<>(Arrays.asList(itemArray));
        items = new ArrayList<>(temp.size());
        i = 0;
        for (FileItemBase item : temp) {
            if (!"".equals(key)) {
                if (item instanceof DirItemBase) {
                    if (showDir) {
                        items.add(item);
                        i++;
                    }
                } else {
                    if (showFile) {
                        items.add(item);
                        i++;
                    }
                }
            }
        }
        setTitle("搜索到" + i + "个结果");
        itemList.setListData(DetailsWindow.toStringVector(items, true, String.valueOf(split)));
    }

    @Override
    public void show() {
        typeBox.setSelectedIndex(3 - (showDir ? 2 : 0) - (showFile ? 1 : 0));
        super.show();
    }

    @Override
    public void windowOpened(WindowEvent e) {
        searchArea.requestFocus();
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
