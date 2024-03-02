package lll69.analyze.v2;

import com.google.gson.Gson;

import java.awt.*;
import java.awt.datatransfer.DataFlavor;
import java.awt.datatransfer.StringSelection;
import java.awt.dnd.DnDConstants;
import java.awt.dnd.DropTarget;
import java.awt.dnd.DropTargetDropEvent;
import java.awt.event.*;
import java.io.*;
import java.nio.charset.StandardCharsets;
import java.util.List;
import java.util.*;

import javax.swing.*;
import javax.swing.event.PopupMenuEvent;
import javax.swing.event.PopupMenuListener;
import javax.swing.event.TableModelEvent;
import javax.swing.filechooser.FileFilter;
import javax.swing.filechooser.FileNameExtensionFilter;
import javax.swing.plaf.metal.MetalLookAndFeel;
import javax.swing.table.AbstractTableModel;
import javax.swing.table.TableColumn;
import javax.swing.table.TableRowSorter;

import lll69.analyze.v1.AnalyzeWindow;
import lll69.analyze.v1.SettingsWindow;
import lll69.analyze.v1.view.LoadWindow;

import static lll69.analyze.v1.Utils.VERSION;
import static lll69.analyze.v2.FileItemGson.*;
import static lll69.analyze.v2.Utils2.MAX_JSON_VERSION;

public class AnalyzeFrame extends JFrame {
    public static final String BROWSE_FILE = "浏览文件";
    public static final String CURRENT_DIR = ".";
    private static final char[] CURRENT_DIR_CH = CURRENT_DIR.toCharArray();
    public static final String UP_DIR = "..";
    private static final char[] UP_DIR_CH = UP_DIR.toCharArray();
    public static int BIG_FILES_COUNT = 2048;
    public static int DEEP_FILES_COUNT = 2048;
    public static boolean USE_NEW_LOADER = true;
    public static boolean USE_NEW_WRITER = true;

    public static final String[] columnNames = new String[]{"类型", "名称", "大小", "深度"};
    public static final FileItem[] EMPTY_FILE_ITEM = new FileItem[0];
    public static final Comparator<FileItem> COMPARATOR = ((o1, o2) -> Long.compare(o1.size, o2.size));

    final JMenuBar menuBar;
    final JMenuItem analyzeItem, pauseItem, cancelItem, exportItem, loadItem;
    final JTabbedPane mainTab;
    final JTextField filesPath, searchField;
    final JButton searchButton;
    final JTable filesTable, bigFilesTable, deepFilesTable, searchTable;
    final TableModelEvent filesEvent, bigFilesEvent, deepFilesEvent, searchEvent;
    final JPanel bottomPanel;
    final JLabel progressLabel;
    final JProgressBar progress;

    AnalyzeThread thread;

    FileItem showDir;
    final TableModel filesModel, bigFilesModel, deepFilesModel, searchModel;
    final Sorter tableSorter, bigFilesSorter, deepFilesSorter, searchSorter;
    volatile boolean disposed = false;
    boolean finished = false;
    String searchKey;

