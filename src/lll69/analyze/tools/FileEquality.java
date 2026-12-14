package lll69.analyze.tools;

import lll69.analyze.ui.FontScale;
import lll69.analyze.ui.FontScaleListener;

import java.awt.*;
import java.awt.datatransfer.DataFlavor;
import java.awt.datatransfer.Transferable;
import java.awt.event.ActionEvent;
import java.awt.event.ActionListener;
import java.awt.event.KeyAdapter;
import java.awt.event.KeyEvent;
import java.io.File;
import java.io.FileInputStream;
import java.io.InputStream;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.HashMap;
import java.util.List;

import javax.swing.*;
import javax.swing.table.AbstractTableModel;

public class FileEquality extends JFrame implements ActionListener, FontScaleListener {
    public static final int BUFFER_SIZE = 1048576;
    public static final String ADD_CMD = "add", REMOVE_CMD = "remove", VERIFY_CMD = "verify", CANCEL_CMD = "cancel", PROGRESS_CMD = "progress";
    public static final String CHOOSE_FILE = "选择文件";

    public static final int NOT_END = Integer.MAX_VALUE;
    public static final int END_UNKNOWN = Integer.MIN_VALUE;
    public static final int END_ERROR = -2;
    public static final int END_CANCEL = -1;
    public static final int END_READ = 0;
    public static final int END_SIZE_NOT_EQUAL = 1;
    public static final int END_NOT_EQUAL = 2;

    private JPanel mainPanel, tablePanel, bottomPanel, buttonsPanel;
    private JProgressBar progressBar;
    private JLabel resultLabel;
    private ArrayList<File> fileList;
    private TModel tableModel;
    private JTable filesTable;
    private JButton addButton, verifyButton, removeButton;
    volatile EqualityThread currentThread;
    volatile Timer updateTimer;

    public FileEquality() {
        super("文件内容一致判断");
        fileList = new ArrayList<>();
        tableModel = new TModel();
        setSize(768, 512);
        setLocationByPlatform(true);
        setDefaultCloseOperation(DISPOSE_ON_CLOSE);
        initComponents();
        onFontScaleChange();
    }

    private void addFiles(List<File> filesList) {
        int size;
        if (filesList == null || (size = filesList.size()) == 0) return;
        File[] files = new File[size];
        for (int i = 0; i < size; i++) files[i] = filesList.get(i).getAbsoluteFile();
        int firstRow = fileList.size();
        int lastRow = firstRow - 1;
        for (File file : files) {
            if (file.isFile() && !fileList.contains(file)) {
                fileList.add(file);
                lastRow++;
            }
        }
        if (firstRow <= lastRow) {
            tableModel.fireTableRowsInserted(firstRow, lastRow);
            filesTable.getSelectionModel().setSelectionInterval(firstRow, lastRow);
        } else if (size == 1) {
            int index = fileList.indexOf(files[0]);
            if (index != -1) {
                filesTable.getSelectionModel().setSelectionInterval(index, index);
            }
        } else {// if (size >= 2)
            JOptionPane.showMessageDialog(this, "文件已存在！");
        }
    }

    private void removeSelectedFile() {
        ListSelectionModel selectionModel = filesTable.getSelectionModel();
        final int rowStart = selectionModel.getMinSelectionIndex();
        final int rowEnd = selectionModel.getMaxSelectionIndex();
        if (rowStart != -1 && rowEnd != -1 && rowStart <= rowEnd) {
            fileList.subList(rowStart, rowEnd + 1).clear();
            tableModel.fireTableRowsDeleted(rowStart, rowEnd);
        }
    }

