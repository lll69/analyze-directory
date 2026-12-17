package lll69.analyze.v2;

import com.google.gson.Gson;
import lll69.analyze.tools.FileEquality;
import lll69.analyze.ui.FontScale;
import lll69.analyze.ui.FontScaleListener;
import lll69.analyze.v1.AnalyzeWindow;
import lll69.analyze.v1.view.LoadWindow;

import javax.swing.Timer;
import javax.swing.*;
import javax.swing.event.*;
import javax.swing.filechooser.FileFilter;
import javax.swing.filechooser.FileNameExtensionFilter;
import javax.swing.plaf.metal.MetalLookAndFeel;
import javax.swing.table.AbstractTableModel;
import javax.swing.table.TableColumn;
import javax.swing.table.TableColumnModel;
import javax.swing.table.TableRowSorter;
import java.awt.*;
import java.awt.datatransfer.Clipboard;
import java.awt.datatransfer.DataFlavor;
import java.awt.datatransfer.StringSelection;
import java.awt.datatransfer.Transferable;
import java.awt.event.*;
import java.io.*;
import java.nio.charset.StandardCharsets;
import java.text.DateFormat;
import java.util.List;
import java.util.*;
import java.util.concurrent.SynchronousQueue;
import java.util.concurrent.ThreadPoolExecutor;
import java.util.concurrent.TimeUnit;
import java.util.zip.GZIPInputStream;
import java.util.zip.GZIPOutputStream;

import static lll69.analyze.v1.Utils.VERSION;
import static lll69.analyze.v2.FileItemGson.*;
import static lll69.analyze.v2.Utils2.MAX_JSON_VERSION;

public class AnalyzeFrame extends JFrame implements IAnalyzeFrame, PathEditor.OnItemClickListener, TimeSegmentAnalyzer.Callback, FontScaleListener {
    public static final String TITLE = "分析文件夹";
    public static final String BROWSE_FILE = "浏览文件";
    public static final String CHOOSE_DIR = "选择文件夹";
    public static final String CURRENT_DIR = ".";
    public static final String UP_DIR = "..";
    public static int DEFAULT_COLUMN_WIDTH = 100;
    public static int BIG_FILES_COUNT = 8192;
    public static int DEEP_FILES_COUNT = 8192;
    public static boolean USE_NEW_LOADER = true;
    public static boolean USE_NEW_WRITER = true;

    public static final String[] columnNames = new String[]{"类型", "名称", "大小", "深度", "修改日期"};
    public static final String[] columnNamesTimeSegment = new String[]{"开始", "结束", "大小", "文件数"};
    public static final FileItem[] EMPTY_FILE_ITEM = new FileItem[0];
    public static final Comparator<FileItem> COMPARATOR = ((o1, o2) -> Long.compare(o1.size, o2.size));
    public static final Comparator<Long> COMPARATOR_LONG = ((o1, o2) -> Long.compare(o1, o2));

    private final ThreadPoolExecutor searchFilesExecutor = new ThreadPoolExecutor(1, 1, 0, TimeUnit.MICROSECONDS, new SynchronousQueue<>(), new ThreadPoolExecutor.DiscardPolicy());
    private final ThreadPoolExecutor timeSegmentAnalyzeExecutor = new ThreadPoolExecutor(1, 1, 0, TimeUnit.MICROSECONDS, new SynchronousQueue<>(), new ThreadPoolExecutor.DiscardPolicy());
    private final ThreadPoolExecutor timeSegmentFileExecutor = new ThreadPoolExecutor(1, 1, 0, TimeUnit.MICROSECONDS, new SynchronousQueue<>(), new ThreadPoolExecutor.DiscardPolicy());
    private final Runnable searchFilesRunnable = this::updateSearchFiles;
    private final Runnable timeSegmentFileRunnable = this::updateTimeSegmentFiles;
    private final ArrayList<TimeSegmentAnalyzer.TimeSegmentStatItem> timeSegmentItems;
    private final TimeSegmentAnalyzer timeSegmentAnalyzer;
    private long scrollToTimeSegment;
    static final ArrayList<AWTEventListener> awtListeners = new ArrayList<>();
    final ArrayList<PropertyDialog> propertyDialogs = new ArrayList<>();
    final DateFormat dateFormat, dateTimeFormat;
    final Date dateCache = new Date();

    final JMenuBar menuBar;
    final JMenu viewMenu;
    final JMenuItem analyzeItem, pauseItem, cancelItem, newViewItem;
    final JMenuItem loadItem, loadLsItem, loadGzItem, exportItem, exportGzItem;
    final JTabbedPane mainTab;
    final JTextField filesPath, searchField;
    final JButton searchButton;
    final JComboBox<String> timeSegmentCombo;
    final JTable filesTable, bigFilesTable, deepFilesTable, searchTable, timeSegmentTable, timeSegmentFilesTable;
    final HashSet<JTable> tableDataChangingSet = new HashSet<>(1);
    final TableModelEvent filesEvent, bigFilesEvent, deepFilesEvent, searchEvent, timeSegmentEvent, timeSegmentFilesEvent;
    final JPanel bottomPanel;
    final JLabel progressLabel;
    final JProgressBar progress;
    final PathEditor pathEditor;
    final Timer progressTimer;

    AnalyzeThread thread;

    FileItem showDir;
    TimeSegmentAnalyzer.TimeSegmentStatItem showTimeSegment;

    final TableModel filesModel, bigFilesModel, deepFilesModel, searchModel, timeSegmentFilesModel;
    final TimeSegmentTableModel timeSegmentModel;
    final Sorter tableSorter, bigFilesSorter, deepFilesSorter, searchSorter, timeSegmentFilesSorter;
    final TimeSegmentSorter timeSegmentSorter;
    volatile boolean disposed = false;
    boolean finished = false;
    boolean filterFile = true, filterDir = true;
    String searchKey;

