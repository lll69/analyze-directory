package lll69.analyze.v2;

import java.awt.*;
import java.awt.datatransfer.Clipboard;
import java.awt.datatransfer.StringSelection;
import java.awt.event.ActionEvent;
import java.awt.event.ActionListener;
import java.io.File;
import java.util.ArrayList;

import javax.swing.*;
import javax.swing.event.PopupMenuEvent;
import javax.swing.event.PopupMenuListener;

public class PathEditor extends JPanel implements ActionListener {
    private final JPanel buttonPanel;
    private AnalyzeFrame frame;
    private AnalyzeThread thread;
    private ArrayList<FileItem> pathCache = new ArrayList<>();
    private ArrayList<FileItem> pathSegments = new ArrayList<>();
    private final ArrayList<JButton> buttons = new ArrayList<>();
    private FileItem lastItem;
    private OnItemClickListener listener;

    public PathEditor() {
        super(new PathLayout());
        buttonPanel = new JPanel(null);
        buttonPanel.setLayout(new BoxLayout(buttonPanel, BoxLayout.X_AXIS));
        add(buttonPanel);
    }

    private JButton newButton(int index) {
        JButton button = new JButton();
        button.setFocusable(false);
        button.setActionCommand(String.valueOf(index));
        button.addActionListener(this);
        generateCopyPathMenu(button);
        return button;
    }

    public void setListener(OnItemClickListener listener) {
        this.listener = listener;
    }

    public void showPath(AnalyzeFrame frame, AnalyzeThread thread, FileItem item) {
        if (lastItem == item) {
            return;
        }
        this.frame = frame;
        this.thread = thread;
        lastItem = item;
        ArrayList<FileItem> segments = pathCache;
        do {
            segments.add(0, item);
            item = Utils2.getParent(thread, item);
        } while (item != null);

        int segmentSize = segments.size();
        int buttonSize = buttons.size();
        while (buttonSize > segmentSize) {
            JButton button = buttons.remove(--buttonSize);
            buttonPanel.remove(button);
        }
        while (buttonSize < segmentSize) {
            JButton button = newButton(buttonSize++);
            buttonPanel.add(button);
            buttons.add(button);
        }

        String firstText = thread.file;
        if (firstText.isEmpty() || firstText.charAt(firstText.length() - 1) != thread.separator) {
            firstText += thread.separator;
        }
        buttons.get(0).setText(firstText);
        for (int i = 1; i < segmentSize; i++) {
            buttons.get(i).setText(StringCache.get(segments.get(i).name) + thread.separator);
        }

        (pathCache = pathSegments).clear();
        pathSegments = segments;
        revalidate();
        repaint();
    }

    @Override
    public void actionPerformed(ActionEvent e) {
        int index = Integer.parseInt(e.getActionCommand());
        FileItem item = pathSegments.get(index);
        FileItem nextItem = null;
        if (index + 1 < pathSegments.size()) {
            nextItem = pathSegments.get(index + 1);
        }
        if (listener != null) {
            listener.onItemClick(item, nextItem);
        }
    }