    private void initComponents() {
        mainPanel = new JPanel(new BorderLayout());
        add(mainPanel);
        tablePanel = new JPanel(new BorderLayout());
        mainPanel.add(new JScrollPane(tablePanel), BorderLayout.CENTER);
        filesTable = new JTable(tableModel);
        tablePanel.add(filesTable.getTableHeader(), BorderLayout.NORTH);
        tablePanel.add(filesTable);
        filesTable.addKeyListener(new KeyAdapter() {
            @Override
            public void keyPressed(KeyEvent e) {
                if (e.getKeyCode() == KeyEvent.VK_DELETE) {
                    removeSelectedFile();
                    e.consume();
                }
            }
        });
        bottomPanel = new JPanel(new GridLayout(0, 1));
        mainPanel.add(bottomPanel, BorderLayout.SOUTH);
        buttonsPanel = new JPanel(new GridLayout(1, 0));
        bottomPanel.add(buttonsPanel);
        addButton = new JButton("添加文件");
        addButton.setActionCommand(ADD_CMD);
        addButton.addActionListener(this);
        buttonsPanel.add(addButton);
        removeButton = new JButton("从列表中删除");
        removeButton.setEnabled(false);
        removeButton.setActionCommand(REMOVE_CMD);
        removeButton.addActionListener(this);
        buttonsPanel.add(removeButton);
        filesTable.getSelectionModel().addListSelectionListener(e -> {
            removeButton.setEnabled(filesTable.getSelectionModel().getMinSelectionIndex() != -1);
        });
        verifyButton = new JButton("校验内容是否一致");
        verifyButton.setActionCommand(VERIFY_CMD);
        verifyButton.addActionListener(this);
        buttonsPanel.add(verifyButton);
        progressBar = new JProgressBar();
        bottomPanel.add(progressBar);
        resultLabel = new JLabel();
        bottomPanel.add(resultLabel);
        mainPanel.setTransferHandler(new TransferHandler() {
            @Override
            public boolean canImport(JComponent comp, DataFlavor[] transferFlavors) {
                for (DataFlavor flavor : transferFlavors) {
                    if (DataFlavor.javaFileListFlavor.equals(flavor)) return true;
                }
                return false;
            }

            @Override
            @SuppressWarnings("unchecked")
            public boolean importData(JComponent comp, Transferable t) {
                try {
                    addFiles((List<File>) t.getTransferData(DataFlavor.javaFileListFlavor));
                } catch (Throwable ignored) {
                }
                return false;
            }
        });
    }

    void finish() {
        resetVerifyButton();
        String result = null;
        switch (currentThread.finishReason) {
            case END_UNKNOWN:
                JOptionPane.showMessageDialog(this, result = "未知错误！", "错误", JOptionPane.ERROR_MESSAGE);
                break;
            case END_ERROR:
                if (currentThread.lastError instanceof ArrayIndexOutOfBoundsException && "0".equals(currentThread.lastError.getMessage())) {
                    JOptionPane.showMessageDialog(this, "请选择文件！", "错误", JOptionPane.ERROR_MESSAGE);
                } else {
                    JOptionPane.showMessageDialog(this, result = String.format("第 %d 个文件错误：%s", currentThread.errorFileIndex + 1, String.valueOf(currentThread.lastError)));
                }
                break;
            case END_SIZE_NOT_EQUAL:
                JOptionPane.showMessageDialog(this, result = String.format("第 %d 个文件大小不同！", currentThread.errorFileIndex + 1), "校验失败", JOptionPane.ERROR_MESSAGE);
                filesTable.getSelectionModel().setSelectionInterval(currentThread.errorFileIndex, currentThread.errorFileIndex);
                break;
            case END_NOT_EQUAL:
                JOptionPane.showMessageDialog(this, result = String.format("第 %d 个文件 0x%x 位置的内容不同！", currentThread.errorFileIndex + 1, currentThread.errorFilePos), "校验失败", JOptionPane.ERROR_MESSAGE);
                filesTable.getSelectionModel().setSelectionInterval(currentThread.errorFileIndex, currentThread.errorFileIndex);
                break;
            case END_READ:
                JOptionPane.showMessageDialog(this, result = "文件一致！");
                break;
        }
        if (result != null) resultLabel.setText(result);
    }