    public AnalyzeFrame() {
        super("分析文件夹");
        setSize(768, 512);
        setLocationRelativeTo(null);
        setDefaultCloseOperation(DISPOSE_ON_CLOSE);
        {
            menuBar = new JMenuBar();
            setJMenuBar(menuBar);
            JMenu menu = new JMenu("分析(A)");
            menu.setMnemonic(KeyEvent.VK_A);
            JMenuItem item;
            menuBar.add(menu);
            analyzeItem = new JMenuItem("开始分析文件夹");
            menu.add(analyzeItem);
            analyzeItem.addActionListener(e -> {
                String path = JOptionPane.showInputDialog(this, "输入文件夹路径:", getTitle(), JOptionPane.QUESTION_MESSAGE);
                if (path == null) return;
                if (path.isEmpty()) {
                    JOptionPane.showMessageDialog(this, "请输入路径!", getTitle(), JOptionPane.ERROR_MESSAGE);
                    return;
                }
                File file = new File(path);
                if (!file.isDirectory()) {
                    JOptionPane.showMessageDialog(this, "文件夹不存在!", getTitle(), JOptionPane.ERROR_MESSAGE);
                    return;
                }
                analyze(file);
            });
            pauseItem = new JMenuItem("暂停/继续");
            pauseItem.setVisible(false);
            pauseItem.addActionListener(evt -> pauseOrResume());
            menu.add(pauseItem);
            cancelItem = new JMenuItem("取消");
            cancelItem.setVisible(false);
            cancelItem.addActionListener(evt -> cancel());
            menu.add(cancelItem);
            exportItem = new JMenuItem("导出 JSON 文件");
            exportItem.setVisible(false);
            exportItem.addActionListener(evt -> saveJson());
            menu.add(exportItem);
            loadItem = new JMenuItem("加载 JSON 文件");
            loadItem.addActionListener(evt -> loadJson(null));
            setDropTarget(new DropTarget() {
                @Override
                public synchronized void drop(DropTargetDropEvent e) {
                    try {
                        e.acceptDrop(DnDConstants.ACTION_COPY);
                        List<File> files = (List<File>) e.getTransferable().getTransferData(DataFlavor.javaFileListFlavor);
                        if (files.size() == 1) {
                            File file = files.get(0);
                            if (file.exists()) {
                                if (file.isDirectory()) {
                                    if (JOptionPane.showConfirmDialog(AnalyzeFrame.this, "是否分析文件夹: " + file,
                                            getTitle(), JOptionPane.YES_NO_OPTION) == JOptionPane.YES_OPTION)
                                        analyze(file);
                                } else {
                                    if (JOptionPane.showConfirmDialog(AnalyzeFrame.this, "是否加载JSON: " + file,
                                            getTitle(), JOptionPane.YES_NO_OPTION) == JOptionPane.YES_OPTION)
                                        loadJson(file.getPath());
                                }
                            }
                        }
                    } catch (Throwable ex) {
                        ex.printStackTrace();
                        JOptionPane.showMessageDialog(AnalyzeFrame.this, "拖动错误: " + ex, getTitle(), JOptionPane.ERROR_MESSAGE);
                    }
                }
            });
            menu.add(loadItem);
            menu = new JMenu("工具(T)");
            menu.setMnemonic(KeyEvent.VK_T);
            menuBar.add(menu);
            item = new JMenuItem("旧版分析界面");
            item.addActionListener(e -> {
                AnalyzeWindow window = new AnalyzeWindow();
                window.setDefaultCloseOperation(DISPOSE_ON_CLOSE);
                window.removeWindowListener(window);
                window.setVisible(true);
            });
            menu.add(item);
            item = new JMenuItem("设置");
            item.addActionListener(e -> {
                new SettingsWindow(this).setVisible(true);
                SwingUtilities.updateComponentTreeUI(this);
            });
            menu.add(item);
            item = new JMenuItem("清除缓存");
            item.addActionListener(e -> StringCache.clear());
            menu.add(item);
            menu.add(new JPopupMenu.Separator());
            item = new JMenuItem("System.gc");
            item.addActionListener(e -> System.gc());
            menu.add(item);
            item = new JMenuItem("System.runFinalization");
            item.addActionListener(e -> System.runFinalization());
            menu.add(item);
        } // menu
        {
            add(mainTab = new JTabbedPane(), BorderLayout.CENTER);
            mainTab.addChangeListener(e -> update());
            JPanel panel = new JPanel(new BorderLayout());
            filesModel = new TableModel();
            filesEvent = new TableModelEvent(filesModel);
            tableSorter = new Sorter(filesModel);
            tableSorter.setSortKeys(Collections.singletonList(new RowSorter.SortKey(2, SortOrder.DESCENDING)));
            filesTable = new JTable(filesModel);
            filesTable.setAutoResizeMode(JTable.AUTO_RESIZE_OFF);
            filesTable.setRowSorter(tableSorter);
            filesTable.setShowGrid(false);
            panel.add(new JScrollPane(filesTable));
            addMouseAndKeyListener(filesTable, this::onTableClick);
            panel.add(filesPath = new JTextField(), BorderLayout.NORTH);
            filesPath.setEditable(false);
            mainTab.addTab("文件列表", panel);
            generateCopyPathMenu(filesTable, filesTable, filesModel);

            bigFilesModel = new TableModel();
            bigFilesEvent = new TableModelEvent(bigFilesModel);
            bigFilesSorter = new Sorter(bigFilesModel);
            bigFilesSorter.setSortKeys(Collections.singletonList(new RowSorter.SortKey(2, SortOrder.DESCENDING)));
            bigFilesTable = new JTable(bigFilesModel);
            TableColumn column = bigFilesTable.getColumnModel().getColumn(0);
            column.setMinWidth(0);
            column.setWidth(0);
            column.setMaxWidth(0);
            column.setResizable(false);
            bigFilesTable.setAutoResizeMode(JTable.AUTO_RESIZE_OFF);
            bigFilesTable.setRowSorter(bigFilesSorter);
            bigFilesTable.setShowGrid(false);
            mainTab.addTab("大文件", new JScrollPane(bigFilesTable));
            addMouseAndKeyListener(bigFilesTable, () -> onTableClick(bigFilesTable, bigFilesModel, bigFilesSorter));
            generateCopyPathMenu(bigFilesTable, bigFilesTable, bigFilesModel);

            deepFilesModel = new TableModel();
            deepFilesEvent = new TableModelEvent(deepFilesModel);
            deepFilesSorter = new Sorter(deepFilesModel);
            deepFilesSorter.setSortKeys(Collections.singletonList(new RowSorter.SortKey(3, SortOrder.DESCENDING)));
            deepFilesTable = new JTable(deepFilesModel);
            deepFilesTable.setAutoResizeMode(JTable.AUTO_RESIZE_OFF);
            deepFilesTable.setRowSorter(deepFilesSorter);
            deepFilesTable.setShowGrid(false);
            mainTab.addTab("深文件", new JScrollPane(deepFilesTable));
            addMouseAndKeyListener(deepFilesTable, () -> onTableClick(deepFilesTable, deepFilesModel, deepFilesSorter));
            generateCopyPathMenu(deepFilesTable, deepFilesTable, deepFilesModel);

            panel = new JPanel(new BorderLayout());
            searchModel = new TableModel();
            searchEvent = new TableModelEvent(searchModel);
            searchSorter = new Sorter(searchModel);
            searchTable = new JTable(searchModel);
            searchTable.setAutoResizeMode(JTable.AUTO_RESIZE_OFF);
            searchTable.setRowSorter(searchSorter);
            searchTable.setShowGrid(false);
            panel.add(new JScrollPane(searchTable));
            mainTab.addTab("文件搜索", panel);
            panel.add(panel = new JPanel(new BorderLayout()), BorderLayout.NORTH);
            panel.add(searchField = new JTextField());
            panel.add(searchButton = new JButton("搜索"), BorderLayout.EAST);
            searchButton.addActionListener(e -> search());
            searchField.addActionListener(e -> search());
            addMouseAndKeyListener(searchTable, () -> onTableClick(searchTable, searchModel, searchSorter));
            generateCopyPathMenu(searchTable, searchTable, searchModel);

            //mainTab.setSelectedIndex(3);
        } // mainPanel
        {
            add(bottomPanel = new JPanel(), BorderLayout.SOUTH);
            bottomPanel.setLayout(new BorderLayout());
            bottomPanel.add(progressLabel = new JLabel(), BorderLayout.NORTH);
            progressLabel.setText(String.format("当前版本: %s, 请拖入文件夹开始分析", VERSION));
            bottomPanel.add(progress = new JProgressBar());
        } // bottomPanel

        addWindowListener(new WindowAdapter() {
            @Override
            public void windowClosed(WindowEvent e) {
                disposed = true;
                cancel();
            }
        });

        Runnable updateProgress = this::updateProgress;
        new Thread(() -> {
            while (!disposed) {
                SwingUtilities.invokeLater(updateProgress);
                try {
                    Thread.sleep(250);
                } catch (InterruptedException e) {
                    return;
                }
            }
        }).start();
    }

