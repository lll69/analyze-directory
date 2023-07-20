package lll69.analyze.v1;

import java.awt.*;
import java.io.File;

import lll69.analyze.v1.view.FileItemBase;

import static lll69.analyze.v1.DetailsWindow.EXPLORER;
import static lll69.analyze.v1.DetailsWindow.NAUTILUS;

public class OpenFileThread extends Thread {
    final char split;
    final FileItemBase item;

    public OpenFileThread(char split, FileItemBase item) {
        this.split = split;
        this.item = item;
    }

    @Override
    public void run() {
        try {
            if ('\\' == split && new File(EXPLORER).exists()) {
                Runtime.getRuntime().exec(new String[]{EXPLORER, "/select,", '"' + item.getPath() + '"'});
            } else if ('/' == split && new File(NAUTILUS).exists()) {
                Runtime.getRuntime().exec(new String[]{NAUTILUS, "--select", '"' + item.getPath() + '"'});
            } else if (FileItem.SEPARATOR.charAt(0) == split) {
                Desktop.getDesktop().open(new File(item.getPath()).getParentFile());
            }
        } catch (Throwable t) {
            t.printStackTrace();
        }
    }
}