    private void resetVerifyButton() {
        setDefaultCloseOperation(DISPOSE_ON_CLOSE);
        if (updateTimer != null) {
            actionPerformed(new ActionEvent(updateTimer, 0, PROGRESS_CMD));
            updateTimer.stop();
        }
        addButton.setEnabled(true);
        filesTable.setEnabled(true);
        verifyButton.setText("校验内容是否一致");
        verifyButton.setActionCommand(VERIFY_CMD);
    }

    @Override
    public void actionPerformed(ActionEvent e) {
        switch (e.getActionCommand()) {
            case ADD_CMD: {
                String fileStr = JOptionPane.showInputDialog(this, "输入文件路径", CHOOSE_FILE);
                if (fileStr == null)
                    return;
                else if (fileStr.length() == 0 || CHOOSE_FILE.equals(fileStr)) {
                    File[] files = FileChooserUtil.openMultiFileChooser(this);
                    addFiles(files == null ? null : Arrays.asList(files));
                } else {
                    fileStr = new File(fileStr).getAbsolutePath();
                    File file = new File(fileStr);
                    if (!file.exists()) {
                        JOptionPane.showMessageDialog(this, "文件不存在！", "错误", JOptionPane.ERROR_MESSAGE);
                        return;
                    } else if (file.isDirectory()) {
                        JOptionPane.showMessageDialog(this, "选择了文件夹！", "错误", JOptionPane.ERROR_MESSAGE);
                        return;
                    }
                    int row = fileList.size();
                    fileList.add(file);
                    tableModel.fireTableRowsInserted(row, row);
                }
                break;
            }
            case REMOVE_CMD:
                removeSelectedFile();
                break;
            case VERIFY_CMD:
                if (currentThread == null || currentThread.finishReason != NOT_END) {
                    if (fileList.isEmpty()) {
                        JOptionPane.showMessageDialog(this, "请选择文件！", "错误", JOptionPane.ERROR_MESSAGE);
                        break;
                    } else if (fileList.size() == 1) {
                        JOptionPane.showMessageDialog(this, "请选择 2 个或更多文件！", "错误", JOptionPane.ERROR_MESSAGE);
                        break;
                    }

                    setDefaultCloseOperation(DO_NOTHING_ON_CLOSE);
                    resultLabel.setText("");
                    addButton.setEnabled(false);
                    filesTable.getSelectionModel().setSelectionInterval(-1, -1);
                    filesTable.setEnabled(false);
                    removeButton.setEnabled(false);
                    verifyButton.setText("取消");
                    verifyButton.setActionCommand(CANCEL_CMD);
                    currentThread = new EqualityThread();
                    currentThread.start();
                    updateTimer = new Timer(10, this);
                    updateTimer.setActionCommand(PROGRESS_CMD);
                    updateTimer.start();
                }
                break;
            case CANCEL_CMD:
                if (currentThread != null) {
                    currentThread.stopRun();
                }
                break;
            case PROGRESS_CMD:
                EqualityThread thread = currentThread;
                if (thread != null) {
                    long max = thread.maxFileSize, progress = thread.progress;
                    while (max > Integer.MAX_VALUE) {
                        max >>= 1;
                        progress >>= 1;
                    }
                    progressBar.setMaximum((int) max);
                    progressBar.setValue((int) progress);
                }
                break;
        }
    }

    @Override
    public void onFontScaleChange() {
        int rowHeight = Math.round(16 * FontScale.scale * FontScale.tableRowScale);
        filesTable.setRowHeight(rowHeight);
    }

    private class TModel extends AbstractTableModel {
        final HashMap<File, Long> fileLengthMap = new HashMap<>();

        public TModel() {
            addTableModelListener(e -> fileLengthMap.clear());
        }

        @Override
        public int getRowCount() {
            return fileList.size();
        }

        @Override
        public int getColumnCount() {
            return 4;
        }

        @Override
        public String getColumnName(int columnIndex) {
            switch (columnIndex) {
                case 0:
                    return "序号";
                case 1:
                    return "文件路径";
                case 2:
                    return "大小";
                case 3:
                    return "大小(B)";
            }
            return null;
        }

