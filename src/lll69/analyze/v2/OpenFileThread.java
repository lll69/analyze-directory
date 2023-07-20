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
            if ((item.flags & FileItem.TYPE_MASK) == FileItem.DIR) {
                Desktop.getDesktop().open(new File(path));
            } else if ('\\' == split && new File(EXPLORER).exists()) {
                Runtime.getRuntime().exec(new String[]{EXPLORER, "/select,", '"' + path + '"'});
            } else if ('/' == split && new File(NAUTILUS).exists()) {
                Runtime.getRuntime().exec(new String[]{NAUTILUS, "--select", path});
            } else if (File.separatorChar == split) {
                Desktop.getDesktop().open(new File(path).getParentFile());
            }
        } catch (Throwable t) {
            t.printStackTrace();
        }
    }
}