    void generateCopyPathMenu(JComponent component, JTable table, TableModel model) {
        JPopupMenu pm = new JPopupMenu();
        component.setComponentPopupMenu(pm);
        JMenuItem item = pm.add("复制完整路径");
        pm.addPopupMenuListener(new PopupMenuListener() {
            @Override
            public void popupMenuWillBecomeVisible(PopupMenuEvent e) {
                item.setEnabled(table.getSelectedRow() != -1);
            }

            @Override
            public void popupMenuWillBecomeInvisible(PopupMenuEvent e) {

            }

            @Override
            public void popupMenuCanceled(PopupMenuEvent e) {

            }
        });
        item.addActionListener(new ActionListener() {
            @Override
            public void actionPerformed(ActionEvent e) {
                int row = table.getSelectedRow();
                if (row == -1) return;
                row = table.getRowSorter().convertRowIndexToModel(row);
                if (row == -1) return;
                FileItem item = model.child.get(row);
                Toolkit.getDefaultToolkit().getSystemClipboard().setContents(new StringSelection(Utils2.getPath(thread, item, false)), null);
            }
        });
    }

    void saveJson() {
        String path = new File(thread.file, System.currentTimeMillis() + ".json").getPath();
        path = JOptionPane.showInputDialog(this, "输入保存路径:", path);
        if (path == null) return;
        if (path.isEmpty()) {
            JOptionPane.showMessageDialog(this, "请输入路径!", getTitle(), JOptionPane.ERROR_MESSAGE);
            return;
        }
        File file = new File(path);
        if (file.exists()) {
            JOptionPane.showMessageDialog(this, "文件已存在!", getTitle(), JOptionPane.ERROR_MESSAGE);
            return;
        }
        if (USE_NEW_WRITER) {
            saveJsonNew(file);
        } else {
            ProgressDialog d = new ProgressDialog(this, false, (int) file.length());
            new Thread(d::show).start();
            new Thread(() -> {
                try {
                    FileOutputStream fo = new FileOutputStream(file);
                    //OutputStreamWithProgress ot = new OutputStreamWithProgress(fo);
                    //d.stream = ot;
                    BufferedOutputStream bo = new BufferedOutputStream(fo);
                    OutputStreamWriter ow = new OutputStreamWriter(bo, StandardCharsets.UTF_8);
                    GsonData20 data = new GsonData20(Utils2.VERSION);
                    data.path = thread.file;
                    FileItem[] items = thread.items.toArray(EMPTY_FILE_ITEM);
                    data.data = new ArrayList<>(items.length);
                    for (FileItem fi : items) {
                        FileItemGson out = new FileItemGson();
                        copyFrom(out, fi);
                        data.data.add(out);
                    }
                    new Gson().toJson(data, GsonData20.class, ow);
                    ow.flush();
                    bo.flush();
                    ow.close();
                    bo.close();
                } catch (Throwable e) {
                    e.printStackTrace();
                    JOptionPane.showMessageDialog(this, "保存错误: " + e, getTitle(), JOptionPane.ERROR_MESSAGE);
                }
                d.dispose();
            }).start();
        }
    }

