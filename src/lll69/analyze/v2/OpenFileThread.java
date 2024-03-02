package lll69.analyze.v2;

import java.awt.*;
import java.io.File;

import static lll69.analyze.v1.DetailsWindow.EXPLORER;
import static lll69.analyze.v1.DetailsWindow.NAUTILUS;

public class OpenFileThread extends Thread {
    final char split;
    final FileItem item;
    final AnalyzeThread thread;

    public OpenFileThread(FileItem item, AnalyzeThread thread) {
        this.split = thread.separator;
        this.item = item;
        this.thread = thread;
    }

    @Override
    public void run() {
        try {
            String path = Utils2.getPath(thread, item, false);
            File file = new File(path);
            if (file.exists()) {
                if (file.isDirectory()) {
                    Desktop.getDesktop().open(file);
                } else if ('\\' == split && new File(EXPLORER).exists()) {
                    Runtime.getRuntime().exec(new String[]{EXPLORER, "/select,", '"' + path + '"'});
                } else if ('/' == split && new File(NAUTILUS).exists()) {
                    Runtime.getRuntime().exec(new String[]{NAUTILUS, "--select", path});
                } else if (File.separatorChar == split) {
                    Desktop.getDesktop().open(file.getParentFile());
                }
            }
        } catch (Throwable t) {
            t.printStackTrace();
        }
    }
}
