package lll69.analyze.v2;

import java.awt.*;
import java.io.File;

import javax.swing.*;

import static lll69.analyze.v1.DetailsWindow.EXPLORER;
import static lll69.analyze.v1.DetailsWindow.NAUTILUS;

public class OpenFileThread extends Thread {
    final Component parent;
    final char split;
    final FileItem item;
    final AnalyzeThread thread;
    boolean showAsFile;

    public OpenFileThread(Component parent, FileItem item, AnalyzeThread thread) {
        this.parent = parent;
        this.split = thread.separator;
        this.item = item;
        this.thread = thread;
    }

    public OpenFileThread setShowAsFile(boolean showAsFile) {
        this.showAsFile = showAsFile;
        return this;
    }

    @Override
    public void run() {
        try {
            String path = Utils2.getPath(thread, item, false);
            File file = new File(path);
            if (file.exists()) {
                if (!showAsFile && file.isDirectory()) {
                    Desktop.getDesktop().open(file);
                } else if ('\\' == split && new File(EXPLORER).exists()) {
                    Runtime.getRuntime().exec(new String[]{EXPLORER, "/select,", '"' + path + '"'});
                } else if ('/' == split && new File(NAUTILUS).exists()) {
                    Runtime.getRuntime().exec(new String[]{NAUTILUS, "--select", path});
                } else if (File.separatorChar == split) {
                    Desktop.getDesktop().open(file.getParentFile());
                }
            } else {
                SwingUtilities.invokeLater(new Runnable() {
                    @Override
                    public void run() {
                        JOptionPane.showMessageDialog(parent, "文件不存在！", "错误", JOptionPane.ERROR_MESSAGE);
                    }
                });
            }
        } catch (Throwable ignored) {
        }
    }
}