    void saveJsonNew(File file) {
        ProgressDialog d = new ProgressDialog(this, false, (int) file.length());
        new Thread(d::show).start();
        new Thread(() -> {
            try {
                FileOutputStream fo = new FileOutputStream(file);
                //OutputStreamWithProgress ot = new OutputStreamWithProgress(fo);
                //d.stream = ot;
                BufferedOutputStream bo = new BufferedOutputStream(fo);
                OutputStreamWriter ow = new OutputStreamWriter(bo, StandardCharsets.UTF_8);
                SaveJson20 writer = new SaveJson20(Utils2.VERSION);
                writer.path = thread.file;
                writer.items = thread.items;
                writer.write(ow);
                bo.flush();
                ow.close();
                bo.close();
                fo.close();
            } catch (Throwable e) {
                e.printStackTrace();
                JOptionPane.showMessageDialog(this, "保存错误: " + e, getTitle(), JOptionPane.ERROR_MESSAGE);
            }
            d.dispose();
        }).start();
    }

    void loadJson(String path) {
        File file;
        if (path == null) {
            path = JOptionPane.showInputDialog(this, "输入打开路径", BROWSE_FILE);
            if (path == null) return;
            if (path.isEmpty()) {
                JOptionPane.showMessageDialog(this, "请输入路径!", getTitle(), JOptionPane.ERROR_MESSAGE);
                return;
            }
            if (BROWSE_FILE.equals(path)) {
                LookAndFeel laf = UIManager.getLookAndFeel();
                if (Utils2.changeTheme) {
                    setLookAndFeel(new MetalLookAndFeel());
                }
                JFileChooser chooser = new JFileChooser();
                FileFilter filter = new FileNameExtensionFilter("JSON", "json");
                chooser.addChoosableFileFilter(filter);
                chooser.setFileFilter(filter);
                int result = chooser.showOpenDialog(this);
                if (Utils2.changeTheme) {
                    setLookAndFeel(laf);
                }
                if (result == JFileChooser.APPROVE_OPTION) {
                    file = chooser.getSelectedFile();
                    path = file.getPath();
                } else {
                    return;
                }
            } else {
                file = new File(path);
            }
        } else {
            file = new File(path);
        }
        if (!file.isFile() && path.length() >= 3 && path.startsWith("\"") && path.endsWith("\"")) {
            file = new File(path.substring(1, path.length() - 1));
        }
        if (!file.isFile()) {
            JOptionPane.showMessageDialog(this, "文件不存在!", getTitle(), JOptionPane.ERROR_MESSAGE);
            return;
        }
        if (USE_NEW_LOADER) {
            loadJsonNew(file);
        } else {
            File fl = file;
            ProgressDialog d = new ProgressDialog(this, true, (int) file.length());
            new Thread(d::show).start();
            new Thread(() -> {
                try {
                    FileInputStream fis = new FileInputStream(fl);
                    InputStreamWithProgress in = new InputStreamWithProgress(fis);
                    d.stream = in;
                    InputStreamReader ir = new InputStreamReader(in, StandardCharsets.UTF_8);
                    GsonData20 data = new Gson().fromJson(ir, GsonData20.class);
                    ir.close();
                    in.close();

                    if (data.version != null && data.version.startsWith("1.")) {
                        data.data = null;
                        System.gc();
                        new LoadWindow(this, fl);
                        return;
                    } else if (data.version == null || MAX_JSON_VERSION.compareTo(data.version) < 0) {
                        JOptionPane.showMessageDialog(this, "不支持打开" + data.version + "版本的JSON", getTitle(), JOptionPane.ERROR_MESSAGE);
                        return;
                    }
                    /*
                    analyzeItem.setEnabled(false);
                    loadItem.setVisible(false);*/
                    pauseItem.setVisible(false);
                    cancelItem.setVisible(false);
                    exportItem.setVisible(true);
                    thread = new AnalyzeThread();
                    finished = false;
                    thread.separator = data.separator.charAt(0);
                    thread.items = new ArrayList<>(data.data.size());
                    thread.file = data.path;
                    for (FileItemGson item : data.data) {
                        FileItem out = new FileItem();
                        copyTo(item, out);
                        clear(item);
                        thread.items.add(out);
                    }
                    data.data = null;
                    thread.finished = true;
                    if (!thread.items.isEmpty()) {
                        showDir = thread.items.get(0);
                        SwingUtilities.invokeLater(this::update);
                    }
                } catch (Throwable e) {
                    e.printStackTrace();
                    JOptionPane.showMessageDialog(this, "JSON错误: " + e, getTitle(), JOptionPane.ERROR_MESSAGE);
                }
                d.dispose();
            }).start();
        }
    }

