package lll69.analyze.v2;

import java.awt.*;
import java.io.File;
import java.net.URL;

import javax.swing.*;

public class OpenFileThread extends Thread {
    public static final String EXPLORER = "c:\\windows\\explorer.exe";
    public static final String DBUS_NAME = "org.freedesktop.FileManager1";
    public static final String DBUS_PATH = "/org/freedesktop/FileManager1";
    public static final String GDBUS = "/bin/gdbus";
    public static final String DBUS_SEND = "/bin/dbus-send";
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
                } else if ('\\' == split && File.separatorChar == '\\' && new File(EXPLORER).exists()) {
                    Runtime.getRuntime().exec(new String[]{EXPLORER, "/select,", '"' + path + '"'});
                } else if ('/' == split && File.separatorChar == '/' && new File(GDBUS).exists()) {
                    Runtime.getRuntime().exec(new String[]{
                            GDBUS, "call", "--session",
                            "--dest", DBUS_NAME,
                            "--object-path", DBUS_PATH,
                            "--method", DBUS_NAME + ".ShowItems",
                            "['" + file.toURI() + "']", ""
                    });
                } else if ('/' == split && File.separatorChar == '/' && new File(DBUS_SEND).exists()) {
                    Runtime.getRuntime().exec(new String[]{
                            DBUS_SEND, "--session",
                            "--type=method_call",
                            "--dest=" + DBUS_NAME,
                            DBUS_PATH,
                            DBUS_NAME + ".ShowItems",
                            "array:string:" + file.toURI(),
                            "string:"
                    });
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
