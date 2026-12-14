package lll69.analyze.v2;

import java.awt.*;
import java.io.File;
import java.net.URI;
import java.net.URISyntaxException;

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

    private static String fileToUri(File file) {
        StringBuilder path = new StringBuilder(file.getPath());
        if (path.length() <= 0) {
            path.append('/');
        } else {
            char platformSep = File.separatorChar;
            if (platformSep != '/') {
                int len = path.length();
                for (int i = 0; i < len; i++) {
                    if (path.charAt(i) == platformSep) {
                        path.setCharAt(i, '/');
                    }
                }
            }
            if (path.charAt(0) != '/') {
                path.insert(0, '/');
            }
            int lastSlashIndex = path.length();
            while (lastSlashIndex > 1 && path.charAt(lastSlashIndex - 1) == '/') {
                lastSlashIndex -= 1;
            }
            path.setLength(lastSlashIndex);
        }
        try {
            return new URI("file", null, path.toString(), null).toString();
        } catch (URISyntaxException e) {
            throw new RuntimeException(e);
        }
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
                    Runtime.getRuntime().exec(EXPLORER + " /select,\"" + path + '"');
                } else if ('/' == split && File.separatorChar == '/' && new File(GDBUS).exists()) {
                    Runtime.getRuntime().exec(new String[]{
                            GDBUS, "call", "--session",
                            "--dest", DBUS_NAME,
                            "--object-path", DBUS_PATH,
                            "--method", DBUS_NAME + ".ShowItems",
                            "['" + fileToUri(file) + "']", ""
                    });
                } else if ('/' == split && File.separatorChar == '/' && new File(DBUS_SEND).exists()) {
                    Runtime.getRuntime().exec(new String[]{
                            DBUS_SEND, "--session",
                            "--type=method_call",
                            "--dest=" + DBUS_NAME,
                            DBUS_PATH,
                            DBUS_NAME + ".ShowItems",
                            "array:string:" + fileToUri(file),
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