    void loadJsonNew(File fl) {
        ProgressDialog d = new ProgressDialog(this, true, (int) fl.length());
        new Thread(d::show).start();
        new Thread(() -> {
            try {
                FileInputStream fis = new FileInputStream(fl);
                InputStreamWithProgress in = new InputStreamWithProgress(fis);
                d.stream = in;
                InputStreamReader ir = new InputStreamReader(in, StandardCharsets.UTF_8);
                ReadJson20 reader = new ReadJson20();
                int result = reader.read(ir);
                ir.close();
                in.close();

                if (result == ReadJson20.READ_VERSION_1) {
                    d.dispose();
                    new LoadWindow(this, fl);
                    return;
                } else if (result == ReadJson20.READ_UNSUPPORTED_VERSION) {
                    d.dispose();
                    JOptionPane.showMessageDialog(this, "不支持打开" + reader.version + "版本的JSON", getTitle(), JOptionPane.ERROR_MESSAGE);
                    return;
                }
                /*
                analyzeItem.setEnabled(false);
                loadItem.setVisible(false);*/
                pauseItem.setVisible(false);
                cancelItem.setVisible(false);
                exportItem.setVisible(true);
                thread = new AnalyzeThread();
                finished = false;
                thread.separator = reader.separator.charAt(0);
                thread.items = reader.items;
                thread.file = reader.path;
                thread.finished = true;
                if (!thread.items.isEmpty()) {
                    showDir = thread.items.get(0);
                    SwingUtilities.invokeLater(this::update);
                }
            } catch (Throwable e) {
                e.printStackTrace();
                JOptionPane.showMessageDialog(this, "JSON错误: " + e, getTitle(), JOptionPane.ERROR_MESSAGE);
            }
            d.dispose();
        }).start();
    }