    void generateCopyPathMenu(JButton component) {
        JPopupMenu pm = new JPopupMenu();
        component.setComponentPopupMenu(pm);
        final JMenuItem openNewItem = pm.add("在新窗口中打开");
        openNewItem.setActionCommand("openNew");
        final JMenuItem pathItem = pm.add("复制完整路径");
        pathItem.setActionCommand("path");
        final JMenuItem pathItemAlternative = pm.add(String.format("以\"%c\"分隔符复制完整路径", File.separatorChar));
        pathItemAlternative.setActionCommand("pathAlternative");
        final JMenuItem pathBeginItem = pm.add("复制此处之后的路径");
        pathBeginItem.setActionCommand("pathBegin");
        final JMenuItem pathBeginItemAlternative = pm.add(String.format("以\"%c\"分隔符复制此处之后的路径", File.separatorChar));
        pathBeginItemAlternative.setActionCommand("pathBeginAlternative");
        final JMenuItem nameItem = pm.add("复制文件名");
        nameItem.setActionCommand("name");
        final JMenuItem permItem = pm.add("复制文件权限");
        permItem.setActionCommand("permission");
        final JMenuItem exploreItem = pm.add("在文件管理器中显示");
        exploreItem.setActionCommand("explore");
        final JMenuItem propertiesItem = pm.add("属性");
        propertiesItem.setActionCommand("properties");
        PopupMenuListener menuListener = new PopupMenuListener() {
            @Override
            public void popupMenuWillBecomeVisible(PopupMenuEvent e) {
                int row = buttons.indexOf(component);
                boolean enable = row != -1;
                pathItem.setEnabled(enable);
                pathBeginItem.setEnabled(enable);
                nameItem.setEnabled(enable);
                nameItem.setVisible(row != 0);
                openNewItem.setVisible(enable);

                if (enable) {
                    FileItem item = pathSegments.get(row);
                    if ((item.flags & FileItem.PERMISSION_MASK) != 0) {
                        permItem.setVisible(true);
                        permItem.setText(String.format("复制 %s", Utils2.getPermissionString(item.flags)));
                    } else {
                        permItem.setVisible(false);
                    }
                    exploreItem.setVisible(thread != null && thread.separator == File.separatorChar && new File(Utils2.getPath(thread, item, false)).exists());
                    pathItemAlternative.setVisible(thread != null && thread.separator != File.separatorChar);
                    pathBeginItemAlternative.setVisible(thread != null && thread.separator != File.separatorChar);
                } else {
                    permItem.setVisible(false);
                    exploreItem.setVisible(false);
                    pathItemAlternative.setVisible(false);
                    pathBeginItemAlternative.setVisible(false);
                }
            }

            @Override
            public void popupMenuWillBecomeInvisible(PopupMenuEvent e) {
            }

            @Override
            public void popupMenuCanceled(PopupMenuEvent e) {
            }
        };
        ActionListener listener = new ActionListener() {
            @Override
            public void actionPerformed(ActionEvent e) {
                int row = buttons.indexOf(component);
                if (row == -1) return;
                FileItem item = pathSegments.get(row);
                Clipboard clip = Toolkit.getDefaultToolkit().getSystemClipboard();
                switch (e.getActionCommand()) {
                    case "path":
                        clip.setContents(new StringSelection(Utils2.getPath(thread, item, false)), null);
                        break;
                    case "pathAlternative":
                        clip.setContents(new StringSelection(Utils2.getPath(thread, item, File.separatorChar, false)), null);
                        break;
                    case "pathBegin":
                        clip.setContents(new StringSelection(Utils2.getPath(thread, pathSegments.get(pathSegments.size() - 1), item, thread.separator, false, false)), null);
                        break;
                    case "pathBeginAlternative":
                        clip.setContents(new StringSelection(Utils2.getPath(thread, pathSegments.get(pathSegments.size() - 1), item, File.separatorChar, true, false)), null);
                        break;
                    case "name":
                        clip.setContents(new StringSelection(StringCache.get(item.name)), null);
                        break;
                    case "permission":
                        clip.setContents(new StringSelection(Utils2.getPermissionString(item.flags)), null);
                        break;
                    case "openNew":
                        if (frame != null) {
                            frame.showNewWindow(item);
                        }
                        break;
                    case "explore":
                        new OpenFileThread(PathEditor.this, item, thread).setShowAsFile(false).start();
                        break;
                    case "properties":
                        PropertyDialog dialog = new PropertyDialog(frame, item);
                        dialog.setLocationRelativeTo(frame);
                        dialog.setVisible(true);
                        break;
                }
            }
        };
        pm.addPopupMenuListener(menuListener);
        pathItem.addActionListener(listener);
        pathItemAlternative.addActionListener(listener);
        pathBeginItem.addActionListener(listener);
        pathBeginItemAlternative.addActionListener(listener);
        nameItem.addActionListener(listener);
        permItem.addActionListener(listener);
        openNewItem.addActionListener(listener);
        exploreItem.addActionListener(listener);
        propertiesItem.addActionListener(listener);
    }

    public interface OnItemClickListener {
        void onItemClick(FileItem item, FileItem nextItem);
    }
}