    public AnalyzeFrame() {
        super(TITLE);
        setSize(768, 512);
        setLocationByPlatform(true);
        setDefaultCloseOperation(DISPOSE_ON_CLOSE);
        dateFormat = DateFormat.getDateInstance();
        dateTimeFormat = DateFormat.getDateTimeInstance();
        {
            menuBar = new JMenuBar();
            setJMenuBar(menuBar);

            JMenuItem item;
            JMenu menu = new JMenu("分析(A)");
            menu.setMnemonic(KeyEvent.VK_A);
            menuBar.add(menu);
            analyzeItem = new JMenuItem("开始分析文件夹");
            menu.add(analyzeItem);
            analyzeItem.addActionListener(new ActionListener() {
                @Override
                public void actionPerformed(ActionEvent a) {
                    String path = JOptionPane.showInputDialog("输入文件夹路径:", CHOOSE_DIR);
                    if (path == null) return;
                    if (path.isEmpty()) {
                        JOptionPane.showMessageDialog(AnalyzeFrame.this, "请输入路径!", TITLE, JOptionPane.ERROR_MESSAGE);
                        return;
                    }
                    if (CHOOSE_DIR.equals(path)) {
                        LookAndFeel laf = UIManager.getLookAndFeel();
                        if (Utils2.changeTheme) {
                            setLookAndFeel(new MetalLookAndFeel());
                        }
                        int result = JFileChooser.CANCEL_OPTION;
                        JFileChooser chooser = null;
                        try {
                            chooser = new JFileChooser();
                            chooser.setFileSelectionMode(JFileChooser.DIRECTORIES_ONLY);
                            result = chooser.showOpenDialog(AnalyzeFrame.this);
                        } catch (InternalError e) {
                            e.printStackTrace();
                            JOptionPane.showMessageDialog(AnalyzeFrame.this, "无法选择文件: " + e, TITLE, JOptionPane.ERROR_MESSAGE);
                        }
                        if (Utils2.changeTheme) {
                            setLookAndFeel(laf);
                        }
                        if (result == JFileChooser.APPROVE_OPTION) {
                            path = chooser.getSelectedFile().getPath();
                        } else {
                            return;
                        }
                    }
                    File file = new File(path);
                    if (!file.isDirectory()) {
                        JOptionPane.showMessageDialog(AnalyzeFrame.this, "文件夹不存在!", TITLE, JOptionPane.ERROR_MESSAGE);
                        return;
                    }
                    AnalyzeFrame.this.analyze(file);
                }
            });
            pauseItem = new JMenuItem("暂停/继续");
            pauseItem.setVisible(false);
            pauseItem.addActionListener(evt -> pauseOrResume());
            menu.add(pauseItem);
            cancelItem = new JMenuItem("取消分析");
            cancelItem.setVisible(false);
            cancelItem.addActionListener(new ActionListener() {
                @Override
                public void actionPerformed(ActionEvent evt) {
                    if (JOptionPane.showConfirmDialog(AnalyzeFrame.this, "是否取消？", TITLE, JOptionPane.YES_NO_OPTION) == JOptionPane.YES_OPTION) {
                        cancel();
                    }
                }
            });
            menu.add(cancelItem);
            exportItem = new JMenuItem("导出 json 文件");
            exportItem.setVisible(false);
            exportItem.addActionListener(evt -> saveJson());
            menu.add(exportItem);
            exportGzItem = new JMenuItem("导出 json.gz 文件");
            exportGzItem.setVisible(false);
            exportGzItem.addActionListener(evt -> saveJsonGz());
            menu.add(exportGzItem);
            loadItem = new JMenuItem("打开 json 文件");
            loadItem.addActionListener(evt -> loadJson(null));
            menu.add(loadItem);
            loadGzItem = new JMenuItem("打开 json.gz 文件");
            loadGzItem.addActionListener(evt -> loadJsonGz(null));
            menu.add(loadGzItem);
            loadLsItem = new JMenuItem("打开 ls 文件");
            loadLsItem.addActionListener(evt -> loadLs(null));

            viewMenu = menu = new JMenu("查看(V)");
            menu.setMnemonic(KeyEvent.VK_V);
            menuBar.add(menu);
            final JCheckBoxMenuItem folderItem = new JCheckBoxMenuItem("仅显示文件夹");
            final JCheckBoxMenuItem fileItem = new JCheckBoxMenuItem("仅显示文件");
            folderItem.setActionCommand("folder");
            fileItem.setActionCommand("file");
            ActionListener filterListener = new ActionListener() {
                @Override
                public void actionPerformed(ActionEvent e) {
                    switch (e.getActionCommand()) {
                        case "folder":
                            fileItem.setSelected(false);
                            filterDir = true;
                            filterFile = !folderItem.isSelected();
                            break;
                        case "file":
                            folderItem.setSelected(false);
                            filterDir = !fileItem.isSelected();
                            filterFile = true;
                            break;
                    }
                    update();
                }
            };
            folderItem.addActionListener(filterListener);
            fileItem.addActionListener(filterListener);
            menu.add(folderItem);
            menu.add(fileItem);

            menu = new JMenu("工具(T)");
            menu.setMnemonic(KeyEvent.VK_T);
            menuBar.add(menu);
            newViewItem = new JMenuItem("新建文件浏览视图");
            newViewItem.addActionListener(e -> newWindow());
            newViewItem.setVisible(false);
            menu.add(newViewItem);
            item = new JMenuItem("新建分析窗口");
            item.addActionListener(e -> new AnalyzeFrame().setVisible(true));
            menu.add(item);
            item = new JMenuItem("旧版分析界面");
            item.addActionListener(e -> {
                AnalyzeWindow window = new AnalyzeWindow();
                window.setDefaultCloseOperation(DISPOSE_ON_CLOSE);
                window.removeWindowListener(window);
                window.setVisible(true);
            });
            menu.add(item);
            item = new JMenuItem("文件内容一致判断");
            item.addActionListener(e -> new FileEquality().setVisible(true));
            menu.add(item);
            item = new JMenuItem("设置");
            item.addActionListener(e -> {
                new SettingsWindow2(this).setVisible(true);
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
            add(pathEditor = new PathEditor(), BorderLayout.NORTH);
            pathEditor.setListener(this);
            add(mainTab = new JTabbedPane(), BorderLayout.CENTER);
            JPanel panel = new JPanel(new BorderLayout());
            filesModel = new TableModel();
            filesEvent = new TableModelEvent(filesModel);
            tableSorter = new Sorter(filesModel);
            tableSorter.setSortKeys(Collections.singletonList(new RowSorter.SortKey(2, SortOrder.DESCENDING)));
            filesTable = new JTable(filesModel);
            filesTable.setAutoResizeMode(JTable.AUTO_RESIZE_OFF);
            filesTable.setRowSorter(tableSorter);
            filesTable.setShowGrid(false);
            filesTable.setSelectionMode(ListSelectionModel.SINGLE_SELECTION);
            tableSorter.addRowSorterListener(e -> scrollItemIntoView(filesTable, e));
            setColumnWidths(filesTable, DEFAULT_COLUMN_WIDTH);
            panel.add(new JScrollPane(filesTable));
            addMouseAndKeyListener(filesTable, this::onTableClick);
            filesTable.addKeyListener(new KeyAdapter() {
                @Override
                public void keyPressed(KeyEvent e) {
                    if (e.getKeyCode() == KeyEvent.VK_BACK_SPACE) {
                        FileItem parent = Utils2.getParent(thread, showDir);
                        if (parent != null) {
                            String selectedItemName = String.valueOf(showDir.name);
                            showDir = parent;
                            updateTable(selectedItemName);
                        }
                    }
                }
            });
            filesPath = new JTextField();
            //panel.add(filesPath, BorderLayout.NORTH);
            filesPath.setEditable(false);
            mainTab.addTab("文件列表", panel);
            generateCopyPathMenu(filesTable, filesTable, filesModel);

            bigFilesModel = new TableModel();
            bigFilesEvent = new TableModelEvent(bigFilesModel);
            bigFilesSorter = new Sorter(bigFilesModel);
            bigFilesSorter.setSortKeys(Collections.singletonList(new RowSorter.SortKey(2, SortOrder.DESCENDING)));
            bigFilesTable = new JTable(bigFilesModel);
            bigFilesTable.setAutoResizeMode(JTable.AUTO_RESIZE_OFF);
            bigFilesTable.setSelectionMode(ListSelectionModel.SINGLE_SELECTION);
            setColumnWidths(bigFilesTable, DEFAULT_COLUMN_WIDTH);
            TableColumn column = bigFilesTable.getColumnModel().getColumn(0);
            column.setMinWidth(0);
            column.setWidth(0);
            column.setMaxWidth(0);
            column.setResizable(false);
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
            deepFilesTable.setSelectionMode(ListSelectionModel.SINGLE_SELECTION);
            setColumnWidths(deepFilesTable, DEFAULT_COLUMN_WIDTH);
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
            searchTable.setSelectionMode(ListSelectionModel.SINGLE_SELECTION);
            setColumnWidths(searchTable, DEFAULT_COLUMN_WIDTH);
            panel.add(new JScrollPane(searchTable));
            mainTab.addTab("文件搜索", panel);
            panel.add(panel = new JPanel(new BorderLayout()), BorderLayout.NORTH);
            panel.add(searchField = new JTextField());
            panel.add(searchButton = new JButton("搜索"), BorderLayout.EAST);
            searchButton.addActionListener(e -> search());
            searchField.addActionListener(e -> search());
            addMouseAndKeyListener(searchTable, () -> onTableClick(searchTable, searchModel, searchSorter));
            generateCopyPathMenu(searchTable, searchTable, searchModel);

            timeSegmentAnalyzer = new TimeSegmentAnalyzer(this);
            panel = new JPanel(new BorderLayout());
            timeSegmentModel = new TimeSegmentTableModel();
            this.timeSegmentItems = this.timeSegmentModel.child;
            timeSegmentEvent = new TableModelEvent(searchModel);
            timeSegmentSorter = new TimeSegmentSorter(timeSegmentModel);
            timeSegmentSorter.setSortKeys(Collections.singletonList(new RowSorter.SortKey(2, SortOrder.DESCENDING)));
            timeSegmentTable = new JTable(timeSegmentModel);
            timeSegmentTable.setAutoResizeMode(JTable.AUTO_RESIZE_OFF);
            timeSegmentTable.setRowSorter(timeSegmentSorter);
            timeSegmentTable.setShowGrid(false);
            timeSegmentTable.setSelectionMode(ListSelectionModel.SINGLE_SELECTION);
            timeSegmentSorter.addRowSorterListener(e -> scrollItemIntoView(timeSegmentTable, e));
            setColumnWidths(timeSegmentTable, DEFAULT_COLUMN_WIDTH);
            panel.add(new JScrollPane(timeSegmentTable));
            mainTab.addTab("时间段统计", panel);
            panel.add(panel = new JPanel(new BorderLayout()), BorderLayout.NORTH);
            panel.add(new JLabel("选择时间段: "));
            panel.add(timeSegmentCombo = new JComboBox<>(new String[]{"每天", "每周", "半月", "每月", "3个月", "6个月", "每年"}));
            timeSegmentCombo.setSelectedIndex(0);
            timeSegmentCombo.addActionListener(e -> {
                setTimeSegmentParams();
                updateTimeSegmentAsync();
            });
            addMouseAndKeyListener(timeSegmentTable, this::onTimeSegmentTableClick);

            this.timeSegmentFilesModel = new TableModel();
            this.timeSegmentFilesEvent = new TableModelEvent(this.timeSegmentFilesModel);
            this.timeSegmentFilesSorter = new Sorter(this.timeSegmentFilesModel);
            this.timeSegmentFilesSorter.setSortKeys(Collections.singletonList(new RowSorter.SortKey(2, SortOrder.DESCENDING)));
            this.timeSegmentFilesTable = new JTable(this.timeSegmentFilesModel);
            this.timeSegmentFilesTable.setAutoResizeMode(JTable.AUTO_RESIZE_OFF);
            this.timeSegmentFilesTable.setRowSorter(this.timeSegmentFilesSorter);
            this.timeSegmentFilesTable.setShowGrid(false);
            this.timeSegmentFilesTable.setSelectionMode(ListSelectionModel.SINGLE_SELECTION);
            setColumnWidths(this.timeSegmentFilesTable, DEFAULT_COLUMN_WIDTH);
            this.mainTab.addTab("时间段文件", new JScrollPane(this.timeSegmentFilesTable));
            this.mainTab.setEnabledAt(5, false);
            addMouseAndKeyListener(this.timeSegmentFilesTable, () -> {
                onTableClick(this.timeSegmentFilesTable, this.timeSegmentFilesModel, this.timeSegmentFilesSorter);
            });
            generateCopyPathMenu(this.timeSegmentFilesTable, this.timeSegmentFilesTable, this.timeSegmentFilesModel);

            //mainTab.setSelectedIndex(3);
            mainTab.addChangeListener(new ChangeListener() {
                @Override
                public void stateChanged(ChangeEvent e) {
                    int selectedIndex = mainTab.getSelectedIndex();
                    switch (selectedIndex) {
                        case 1:
                        case 2:
                        case 4:
                        case 5:
                            viewMenu.setVisible(false);
                            break;
                        case 3:
                        default:
                            viewMenu.setVisible(true);
                            break;
                    }
                    switch (selectedIndex) {
                        case 0:
                            filesTable.requestFocus();
                            break;
                        case 1:
                            bigFilesTable.requestFocus();
                            break;
                        case 2:
                            deepFilesTable.requestFocus();
                            break;
                        case 3:
                            searchField.requestFocus();
                            break;
                        case 4:
                            timeSegmentTable.requestFocus();
                            break;
                    }
                    if (selectedIndex == 1) {
                        mainTab.setTitleAt(1, BIG_FILES_COUNT + "个大文件");
                    } else {
                        mainTab.setTitleAt(1, "大文件");
                    }
                    if (selectedIndex == 2) {
                        mainTab.setTitleAt(2, DEEP_FILES_COUNT + "个深文件");
                    } else {
                        mainTab.setTitleAt(2, "深文件");
                    }
                    update();
                }
            });
        } // mainPanel
        {
            add(bottomPanel = new JPanel(), BorderLayout.SOUTH);
            bottomPanel.setLayout(new BorderLayout());
            bottomPanel.add(progressLabel = new JLabel(), BorderLayout.NORTH);
            progressLabel.setText(String.format("当前版本: %s, 请拖入文件夹开始分析", VERSION));
            bottomPanel.add(progress = new JProgressBar());
        } // bottomPanel

        getRootPane().setTransferHandler(new TransferHandler() {
            @Override
            public boolean canImport(JComponent comp, DataFlavor[] transferFlavors) {
                for (DataFlavor flavor : transferFlavors) {
                    if (DataFlavor.javaFileListFlavor.equals(flavor)) return true;
                }
                return false;
            }

            @Override
            public boolean importData(JComponent comp, Transferable e) {
                try {
                    if (e.isDataFlavorSupported(DataFlavor.javaFileListFlavor)) {
                        List<File> files = (List<File>) e.getTransferData(DataFlavor.javaFileListFlavor);
                        if (files.size() == 1) {
                            File file = files.get(0);
                            if (file.exists()) {
                                if (file.isDirectory()) {
                                    SwingUtilities.invokeLater(() -> {
                                        if (JOptionPane.showConfirmDialog(AnalyzeFrame.this, "是否分析文件夹: " + file,
                                                TITLE, JOptionPane.YES_NO_OPTION) == JOptionPane.YES_OPTION)
                                            analyze(file);
                                    });
                                } else {
                                    String lowerName = file.getName().toLowerCase(Locale.ENGLISH);
                                    if (lowerName.endsWith(".json")) {
                                        SwingUtilities.invokeLater(() -> {
                                            if (JOptionPane.showConfirmDialog(AnalyzeFrame.this, "是否加载JSON: " + file,
                                                    TITLE, JOptionPane.YES_NO_OPTION) == JOptionPane.YES_OPTION)
                                                loadJson(file.getPath());
                                        });
                                    } else if (lowerName.endsWith(".json.gz")) {
                                        SwingUtilities.invokeLater(() -> {
                                            if (JOptionPane.showConfirmDialog(AnalyzeFrame.this, "是否加载JSON: " + file,
                                                    TITLE, JOptionPane.YES_NO_OPTION) == JOptionPane.YES_OPTION)
                                                loadJsonGz(file.getPath());
                                        });
                                    }
                                }
                            }
                        }
                    }
                } catch (Throwable ex) {
                    ex.printStackTrace();
                    JOptionPane.showMessageDialog(AnalyzeFrame.this, "拖动错误: " + ex, TITLE, JOptionPane.ERROR_MESSAGE);
                }
                return false;
            }
        });

        progressTimer = new Timer(500, this::updateProgress);
        progressTimer.start();

        checkGson();
        onFontScaleChange();
    }

    private void setColumnWidths(JTable target, int width) {
        TableColumnModel targetModel = target.getColumnModel();
        int count = targetModel.getColumnCount();
        for (int i = 0; i < count; i++) {
            targetModel.getColumn(i).setPreferredWidth(width);
        }
        if (target != timeSegmentTable) {
            targetModel.getColumn(1).setPreferredWidth(width * 5 / 2);
        }
    }

    private static void copyColumnWidths(JTable target, JTable source) {
        TableColumnModel targetModel = target.getColumnModel();
        TableColumnModel sourceModel = source.getColumnModel();
        int count = targetModel.getColumnCount();
        for (int i = 0; i < count; i++) {
            targetModel.getColumn(i).setPreferredWidth(sourceModel.getColumn(i).getWidth());
        }
    }

    AnalyzeFrame newWindow() {
        AnalyzeFrame window = new AnalyzeFrame();
        if (this.thread != null) {
            (window.thread = this.thread).windows.add(window);
            window.analyzeItem.setVisible(false);
            window.exportItem.setVisible(true);
            window.exportGzItem.setVisible(true);
            window.pauseItem.setVisible(true);
            window.cancelItem.setVisible(true);
            window.newViewItem.setVisible(true);
            window.setTitle(getTitle());
            window.updateProgress(null);
        }
        window.setVisible(true);
        copyColumnWidths(window.filesTable, this.filesTable);
        copyColumnWidths(window.bigFilesTable, this.bigFilesTable);
        copyColumnWidths(window.deepFilesTable, this.deepFilesTable);
        copyColumnWidths(window.searchTable, this.searchTable);
        return window;
    }

    void generateCopyPathMenu(JComponent component, JTable table, TableModel model) {
        JPopupMenu pm = new JPopupMenu();
        final JMenuItem openNewItem = pm.add("在新窗口中打开");
        openNewItem.setActionCommand("openNew");
        final JMenuItem pathItem = pm.add("复制完整路径");
        pathItem.setActionCommand("path");
        final JMenuItem pathItemAlternative = pm.add(String.format("以\"%c\"分隔符复制完整路径", File.separatorChar));
        pathItemAlternative.setActionCommand("pathAlternative");
        final JMenuItem nameItem = pm.add("复制文件名");
        nameItem.setActionCommand("name");
        final JMenuItem permItem = pm.add("复制文件权限");
        permItem.setActionCommand("permission");
        final JMenuItem exploreItem = pm.add("在文件管理器中显示");
        exploreItem.setActionCommand("explore");
        final JMenuItem removeItem = pm.add("从文件列表移除");
        removeItem.setActionCommand("remove");
        final JMenuItem propertiesItem = pm.add("属性");
        propertiesItem.setActionCommand("properties");
        PopupMenuListener menuListener = new PopupMenuListener() {
            @Override
            public void popupMenuWillBecomeVisible(PopupMenuEvent e) {
                int row = table.getSelectedRow();
                boolean enable = row != -1;
                pathItem.setEnabled(enable);
                nameItem.setEnabled(enable);

                if (enable) {
                    row = table.getRowSorter().convertRowIndexToModel(row);
                    if (row != -1) {
                        FileItem item = model.child.get(row);
                        enable = !CURRENT_DIR.contentEquals(item.name) && !UP_DIR.contentEquals(item.name);
                        pathItem.setEnabled(enable);
                        pathItemAlternative.setEnabled(enable);
                        nameItem.setEnabled(enable);
                        removeItem.setEnabled(enable);
                        if ((item.flags & FileItem.PERMISSION_MASK) != 0) {
                            permItem.setVisible(true);
                            permItem.setText(String.format("复制 %s", Utils2.getPermissionString(item.flags)));
                        } else {
                            permItem.setVisible(false);
                        }
                        exploreItem.setVisible(thread.separator == File.separatorChar && new File(Utils2.getPath(thread, item, false)).exists());
                        openNewItem.setVisible((item.flags & FileItem.TYPE_MASK) == FileItem.DIR && !CURRENT_DIR.contentEquals(item.name) && !UP_DIR.contentEquals(item.name));
                        pathItemAlternative.setVisible(thread.separator != File.separatorChar);
                    } else {
                        permItem.setVisible(false);
                        exploreItem.setVisible(false);
                        openNewItem.setVisible(false);
                        pathItemAlternative.setVisible(false);
                        removeItem.setEnabled(false);
                    }
                } else {
                    permItem.setVisible(false);
                    exploreItem.setVisible(false);
                    openNewItem.setVisible(false);
                    pathItemAlternative.setVisible(false);
                    removeItem.setEnabled(false);
                }
            }

            @Override
            public void popupMenuWillBecomeInvisible(PopupMenuEvent e) {
            }

            @Override
            public void popupMenuCanceled(PopupMenuEvent e) {
            }
        };
        Toolkit.getDefaultToolkit().addAWTEventListener(new WeakAwtEventListener(new AWTEventListener() {
            {
                awtListeners.add(this);
            }

            @Override
            public void eventDispatched(AWTEvent event) {
                if (event instanceof MouseEvent && event.getSource() == component) {
                    MouseEvent e = (MouseEvent) event;
                    if (e.getButton() == MouseEvent.BUTTON3 && 0 != (e.getModifiersEx() & InputEvent.BUTTON3_DOWN_MASK)) {
                        int row = table.rowAtPoint(e.getPoint());
                        if (row != -1) {
                            table.setRowSelectionInterval(row, row);
                            menuListener.popupMenuWillBecomeVisible(null);
                            pm.pack();
                        }
                    }
                }
            }
        }), AWTEvent.MOUSE_EVENT_MASK);
        ActionListener listener = new ActionListener() {
            @Override
            public void actionPerformed(ActionEvent e) {
                int row = table.getSelectedRow();
                if (row == -1) return;
                row = table.getRowSorter().convertRowIndexToModel(row);
                if (row == -1) return;
                FileItem item = model.child.get(row);
                Clipboard clip = Toolkit.getDefaultToolkit().getSystemClipboard();
                switch (e.getActionCommand()) {
                    case "path":
                        clip.setContents(new StringSelection(Utils2.getPath(thread, item, false)), null);
                        break;
                    case "pathAlternative":
                        clip.setContents(new StringSelection(Utils2.getPath(thread, item, File.separatorChar, false)), null);
                        break;
                    case "name":
                        clip.setContents(new StringSelection(String.valueOf(item.name)), null);
                        break;
                    case "permission":
                        clip.setContents(new StringSelection(Utils2.getPermissionString(item.flags)), null);
                        break;
                    case "openNew":
                        showNewWindow(item);
                        break;
                    case "explore":
                        new OpenFileThread(AnalyzeFrame.this, item, thread).setShowAsFile(true).start();
                        break;
                    case "properties":
                        PropertyDialog dialog = new PropertyDialog(AnalyzeFrame.this, item);
                        dialog.setLocationRelativeTo(AnalyzeFrame.this);
                        dialog.setVisible(true);
                        break;
                    case "remove":
                        if (!thread.finished && !thread.cancelled) {
                            JOptionPane.showMessageDialog(AnalyzeFrame.this, "分析正在进行中，无法删除!", TITLE, JOptionPane.ERROR_MESSAGE);
                            break;
                        }
                        if (JOptionPane.showConfirmDialog(AnalyzeFrame.this, "确认要移除该项目？将不会删除本地文件．", TITLE, JOptionPane.YES_NO_OPTION)
                                == JOptionPane.YES_OPTION) {

                            // close windows with deleted dir
                            for (Object window : thread.windows.toArray()) {
                                AnalyzeFrame subFrame = (AnalyzeFrame) window;
                                for (Object subDialog : subFrame.propertyDialogs.toArray()) {
                                    PropertyDialog propDialog = (PropertyDialog) subDialog;
                                    FileItem showDir = propDialog.item;
                                    if (showDir != null) {
                                        while (true) {
                                            if (showDir == item) {
                                                propDialog.dispose();
                                                break;
                                            }
                                            if (showDir.parent != -1) {
                                                showDir = thread.items.get(showDir.parent);
                                            } else {
                                                break;
                                            }
                                        }
                                    }
                                }
                                FileItem showDir = subFrame.showDir;
                                if (showDir != null) {
                                    while (true) {
                                        if (showDir == item) {
                                            if (subFrame == AnalyzeFrame.this) {
                                                subFrame.showDir = subFrame.thread.items.get(0);
                                                subFrame.update();
                                            } else {
                                                subFrame.dispose();
                                            }
                                            break;
                                        }
                                        if (showDir.parent != -1) {
                                            showDir = thread.items.get(showDir.parent);
                                        } else {
                                            break;
                                        }
                                    }
                                }
                            }

                            // do deletion
                            long[] removeResult = thread.removeItem(item);

                            // refresh windows
                            for (Object window : thread.windows.toArray()) {
                                ((AnalyzeFrame) window).update();
                            }

                            // show tips
                            JOptionPane.showMessageDialog(
                                    AnalyzeFrame.this,
                                    String.format("从文件列表移除了 %d 个项目，共 %s．", removeResult[0], Utils2.formatSize(removeResult[1], true)),
                                    TITLE,
                                    JOptionPane.INFORMATION_MESSAGE
                            );
                        }
                        break;
                }
            }
        };
        pm.addPopupMenuListener(menuListener);
        pathItem.addActionListener(listener);
        pathItemAlternative.addActionListener(listener);
        nameItem.addActionListener(listener);
        permItem.addActionListener(listener);
        openNewItem.addActionListener(listener);
        exploreItem.addActionListener(listener);
        propertiesItem.addActionListener(listener);
        removeItem.addActionListener(listener);
        component.setComponentPopupMenu(pm);
    }

    void saveJson() {
        String path = new File(thread.file, System.currentTimeMillis() + ".json").getPath();
        path = JOptionPane.showInputDialog(this, "输入保存路径:", path);
        if (path == null) return;
        if (path.isEmpty()) {
            JOptionPane.showMessageDialog(this, "请输入路径!", TITLE, JOptionPane.ERROR_MESSAGE);
            return;
        }
        File file = new File(path);
        if (file.exists() && (File.separatorChar != '/' || !file.getAbsolutePath().startsWith("/dev/"))) {
            JOptionPane.showMessageDialog(this, "文件已存在!", TITLE, JOptionPane.ERROR_MESSAGE);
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
                    GsonData20 data = new GsonData20(Utils2.VERSION + "-j");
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
                    JOptionPane.showMessageDialog(this, "保存错误: " + e, TITLE, JOptionPane.ERROR_MESSAGE);
                }
                d.dispose();
            }).start();
        }
    }

    void saveJsonGz() {
        String path = new File(thread.file, System.currentTimeMillis() + ".json.gz").getPath();
        path = JOptionPane.showInputDialog(this, "输入保存路径:", path);
        if (path == null) return;
        if (path.isEmpty()) {
            JOptionPane.showMessageDialog(this, "请输入路径!", TITLE, JOptionPane.ERROR_MESSAGE);
            return;
        }
        File file = new File(path);
        if (file.exists() && (File.separatorChar != '/' || !file.getAbsolutePath().startsWith("/dev/"))) {
            JOptionPane.showMessageDialog(this, "文件已存在!", TITLE, JOptionPane.ERROR_MESSAGE);
            return;
        }

        ProgressDialog d = new ProgressDialog(this, false, (int) file.length());
        new Thread(d::show).start();
        new Thread("SaveJson20") {
            @Override
            public void run() {
                try {
                    FileOutputStream fo = new FileOutputStream(file);
                    GZIPOutputStream gzOut = new GZIPOutputStream(fo);
                    OutputStreamWithProgress ot = new OutputStreamWithProgress(gzOut);
                    d.stream = ot;
                    BufferedOutputStream bo = new BufferedOutputStream(ot);
                    OutputStreamWriter ow = new OutputStreamWriter(bo, StandardCharsets.UTF_8);
                    SaveJson20 writer = new SaveJson20(Utils2.VERSION + "-j");
                    writer.path = thread.file;
                    writer.items = thread.items;
                    writer.write(ow);
                    bo.flush();
                    gzOut.flush();
                    fo.flush();
                    ow.close();
                    bo.close();
                    gzOut.close();
                    fo.close();
                } catch (Throwable e) {
                    e.printStackTrace();
                    JOptionPane.showMessageDialog(AnalyzeFrame.this, "保存错误: " + e, TITLE, JOptionPane.ERROR_MESSAGE);
                }
                d.dispose();
            }
        }.start();
    }

    void saveJsonNew(File file) {
        ProgressDialog d = new ProgressDialog(this, false, (int) file.length());
        new Thread(d::show).start();
        new Thread("SaveJson20") {
            @Override
            public void run() {
                try {
                    FileOutputStream fo = new FileOutputStream(file);
                    //OutputStreamWithProgress ot = new OutputStreamWithProgress(fo);
                    //d.stream = ot;
                    BufferedOutputStream bo = new BufferedOutputStream(fo);
                    OutputStreamWriter ow = new OutputStreamWriter(bo, StandardCharsets.UTF_8);
                    SaveJson20 writer = new SaveJson20(Utils2.VERSION + "-j");
                    writer.path = thread.file;
                    writer.items = thread.items;
                    writer.write(ow);
                    bo.flush();
                    ow.close();
                    bo.close();
                    fo.close();
                } catch (Throwable e) {
                    e.printStackTrace();
                    JOptionPane.showMessageDialog(AnalyzeFrame.this, "保存错误: " + e, TITLE, JOptionPane.ERROR_MESSAGE);
                }
                d.dispose();
            }
        }.start();
    }

    public void loadJsonGz(String path) {
        File file;
        if (path == null) {
            path = JOptionPane.showInputDialog(this, "输入打开路径", BROWSE_FILE);
            if (path == null) return;
            if (path.isEmpty()) {
                JOptionPane.showMessageDialog(this, "请输入路径!", TITLE, JOptionPane.ERROR_MESSAGE);
                return;
            }
            if (BROWSE_FILE.equals(path)) {
                LookAndFeel laf = UIManager.getLookAndFeel();
                if (Utils2.changeTheme) {
                    setLookAndFeel(new MetalLookAndFeel());
                }
                int result = JFileChooser.CANCEL_OPTION;
                JFileChooser chooser = null;
                try {
                    chooser = new JFileChooser();
                    FileFilter filter = new FileFilter() {
                        @Override
                        public boolean accept(File f) {
                            if (f != null) {
                                return f.isDirectory() || f.getName().toLowerCase(Locale.ENGLISH).endsWith(".json.gz");
                            }
                            return false;
                        }

                        @Override
                        public String getDescription() {
                            return "json.gz";
                        }
                    };
                    chooser.addChoosableFileFilter(filter);
                    chooser.setFileFilter(filter);
                    result = chooser.showOpenDialog(this);
                } catch (InternalError e) {
                    e.printStackTrace();
                    JOptionPane.showMessageDialog(this, "无法选择文件: " + e, TITLE, JOptionPane.ERROR_MESSAGE);
                }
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
            JOptionPane.showMessageDialog(this, "文件不存在!", TITLE, JOptionPane.ERROR_MESSAGE);
            return;
        }
        setTitle("分析文件夹 - JSON: " + file);

        File fl = file;
        ProgressDialog d = new ProgressDialog(this, true, (int) fl.length());
        new Thread(d::show).start();
        new Thread("ReadJson20") {
            @Override
            public void run() {
                try {
                    FileInputStream fis = new FileInputStream(fl);
                    InputStreamWithProgress in = new InputStreamWithProgress(fis);
                    d.stream = in;
                    GZIPInputStream gzIn = new GZIPInputStream(in);
                    InputStreamReader ir = new InputStreamReader(gzIn, StandardCharsets.UTF_8);
                    ReadJson20 reader = new ReadJson20();
                    int result = reader.read(ir);
                    ir.close();
                    gzIn.close();
                    in.close();

                    if (result == ReadJson20.READ_VERSION_1) {
                        d.dispose();
                        AnalyzeFrame.this.setTitle(TITLE);
                        new LoadWindow(AnalyzeFrame.this, fl);
                        return;
                    } else if (result == ReadJson20.READ_UNSUPPORTED_VERSION) {
                        d.dispose();
                        AnalyzeFrame.this.setTitle(TITLE);
                        JOptionPane.showMessageDialog(AnalyzeFrame.this, "不支持打开" + reader.version + "版本的JSON", TITLE, JOptionPane.ERROR_MESSAGE);
                        return;
                    }
                    progress.setVisible(false);
                    analyzeItem.setVisible(false);
                    pauseItem.setVisible(false);
                    cancelItem.setVisible(false);
                    exportItem.setVisible(true);
                    exportGzItem.setVisible(true);
                    newViewItem.setVisible(true);
                    if (thread != null) {
                        thread.windows.remove(AnalyzeFrame.this);
                    }
                    thread = new AnalyzeThread();
                    thread.windows.add(AnalyzeFrame.this);
                    finished = false;
                    thread.separator = reader.separator.charAt(0);
                    thread.items = reader.items;
                    thread.file = reader.path;
                    thread.finished = true;
                    if (!thread.items.isEmpty()) {
                        showDir = thread.items.get(0);
                        SwingUtilities.invokeLater(AnalyzeFrame.this::update);
                    }
                } catch (Throwable e) {
                    e.printStackTrace();
                    JOptionPane.showMessageDialog(AnalyzeFrame.this, "JSON错误: " + e, TITLE, JOptionPane.ERROR_MESSAGE);
                }
                d.dispose();
            }
        }.start();
    }

    public void loadJson(String path) {
        File file;
        if (path == null) {
            path = JOptionPane.showInputDialog(this, "输入打开路径", BROWSE_FILE);
            if (path == null) return;
            if (path.isEmpty()) {
                JOptionPane.showMessageDialog(this, "请输入路径!", TITLE, JOptionPane.ERROR_MESSAGE);
                return;
            }
            if (BROWSE_FILE.equals(path)) {
                LookAndFeel laf = UIManager.getLookAndFeel();
                if (Utils2.changeTheme) {
                    setLookAndFeel(new MetalLookAndFeel());
                }
                int result = JFileChooser.CANCEL_OPTION;
                JFileChooser chooser = null;
                try {
                    chooser = new JFileChooser();
                    FileFilter filter = new FileNameExtensionFilter("JSON", "json");
                    chooser.addChoosableFileFilter(filter);
                    chooser.setFileFilter(filter);
                    result = chooser.showOpenDialog(this);
                } catch (InternalError e) {
                    e.printStackTrace();
                    JOptionPane.showMessageDialog(this, "无法选择文件: " + e, TITLE, JOptionPane.ERROR_MESSAGE);
                }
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
            JOptionPane.showMessageDialog(this, "文件不存在!", TITLE, JOptionPane.ERROR_MESSAGE);
            return;
        }
        setTitle("分析文件夹 - JSON: " + file);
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
                        JOptionPane.showMessageDialog(this, "不支持打开" + data.version + "版本的JSON", TITLE, JOptionPane.ERROR_MESSAGE);
                        return;
                    }
                    progress.setVisible(false);
                    analyzeItem.setVisible(false);
                    pauseItem.setVisible(false);
                    cancelItem.setVisible(false);
                    exportItem.setVisible(true);
                    exportGzItem.setVisible(true);
                    newViewItem.setVisible(true);
                    if (thread != null) {
                        thread.windows.remove(AnalyzeFrame.this);
                    }
                    thread = new AnalyzeThread();
                    thread.windows.add(AnalyzeFrame.this);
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
                    JOptionPane.showMessageDialog(this, "JSON错误: " + e, TITLE, JOptionPane.ERROR_MESSAGE);
                }
                d.dispose();
            }).start();
        }
    }

    public void loadLs(String path) {
        File file;
        if (path == null) {
            path = JOptionPane.showInputDialog(this, "输入打开路径", BROWSE_FILE);
            if (path == null) return;
            if (path.isEmpty()) {
                JOptionPane.showMessageDialog(this, "请输入路径!", TITLE, JOptionPane.ERROR_MESSAGE);
                return;
            }
            if (BROWSE_FILE.equals(path)) {
                LookAndFeel laf = UIManager.getLookAndFeel();
                if (Utils2.changeTheme) {
                    setLookAndFeel(new MetalLookAndFeel());
                }
                JFileChooser chooser = new JFileChooser();
                FileFilter filter = new FileNameExtensionFilter("文本文件", "txt");
                chooser.addChoosableFileFilter(filter);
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
            JOptionPane.showMessageDialog(this, "文件不存在!", TITLE, JOptionPane.ERROR_MESSAGE);
            return;
        }

        if (thread != null) {
            thread.windows.remove(this);
        }
        LsAnalyzer analyzer = new LsAnalyzer();
        analyzer.data = thread = new AnalyzeThread();
        thread.windows.add(this);
        analyzer.charset = "UTF-8";
        InputStreamWithProgress in;
        try {
            in = new InputStreamWithProgress(new FileInputStream(path));
        } catch (FileNotFoundException e) {
            throw new RuntimeException(e);
        }
        ProgressDialog dialog = new ProgressDialog(this, true, (int) file.length());
        analyzer.in = in;
        analyzer.finishRunnable = dialog::dispose;
        analyzer.start();
        dialog.setVisible(true);
    }

    void loadJsonNew(File fl) {
        ProgressDialog d = new ProgressDialog(this, true, (int) fl.length());
        new Thread(d::show).start();
        new Thread("ReadJson20") {
            @Override
            public void run() {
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
                        AnalyzeFrame.this.setTitle(TITLE);
                        new LoadWindow(AnalyzeFrame.this, fl);
                        return;
                    } else if (result == ReadJson20.READ_UNSUPPORTED_VERSION) {
                        d.dispose();
                        AnalyzeFrame.this.setTitle(TITLE);
                        JOptionPane.showMessageDialog(AnalyzeFrame.this, "不支持打开" + reader.version + "版本的JSON", TITLE, JOptionPane.ERROR_MESSAGE);
                        return;
                    }
                    progress.setVisible(false);
                    analyzeItem.setVisible(false);
                    pauseItem.setVisible(false);
                    cancelItem.setVisible(false);
                    exportItem.setVisible(true);
                    exportGzItem.setVisible(true);
                    newViewItem.setVisible(true);
                    if (thread != null) {
                        thread.windows.remove(AnalyzeFrame.this);
                    }
                    thread = new AnalyzeThread();
                    thread.windows.add(AnalyzeFrame.this);
                    finished = false;
                    thread.separator = reader.separator.charAt(0);
                    thread.items = reader.items;
                    thread.file = reader.path;
                    thread.finished = true;
                    if (!thread.items.isEmpty()) {
                        showDir = thread.items.get(0);
                        SwingUtilities.invokeLater(AnalyzeFrame.this::update);
                    }
                } catch (Throwable e) {
                    e.printStackTrace();
                    JOptionPane.showMessageDialog(AnalyzeFrame.this, "JSON错误: " + e, TITLE, JOptionPane.ERROR_MESSAGE);
                }
                d.dispose();
            }
        }.start();
    }

    public void analyze(File file) {
        /*
        analyzeItem.setEnabled(false);
        loadItem.setVisible(false);*/
        setTitle("分析文件夹 - " + file);
        analyzeItem.setVisible(false);
        exportItem.setVisible(true);
        exportGzItem.setVisible(true);
        if (thread != null) {
            thread.windows.remove(this);
        }
        thread = new AnalyzeThread();
        thread.windows.add(this);
        finished = false;
        thread.file = file.getPath();
        thread.start();
        showDir = null;
        pauseItem.setVisible(true);
        cancelItem.setVisible(true);
        newViewItem.setVisible(true);
    }

    void updateProgressLabel() {
        if (thread != null) {
            if (thread.finished || thread.cancelled) {
                int count = 0;
                List<FileItem> list = null;
                switch (mainTab.getSelectedIndex()) {
                    case 0:
                        count = filesModel.getRowCount();
                        list = filesModel.child;
                        break;
                    case 1:
                        count = bigFilesModel.getRowCount();
                        break;
                    case 2:
                        count = deepFilesModel.getRowCount();
                        break;
                    case 3:
                        count = searchModel.getRowCount();
                        list = searchModel.child;
                        break;
                    case 4:
                        count = timeSegmentModel.getRowCount();
                        break;
                }
                if (count == 0) {
                    progressLabel.setText("分析完成");
                } else {
                    String sizeStr = "";
                    if (list != null) {
                        count = 0;
                        long totalSize = 0;
                        boolean hasSize = false;
                        FileItem[] array;
                        array = list.toArray(EMPTY_FILE_ITEM);
                        for (FileItem item : array) {
                            if (CURRENT_DIR.contentEquals(item.name)) {
                                totalSize = item.size;
                                hasSize = true;
                            } else if (!UP_DIR.contentEquals(item.name)) {
                                if (!hasSize) {
                                    totalSize += item.size;
                                }
                                count++;
                            }
                        }
                        sizeStr = Utils2.formatSize(totalSize, true);
                    }
                    if (sizeStr.isEmpty()) {
                        progressLabel.setText(String.format("分析完成 %d个项目", count));
                    } else {
                        progressLabel.setText(String.format("分析完成 %d个项目 总大小%s", count, sizeStr));
                    }
                }
                if (!finished) {
                    finished = true;
                    progress.setVisible(false);
                    update();
                }
                if (finished) {
                    progress.setVisible(false);
                }
            } else {
                progressLabel.setText(String.format("当前第%1$d层(%2$d/%3$d个文件夹) 当前文件夹(%5$d/%6$d) %4$s", thread.currentDepth, thread.cdCurrent.get(),
                        thread.cdCount, thread.currentFile == null ? "" : thread.currentFile.toString(), thread.dirCurrent.get(), thread.dirCount));
            }
        }
    }

    void updateProgress(ActionEvent e) {
        if (thread != null) {
            progress.setVisible(!(thread.paused || thread.finished));
            updateProgressLabel();
            if (thread.cdCount > 0) {
                progress.setMaximum(thread.cdCount);
                progress.setValue(thread.cdCurrent.get());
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
        if (thread != null && this.thread.items != null) {
            FileItem[] items = null;
            switch (mainTab.getSelectedIndex()) {
                case 0:
                    updateTable(null);
                    break;
                case 1:
                    bigFilesTable.setEnabled(false);
                    items = thread.items.toArray(EMPTY_FILE_ITEM);
                    updateBigFiles(items);
                    break;
                case 2:
                    items = thread.items.toArray(EMPTY_FILE_ITEM);
                    updateDeepFiles(items);
                    break;
                case 3:
                    searchFilesExecutor.execute(searchFilesRunnable);
                    break;
                case 4:
                    updateTimeSegmentAsync();
                    break;
                case 5:
                    this.timeSegmentFileExecutor.execute(this.timeSegmentFileRunnable);
                    break;
            }
            if (items == null) {
                items = thread.items.toArray(EMPTY_FILE_ITEM);
            }
            synchronized (propertyDialogs) {
                for (PropertyDialog dialog : propertyDialogs) {
                    dialog.initProperty(this, dialog.item, items);
                }
            }
        }
    }

    void updateTable(String selectedItemName) {
        if (showDir == null) return;
        int row;
        int oldRow = -1;
        if (selectedItemName == null) {
            oldRow = row = filesTable.getSelectedRow();
            if (row != -1) {
                row = tableSorter.convertRowIndexToModel(row);
                selectedItemName = String.valueOf(filesModel.child.get(row).name);
            }
        }
        filesModel.separator = thread.separator;
        pathEditor.showPath(this, thread, showDir);
        filesPath.setText(Utils2.getPath(thread, showDir, true));
        filesModel.child.clear();

        FileItem temp;
        if (showDir.parent >= 0) {
            temp = new FileItem();
            FileItemGson.copy(temp, Utils2.getParent(thread, showDir));
            temp.name = UP_DIR;
            filesModel.child.add(temp);
        }

        ArrayList<FileItem> child = Utils2.getAllChild(thread, showDir);
        if (filterDir && filterFile) {
            filesModel.child.addAll(child);
        } else {
            filesModel.child.ensureCapacity(filesModel.child.size() + child.size());
            for (FileItem item : child) {
                boolean isDir = (item.flags & FileItem.DIR) == FileItem.DIR;
                if ((filterDir && isDir) || (filterFile && !isDir)) {
                    filesModel.child.add(item);
                }
            }
        }
        tableDataChangingSet.add(filesTable);
        filesTable.tableChanged(filesEvent);
        tableDataChangingSet.remove(filesTable);
        if (selectedItemName != null) {
            for (row = filesModel.child.size() - 1; row >= 0; row--) {
                if (selectedItemName.equals(String.valueOf(filesModel.child.get(row).name))) break;
            }
            if (row != -1) {
                row = tableSorter.convertRowIndexToView(row);
                filesTable.setRowSelectionInterval(row, row);
                if (row != oldRow) {
                    filesTable.scrollRectToVisible(filesTable.getCellRect(row, 1, true));
                }
            }
        }
        updateProgressLabel();
    }

    void updateBigFiles(FileItem[] items) {
        ArrayList<FileItem> sortedList;
        int includeIndex = showDir == null ? -1 : ArrayUtil.indexOf(items, showDir);
        if (showDir == null || showDir.parent < 0 || includeIndex < 0) {
            PriorityQueue<FileItem> queue = new PriorityQueue<>(BIG_FILES_COUNT + 1, COMPARATOR);
            for (FileItem item : items) {
                if ((item.flags & FileItem.TYPE_MASK) == FileItem.FILE) {
                    queue.add(item);
                    if (queue.size() > BIG_FILES_COUNT)
                        queue.poll();
                }
            }
            sortedList = new ArrayList<>(queue.size());
            while (!queue.isEmpty()) {
                sortedList.add(queue.poll());
            }
        } else {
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
            PriorityQueue<FileItem> queue = new PriorityQueue<>(BIG_FILES_COUNT + 1, COMPARATOR);
            for (int i = 0; i < itemsLen; i++) {
                if (!excluded[i]) {
                    FileItem item = items[i];
                    if ((item.flags & FileItem.TYPE_MASK) == FileItem.FILE) {
                        queue.add(item);
                        if (queue.size() > BIG_FILES_COUNT)
                            queue.poll();
                    }
                }
            }
            sortedList = new ArrayList<>(queue.size());
            while (!queue.isEmpty()) {
                sortedList.add(queue.poll());
            }
        }
        SwingUtilities.invokeLater(() -> {
            bigFilesModel.child = sortedList;
            bigFilesModel.separator = thread.separator;
            tableDataChangingSet.add(bigFilesTable);
            bigFilesTable.tableChanged(bigFilesEvent);
            tableDataChangingSet.remove(bigFilesTable);
            bigFilesTable.setEnabled(true);
            updateProgressLabel();
        });
    }

    void updateDeepFiles(FileItem[] items) {
        ArrayList<FileItem> itemList;
        int includeIndex = showDir == null ? -1 : ArrayUtil.indexOf(items, showDir);
        if (showDir == null || showDir.parent < 0 || includeIndex < 0) {
            if (items.length > DEEP_FILES_COUNT) {
                FileItem[] newItems = new FileItem[DEEP_FILES_COUNT];
                System.arraycopy(items, items.length - DEEP_FILES_COUNT, newItems, 0, DEEP_FILES_COUNT);
                itemList = new ArrayList<>(new ArrayWrapper<>(newItems));
            } else {
                itemList = new ArrayList<>(new ArrayWrapper<>(items));
            }
        } else {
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
            int addedCount = 0;
            itemList = new ArrayList<>(DEEP_FILES_COUNT);
            for (int i = itemsLen - 1; i >= 0 && addedCount < DEEP_FILES_COUNT; i--) {
                if (!excluded[i]) {
                    addedCount++;
                    itemList.add(items[i]);
                }
            }
            itemList.trimToSize();
        }
        deepFilesModel.child = itemList;
        deepFilesModel.separator = thread.separator;
        tableDataChangingSet.add(deepFilesTable);
        deepFilesTable.tableChanged(deepFilesEvent);
        tableDataChangingSet.remove(deepFilesTable);
        updateProgressLabel();
    }

    void updateSearchFiles() {
        if (thread == null) return;
        FileItem[] items = thread.items.toArray(EMPTY_FILE_ITEM);
        ArrayList<FileItem> itemList = new ArrayList<>(showDir == null ? 0 : items.length);
        int includeIndex = showDir == null ? -1 : ArrayUtil.indexOf(items, showDir);
        if (searchKey != null) {
            final boolean filterFile = this.filterFile;
            final boolean filterDir = this.filterDir;
            if (showDir == null || showDir.parent < 0 || includeIndex < 0) {
                if (!searchKey.isEmpty()) {
                    for (FileItem item : items) {
                        if (StringCache.getLow(item.name).contains(searchKey)) {
                            boolean isDir = (item.flags & FileItem.DIR) == FileItem.DIR;
                            if ((filterDir && isDir) || (filterFile && !isDir)) {
                                itemList.add(item);
                            }
                        }
                    }
                } else if (filterFile || filterDir) {
                    for (FileItem item : items) {
                        boolean isDir = (item.flags & FileItem.DIR) == FileItem.DIR;
                        if ((filterDir && isDir) || (filterFile && !isDir)) {
                            itemList.add(item);
                        }
                    }
                } else {
                    itemList.addAll(new ArrayWrapper<>(items));
                }
            } else {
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
                if (!searchKey.isEmpty()) {
                    for (int i = 0; i < itemsLen; i++) {
                        if (!excluded[i]) {
                            FileItem item = items[i];
                            if (StringCache.getLow(item.name).contains(searchKey)) {
                                boolean isDir = (item.flags & FileItem.DIR) == FileItem.DIR;
                                if ((filterDir && isDir) || (filterFile && !isDir)) {
                                    itemList.add(item);
                                }
                            }
                        }
                    }
                } else if (filterFile || filterDir) {
                    for (int i = 0; i < itemsLen; i++) {
                        if (!excluded[i]) {
                            FileItem item = items[i];
                            boolean isDir = (item.flags & FileItem.DIR) == FileItem.DIR;
                            if ((filterDir && isDir) || (filterFile && !isDir)) {
                                itemList.add(item);
                            }
                        }
                    }
                } else {
                    for (int i = 0; i < itemsLen; i++) {
                        if (!excluded[i]) {
                            itemList.add(items[i]);
                        }
                    }
                }
            }
        }
        SwingUtilities.invokeLater(() -> {
            searchModel.child = itemList;
            searchModel.separator = thread.separator;
            tableDataChangingSet.add(searchTable);
            searchTable.tableChanged(searchEvent);
            tableDataChangingSet.remove(searchTable);
            updateProgressLabel();
        });
    }

    void setTimeSegmentParams() {
        this.timeSegmentAnalyzer.setSegment(this.timeSegmentCombo.getSelectedIndex());
        this.timeSegmentTable.clearSelection();
    }

    void updateTimeSegmentAsync() {
        this.timeSegmentAnalyzer.setShowDir(this.showDir);
        this.timeSegmentAnalyzer.setItemList(this.thread.items);
        timeSegmentAnalyzeExecutor.execute(timeSegmentAnalyzer);
    }

    @Override // lll69.analyze.v2.TimeSegmentAnalyzer.Callback
    public void onTimeSegmentUpdated(Collection<TimeSegmentAnalyzer.TimeSegmentStatItem> newList) {
        SwingUtilities.invokeLater(() -> {
            timeSegmentUpdated(newList);
        });
    }

    void timeSegmentUpdated(Collection<TimeSegmentAnalyzer.TimeSegmentStatItem> newList) {
        int row = timeSegmentTable.getSelectedRow(), oldRow = row;
        if (row != -1) row = timeSegmentSorter.convertRowIndexToModel(row);
        ArrayList<TimeSegmentAnalyzer.TimeSegmentStatItem> itemList = this.timeSegmentItems;
        itemList.clear();
        itemList.addAll(newList);
        tableDataChangingSet.add(timeSegmentTable);
        timeSegmentTable.tableChanged(timeSegmentEvent);
        tableDataChangingSet.remove(timeSegmentTable);
        int len = itemList.size();
        if (this.scrollToTimeSegment != 0) {
            long scrollToTimeSegment = this.scrollToTimeSegment;
            this.scrollToTimeSegment = 0;
            for (int i = 0; i < len; i++) {
                if (itemList.get(i).startDate == scrollToTimeSegment) {
                    row = i;
                    break;
                }
            }
        }
        if (row != -1 && row < len) {
            row = timeSegmentSorter.convertRowIndexToView(row);
            timeSegmentTable.setRowSelectionInterval(row, row);
            if (row != oldRow) {
                timeSegmentTable.scrollRectToVisible(timeSegmentTable.getCellRect(row, 1, true));
            }
        }
    }

    void updateTimeSegmentFiles() {
        if (this.showTimeSegment == null) {
            return;
        }
        long startTime = this.showTimeSegment.startDate;
        long endTime = this.showTimeSegment.endDate;
        FileItem showDir = this.showDir;
        FileItem[] items = (FileItem[]) this.thread.items.toArray(EMPTY_FILE_ITEM);
        ArrayList<FileItem> itemList = new ArrayList<>(showDir == null ? 0 : items.length);
        int includeIndex = showDir == null ? -1 : ArrayUtil.indexOf(items, showDir);
        if (showDir == null || showDir.parent < 0 || includeIndex < 0) {
            for (FileItem item : items) {
                long lastModified = item.lastModified;
                if (lastModified != 0 && lastModified >= startTime && lastModified <= endTime && (item.flags & 3) == 0) {
                    itemList.add(item);
                }
            }
        } else {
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
            for (int i2 = 0; i2 < itemsLen; i2++) {
                if (!excluded[i2]) {
                    FileItem item2 = items[i2];
                    long lastModified2 = item2.lastModified;
                    if (lastModified2 != 0 && lastModified2 >= startTime && lastModified2 <= endTime && (item2.flags & 3) == 0) {
                        itemList.add(item2);
                    }
                }
            }
        }
        SwingUtilities.invokeLater(() -> {
            this.timeSegmentFilesModel.child = itemList;
            this.timeSegmentFilesModel.separator = this.thread.separator;
            tableDataChangingSet.add(timeSegmentFilesTable);
            this.timeSegmentFilesTable.tableChanged(this.timeSegmentFilesEvent);
            tableDataChangingSet.remove(timeSegmentFilesTable);
        });
    }

    void scrollItemIntoView(JTable table, RowSorterEvent e) {
        if (e.getType() == RowSorterEvent.Type.SORTED) {
            if (tableDataChangingSet.contains(table)) return;
            int oldRow = table.getSelectedRow();
            if (oldRow != -1) {
                int row = e.convertPreviousRowIndexToModel(oldRow);
                if (row != -1 && row < table.getRowCount()) {
                    row = e.getSource().convertRowIndexToView(row);
                    if (row != oldRow) {
                        table.scrollRectToVisible(table.getCellRect(row, 1, true));
                    }
                }
            }
        }
    }

    void search() {
        String newSearchKey = searchField.getText();
        if (newSearchKey != null) newSearchKey = newSearchKey.toLowerCase(Locale.ENGLISH);
        if ((newSearchKey != null && !newSearchKey.isEmpty())) {
            searchKey = newSearchKey;
            searchFilesExecutor.execute(searchFilesRunnable);
        } else if (searchKey != null) {
            searchKey = null;
            searchFilesExecutor.execute(searchFilesRunnable);
        } else {
            if (JOptionPane.showConfirmDialog(this, "是否要展示全部文件？", TITLE, JOptionPane.YES_NO_OPTION)
                    == JOptionPane.YES_OPTION) {
                searchKey = "";
                searchFilesExecutor.execute(searchFilesRunnable);
            }
        }
    }

    void onTableClick() {
        int row = filesTable.getSelectedRow();
        if (row == -1) return;
        FileItem item = filesModel.child.get(tableSorter.convertRowIndexToModel(row));
        if ((item.flags & FileItem.TYPE_MASK) == FileItem.DIR) {
            if (CURRENT_DIR.contentEquals(item.name)) {
                new OpenFileThread(this, showDir, thread).start();
            } else {
                String selectedItemName = "";
                if (UP_DIR.contentEquals(item.name)) {
                    selectedItemName = String.valueOf(showDir.name);
                    showDir = Utils2.getParent(thread, showDir);
                } else {
                    showDir = item;
                }
                updateTable(selectedItemName);
            }
        } else {
            new OpenFileThread(this, item, thread).start();
        }
    }

    AnalyzeFrame showNewWindow(FileItem showDir) {
        AnalyzeFrame window = newWindow();
        window.showDir = showDir;
        window.updateTable(null);
        return window;
    }

    void onTableClick(JTable table, TableModel model, Sorter sorter) {
        int row = table.getSelectedRow();
        if (row == -1) return;
        FileItem item = model.child.get(sorter.convertRowIndexToModel(row));
        FileItem parent = Utils2.getParent(thread, item);
        if (parent == null) return;
        //mainTab.setSelectedIndex(0);
        AnalyzeFrame window = showNewWindow(parent);
        row = window.filesModel.child.indexOf(item);
        row = window.tableSorter.convertRowIndexToView(row);
        window.filesTable.setRowSelectionInterval(row, row);
        window.filesTable.scrollRectToVisible(window.filesTable.getCellRect(row, 1, true));
    }

    void onTimeSegmentTableClick() {
        int row = timeSegmentTable.getSelectedRow();
        if (row == -1) return;
        TimeSegmentAnalyzer.TimeSegmentStatItem item = this.timeSegmentItems.get(this.timeSegmentSorter.convertRowIndexToModel(row));
        this.showTimeSegment = item;
        this.mainTab.setEnabledAt(5, true);
        String startString = formatDate(item.startDate);
        String endString = formatDate(item.endDate);
        this.mainTab.setTitleAt(5, (!startString.equals(endString) ? startString + '~' + endString : startString) + " 文件");
        this.mainTab.setSelectedIndex(5);
        update();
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
            progress.setVisible(false);
        }
    }

    void resume() {
        if (thread != null && thread.paused) {
            thread.paused = false;
            progress.setVisible(true);
        }
    }

    void cancel() {
        if (thread != null) {
            thread.cancelling = true;
            thread.paused = true;
            thread.interrupt();
        }
    }

    void stopExecutors() {
        searchFilesExecutor.shutdownNow();
        timeSegmentAnalyzeExecutor.shutdownNow();
        timeSegmentFileExecutor.shutdownNow();
    }

    public static void setLookAndFeel(Object lookAndFeel) {
        try {
            if (lookAndFeel instanceof LookAndFeel) {
                UIManager.setLookAndFeel((LookAndFeel) lookAndFeel);
            } else {
                UIManager.setLookAndFeel(lookAndFeel.toString());
            }
            FontScale.applyScale();
        } catch (Throwable e) {
            e.printStackTrace();
        }
    }

    public static void main(String[] args) {
        setLookAndFeel(UIManager.getSystemLookAndFeelClassName());
        new AnalyzeFrame().setVisible(true);
    }

    void checkGson() {
        try {
            Class.forName(Gson.class.getCanonicalName());
        } catch (ClassNotFoundException | NoClassDefFoundError e) {
            e.printStackTrace();
            JOptionPane.showMessageDialog(this, "没有 GSON，无法打开或保存 JSON 文件");
        }
    }

    @Override
    public void onItemClick(FileItem item, FileItem nextItem) {
        mainTab.setSelectedIndex(0);
        showDir = item;
        updateTable(nextItem == null ? null : String.valueOf(nextItem.name));
        filesTable.requestFocus();
    }

    public static void addMouseAndKeyListener(JComponent component, Runnable run) {
        component.addMouseListener(new MouseAdapter() {
            @Override
            public void mouseClicked(MouseEvent e) {
                if (e.getButton() == MouseEvent.BUTTON1 && e.getClickCount() % 2 == 0) {
                    run.run();
                }
            }
        });
        component.addKeyListener(new KeyAdapter() {
            @Override
            public void keyPressed(KeyEvent e) {
                if (e.getKeyCode() == KeyEvent.VK_ENTER) {
                    e.consume();
                    run.run();
                }
            }
        });
    }

    String formatDate(long date) {
        synchronized (dateCache) {
            dateCache.setTime(date);
            return dateFormat.format(dateCache);
        }
    }

    String formatDateTime(long date) {
        synchronized (dateCache) {
            dateCache.setTime(date);
            return dateTimeFormat.format(dateCache);
        }
    }

    @Override
    public void onFontScaleChange() {
        int rowHeight = Math.round(16 * FontScale.scale * FontScale.tableRowScale);
        filesTable.setRowHeight(rowHeight);
        bigFilesTable.setRowHeight(rowHeight);
        deepFilesTable.setRowHeight(rowHeight);
        searchTable.setRowHeight(rowHeight);
        timeSegmentTable.setRowHeight(rowHeight);
        timeSegmentFilesTable.setRowHeight(rowHeight);
    }

    @Override
    public void dispose() {
        super.dispose();
        disposed = true;
        progressTimer.stop();
        if (thread != null) {
            thread.windows.remove(AnalyzeFrame.this);
            if (thread.windows.size() <= 0) {
                cancel();
            }
        }
        stopExecutors();
        for (Object propDialog : propertyDialogs.toArray()) {
            ((PropertyDialog) propDialog).dispose();
        }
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
                    return Utils2.formatSize(item.size, true);
                case 4:
                    long lastModified = item.lastModified;
                    if (lastModified == 0) {
                        return "";
                    }
                    return formatDateTime(lastModified);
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
                            return separator == '\\' ? "文件链接" : "链接";
                        case FileItem.DIR_LINK:
                            return separator == '\\' ? "文件夹链接" : "链接";
                    }
                    break;
                case 1:
                    return String.valueOf(item.name) + (((item.flags & FileItem.TYPE_MASK) == FileItem.DIR) ? thread.separator : "");
                case 2:
                    return item.size;
                case 3:
                    return item.depth;
                case 4:
                    return item.lastModified;
            }
            return null;
        }

        @Override
        public Object getValueAt(int rowIndex, int columnIndex) {
            return getValueStrAt(rowIndex, columnIndex);
        }
    }

    static class TimeSegmentStatItem {
        long startDate;
        long endDate;
        long size;
        int childCount;
    }

    class TimeSegmentTableModel extends AbstractTableModel {
        ArrayList<TimeSegmentAnalyzer.TimeSegmentStatItem> child = new ArrayList<>();

        @Override
        public int getRowCount() {
            return child.size();
        }

        @Override
        public int getColumnCount() {
            return columnNamesTimeSegment.length;
        }

        @Override
        public String getColumnName(int column) {
            return columnNamesTimeSegment[column];
        }

        public Object getValueStrAt(int rowIndex, int columnIndex) {
            TimeSegmentAnalyzer.TimeSegmentStatItem item = child.get(rowIndex);
            switch (columnIndex) {
                case 0:
                    return formatDate(item.startDate);
                case 1:
                    return formatDate(item.endDate);
                case 2:
                    return Utils2.formatSize(item.size, true);
            }
            return getValueObjAt(rowIndex, columnIndex);
        }

        public Object getValueObjAt(int rowIndex, int columnIndex) {
            TimeSegmentAnalyzer.TimeSegmentStatItem item = child.get(rowIndex);
            switch (columnIndex) {
                case 0:
                    return item.startDate;
                case 1:
                    return item.endDate;
                case 2:
                    return item.size;
                case 3:
                    return item.childCount;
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
            setComparator(2, COMPARATOR_LONG);
            setComparator(3, (Short o1, Short o2) -> o1.compareTo(o2));
            setComparator(4, COMPARATOR_LONG);
        }

        @Override
        public void setModel(TableModel model) {
            super.setModel(model);
            setModelWrapper(new DefaultRowSorter.ModelWrapper<TableModel, Integer>() {
                @Override
                public TableModel getModel() {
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

    static class TimeSegmentSorter extends TableRowSorter<TimeSegmentTableModel> {
        public TimeSegmentSorter(TimeSegmentTableModel model) {
            super(model);
            setComparator(0, COMPARATOR_LONG);
            setComparator(1, COMPARATOR_LONG);
            setComparator(2, COMPARATOR_LONG);
            setComparator(3, (Integer o1, Integer o2) -> Integer.compare(o1, o2));
        }

        @Override
        public void setModel(TimeSegmentTableModel model) {
            super.setModel(model);
            setModelWrapper(new DefaultRowSorter.ModelWrapper<TimeSegmentTableModel, Integer>() {
                @Override
                public TimeSegmentTableModel getModel() {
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