    private void analyze(File file) {
        /*
        analyzeItem.setEnabled(false);
        loadItem.setVisible(false);*/
        exportItem.setVisible(true);
        thread = new AnalyzeThread();
        finished = false;
        thread.file = file.getPath();
        thread.start();
        pauseItem.setVisible(true);
        cancelItem.setVisible(true);
    }

    void updateProgress() {
        if (thread != null) {
            if (thread.finished || thread.cancelled) {
                progressLabel.setText("分析完成");
                if (!finished) {
                    finished = true;
                    update();
                }
            } else {
                progressLabel.setText(String.format("当前第%d层，%d/%d个文件 %s", thread.currentDepth, thread.cdCurrent,
                        thread.cdCount, thread.currentFile == null ? "" : thread.currentFile.toString()));
            }
            if (thread.cdCount > 0) {
                progress.setMaximum(thread.cdCount);
                progress.setValue(thread.cdCurrent);
            }
            if (showDir == null) {
                if (thread.items != null && !thread.items.isEmpty()) {
                    showDir = thread.items.get(0);
                    update();
                }
            } else if (!thread.finished && !thread.cancelled) {
                update();
            }

        }
    }

    void update() {
        if (thread != null) {
            switch (mainTab.getSelectedIndex()) {
                case 0:
                    updateTable();
                    break;
                case 1:
                    updateBigFiles();
                    break;
                case 2:
                    updateDeepFiles();
                    break;
                case 3:
                    updateSearchFiles();
                    break;
            }
        }
    }

    void updateTable() {
        if (showDir == null) return;
        int row = filesTable.getSelectedRow();
        String selectedItemName = null;
        if (row != -1) {
            row = tableSorter.convertRowIndexToModel(row);
            selectedItemName = StringCache.get(filesModel.child.get(row).name);
        }
        filesModel.separator = thread.separator;
        filesPath.setText(Utils2.getPath(thread, showDir, true));
        filesModel.child = new ArrayList<>();

        FileItem temp = new FileItem();
        FileItemGson.copy(temp, showDir);
        temp.name = CURRENT_DIR_CH;
        filesModel.child.add(temp);
        if (showDir.parent >= 0) {
            temp = new FileItem();
            FileItemGson.copy(temp, Utils2.getParent(thread, showDir));
            temp.name = UP_DIR_CH;
            filesModel.child.add(temp);
        }

        filesModel.child.addAll(Utils2.getAllChild(thread, showDir));
        filesTable.tableChanged(filesEvent);
        if (selectedItemName != null) {
            for (row = filesModel.child.size() - 1; row >= 0; row--) {
                if (selectedItemName.equals(StringCache.get(filesModel.child.get(row).name))) break;
            }
            if (row != -1) {
                row = tableSorter.convertRowIndexToView(row);
                filesTable.setRowSelectionInterval(row, row);
            }
        }
    }

