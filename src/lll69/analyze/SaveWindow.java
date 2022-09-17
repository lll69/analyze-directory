package lll69.analyze;

import java.awt.*;
import java.io.File;
import java.io.FileNotFoundException;
import java.util.Date;

import javax.swing.*;
import javax.swing.filechooser.FileFilter;

public class SaveWindow extends JDialog {
    final AnalyzeThread thread;
    final JProgressBar progress;
    final SaveResult s;

    public SaveWindow(Frame owner, AnalyzeThread t) throws FileNotFoundException {
        super(owner, "保存", true);
        // setLayout(new BoxLayout(this, BoxLayout.Y_AXIS));
        thread = t;
        File f = new File(t.root.file + FileItem.SEPARATOR + new Date().getTime() + ".json");
        JFileChooser c = new JFileChooser(t.root.file);
        c.setSelectedFile(f);
        c.addChoosableFileFilter(new FileFilter() {
            @Override
            public boolean accept(File f) {
                return f.getName().endsWith(".json");
            }

            @Override
            public String getDescription() {
                return "JSON";
            }
        });
        if (c.showSaveDialog(this) == JFileChooser.APPROVE_OPTION) {
            f = c.getSelectedFile();
        } else {
            dispose();
            throw new FileNotFoundException();
        }
        s = new SaveResult(thread.root, f);
        add(progress = new JProgressBar(0, (int) (thread.root.count + thread.root.dirCount)));
        s.setUncaughtExceptionHandler((t1, e) -> {
            JOptionPane.showMessageDialog(this, "错误：" + e.toString());
            s.end = true;
        });
        s.start();
        new Thread() {
            @Override
            public void run() {
                while (!s.end) {
                    try {
                        sleep(16);
                    } catch (InterruptedException e) {
                        e.printStackTrace();
                        return;
                    }
                    progress.setValue((int) s.getWritten());
                }
                dispose();
            }
        }.start();
        setSize(200, 50);
        setLocationRelativeTo(null);
        show();
    }
}