        @Override
        public Class<?> getColumnClass(int columnIndex) {
            switch (columnIndex) {
                case 0:
                    return Integer.class;
                case 1:
                case 2:
                    return String.class;
                case 3:
                    return Long.class;
            }
            return Object.class;
        }

        @Override
        public boolean isCellEditable(int rowIndex, int columnIndex) {
            return columnIndex == 1;
        }

        @Override
        public Object getValueAt(int rowIndex, int columnIndex) {
            switch (columnIndex) {
                case 0:
                    return rowIndex + 1;
                case 1:
                    return fileList.get(rowIndex).getPath();
                case 2: {
                    File file = fileList.get(rowIndex);
                    Long len = fileLengthMap.get(file);
                    if (len == null) {
                        len = file.length();
                        fileLengthMap.put(file, len);
                    }
                    return SizeUtil.formatSize(len);
                }
                case 3: {
                    File file = fileList.get(rowIndex);
                    Long len = fileLengthMap.get(file);
                    if (len == null) {
                        len = file.length();
                        fileLengthMap.put(file, len);
                    }
                    return len;
                }
            }
            return null;
        }

        @Override
        public void setValueAt(Object aValue, int rowIndex, int columnIndex) {
            if (columnIndex == 1) {
                File file = new File(String.valueOf(aValue));
                if (file.isFile()) {
                    fileList.set(rowIndex, file);
                    fireTableRowsUpdated(rowIndex, rowIndex);
                }
            }
        }
    }

    private final class EqualityThread extends Thread {
        volatile boolean run = true;
        private final ArrayList<File> fileList;
        volatile long progress, maxFileSize;
        volatile Throwable lastError;
        volatile int errorFileIndex;
        volatile long errorFilePos;
        volatile int finishReason = NOT_END;

        public EqualityThread() {
            fileList = new ArrayList<>(FileEquality.this.fileList);
        }

        void stopRun() {
            run = false;
        }

        @Override
        public void run() {
            long progress = 0;
            final File[] files = fileList.toArray(new File[0]);
            final int len = files.length;
            final FileInputStream[] ins = new FileInputStream[len];
            int i = -1;
            try {
                long maxFileSize = -1;
                for (i = 0; i < len; i++) {
                    File file = files[i];
                    maxFileSize = Math.max(maxFileSize, file.length());
                    ins[i] = new FileInputStream(file);
                }
                this.maxFileSize = maxFileSize;
                byte[] buffer = new byte[BUFFER_SIZE], template = new byte[BUFFER_SIZE];
                int minRead, maxRead;
                loop:
                do {
                    int read = ins[i = 0].read(template);
                    minRead = maxRead = read;
                    for (i = 1; i < len && minRead != -1 && minRead == maxRead && run; i++) {
                        read = ins[i].read(buffer);
                        minRead = Math.min(read, minRead);
                        maxRead = Math.max(read, maxRead);
                        if (minRead != -1 && minRead == maxRead && run) {
                            for (int j = 0; j < minRead; j++) {
                                if (template[j] != buffer[j]) {
                                    errorFileIndex = i;
                                    errorFilePos = progress + j;
                                    finishReason = END_NOT_EQUAL;
                                    break loop;
                                }
                            }
                        }
                    }
                    this.progress = (progress += read);
                } while (minRead != -1 && minRead == maxRead && run);
                if (finishReason != END_NOT_EQUAL) {
                    if (!run) {
                        finishReason = END_CANCEL;
                    } else if (minRead != maxRead) {
                        finishReason = END_SIZE_NOT_EQUAL;
                    } else if (minRead == -1) {
                        finishReason = END_READ;
                    } else {
                        finishReason = END_UNKNOWN;
                    }
                }
            } catch (Exception e) {
                finishReason = END_ERROR;
                lastError = e;
                errorFileIndex = i;
            } finally {
                for (InputStream in : ins) {
                    if (in != null) {
                        try {
                            in.close();
                        } catch (Exception e) {
                            lastError = e;
                        }
                    }
                }
            }

            SwingUtilities.invokeLater(FileEquality.this::finish);
        }
    }
}