    void updateBigFiles() {
        FileItem[] items = thread.items.toArray(EMPTY_FILE_ITEM);
        PriorityQueue<FileItem> queue = new PriorityQueue<>(BIG_FILES_COUNT + 1, COMPARATOR);
        for (FileItem item : items) {
            if ((item.flags & FileItem.TYPE_MASK) == FileItem.FILE) {
                queue.add(item);
                if (queue.size() > BIG_FILES_COUNT)
                    queue.poll();
            }
        }
        ArrayList<FileItem> itemList = new ArrayList<>(queue.size());
        while (!queue.isEmpty()) {
            itemList.add(queue.poll());
        }
        bigFilesModel.child = itemList;
        bigFilesModel.separator = thread.separator;
        bigFilesTable.tableChanged(bigFilesEvent);
    }

    void updateDeepFiles() {
        FileItem[] items = thread.items.toArray(EMPTY_FILE_ITEM);
        ArrayList<FileItem> itemList;
        if (items.length > DEEP_FILES_COUNT) {
            FileItem[] newItems = new FileItem[DEEP_FILES_COUNT];
            System.arraycopy(items, items.length - DEEP_FILES_COUNT, newItems, 0, DEEP_FILES_COUNT);
            itemList = new ArrayList<>(Arrays.asList(newItems));
        } else {
            itemList = new ArrayList<>(Arrays.asList(items));
        }
        deepFilesModel.child = itemList;
        deepFilesModel.separator = thread.separator;
        deepFilesTable.tableChanged(deepFilesEvent);
    }

    void updateSearchFiles() {
        if (thread == null) return;
        FileItem[] items = thread.items.toArray(EMPTY_FILE_ITEM);
        ArrayList<FileItem> itemList = new ArrayList<>(items.length);
        if (searchKey != null && !searchKey.isEmpty()) {
            for (FileItem item : items) {
                if (StringCache.getLow(item.name).contains(searchKey)) {
                    itemList.add(item);
                }
            }
        }
        searchModel.child = itemList;
        searchModel.separator = thread.separator;
        searchTable.tableChanged(searchEvent);
    }

    void search() {
        searchKey = searchField.getText();
        if (searchKey != null) searchKey = searchKey.toLowerCase();
        updateSearchFiles();
    }

    void onTableClick() {
        int row = filesTable.getSelectedRow();
        if (row == -1) return;
        FileItem item = filesModel.child.get(tableSorter.convertRowIndexToModel(row));
        if ((item.flags & FileItem.TYPE_MASK) == FileItem.DIR) {
            if (CURRENT_DIR.equals(StringCache.get(item.name))) {
                new OpenFileThread(showDir, thread).start();
            } else {
                if (UP_DIR.equals(StringCache.get(item.name))) {
                    showDir = Utils2.getParent(thread, showDir);
                } else {
                    showDir = item;
                }
                updateTable();
            }
        } else {
            new OpenFileThread(item, thread).start();
        }
    }

    void onTableClick(JTable table, TableModel model, Sorter sorter) {
        int row = table.getSelectedRow();
        if (row == -1) return;
        FileItem item = model.child.get(sorter.convertRowIndexToModel(row));
        FileItem parent = Utils2.getParent(thread, item);
        if (parent == null) return;
        mainTab.setSelectedIndex(0);
        showDir = parent;
        updateTable();
        row = filesModel.child.indexOf(item);
        row = tableSorter.convertRowIndexToView(row);
        filesTable.setRowSelectionInterval(row, row);
        filesTable.scrollRectToVisible(filesTable.getCellRect(row, 1, true));
    }

    void pauseOrResume() {
        if (thread.paused)
            resume();
        else
            pause();
    }

    void pause() {
        if (thread != null && !thread.paused) {
            thread.paused = true;
        }
    }

    void resume() {
        if (thread != null && thread.paused) {
            thread.paused = false;
        }
    }

    void cancel() {
        if (thread != null) {
            thread.cancelling = true;
            thread.paused = true;
            thread.interrupt();
        }
    }

    public static void setLookAndFeel(Object lookAndFeel) {
        try {
            if (lookAndFeel instanceof LookAndFeel) {
                UIManager.setLookAndFeel((LookAndFeel) lookAndFeel);
            } else {
                UIManager.setLookAndFeel(lookAndFeel.toString());
            }
        } catch (Throwable e) {
            e.printStackTrace();
        }
    }

    public static void main(String[] args) {
        setLookAndFeel(UIManager.getSystemLookAndFeelClassName());
        new AnalyzeFrame().setVisible(true);
    }

    public static void addMouseAndKeyListener(JComponent component, Runnable run) {
        component.addMouseListener(new MouseAdapter() {
            @Override
            public void mouseClicked(MouseEvent e) {
                if (e.getButton() == MouseEvent.BUTTON1 && e.getClickCount() == 2) {
                    run.run();
                }
            }
        });
        component.addKeyListener(new KeyAdapter() {
            @Override
            public void keyPressed(KeyEvent e) {
                if (e.getKeyCode() == KeyEvent.VK_ENTER) {
                    run.run();
                }
            }
        });
    }

    class TableModel extends AbstractTableModel {
        ArrayList<FileItem> child = new ArrayList<>();
        char separator;

        @Override
        public int getRowCount() {
            return child.size();
        }

        @Override
        public int getColumnCount() {
            return columnNames.length;
        }

        @Override
        public String getColumnName(int column) {
            return columnNames[column];
        }

        public Object getValueStrAt(int rowIndex, int columnIndex) {
            FileItem item = child.get(rowIndex);
            switch (columnIndex) {
                case 2:
                    return Utils2.formatSize(item.size, 3, true);
            }
            return getValueObjAt(rowIndex, columnIndex);
        }

        public Object getValueObjAt(int rowIndex, int columnIndex) {
            FileItem item = child.get(rowIndex);
            switch (columnIndex) {
                case 0:
                    switch (item.flags & FileItem.TYPE_MASK) {
                        case FileItem.FILE:
                            return "文件";
                        case FileItem.DIR:
                            return "文件夹";
                        case FileItem.FILE_LINK:
                            return "文件链接";
                        case FileItem.DIR_LINK:
                            return "文件夹链接";
                    }
                case 1:
                    return StringCache.get(item.name) + (((item.flags & FileItem.TYPE_MASK) == FileItem.DIR) ? thread.separator : "");
                case 2:
                    return item.size;
                case 3:
                    return item.depth;
            }
            return null;
        }

        @Override
        public Object getValueAt(int rowIndex, int columnIndex) {
            return getValueStrAt(rowIndex, columnIndex);
        }
    }

    static class Sorter extends TableRowSorter<TableModel> {
        public Sorter(TableModel model) {
            super(model);
            setComparator(2, (Long o1, Long o2) -> o1.compareTo(o2));
            setComparator(3, (Short o1, Short o2) -> o1.compareTo(o2));
        }

        @Override
        public void setModel(AnalyzeFrame.TableModel model) {
            super.setModel(model);
            setModelWrapper(new DefaultRowSorter.ModelWrapper<TableModel, Integer>() {
                @Override
                public AnalyzeFrame.TableModel getModel() {
                    return model;
                }

                @Override
                public int getColumnCount() {
                    return model.getColumnCount();
                }

                @Override
                public int getRowCount() {
                    return model.getRowCount();
                }

                @Override
                public Object getValueAt(int row, int column) {
                    return model.getValueObjAt(row, column);
                }

                @Override
                public Integer getIdentifier(int row) {
                    return row;
                }
            });
        }
    }
}
