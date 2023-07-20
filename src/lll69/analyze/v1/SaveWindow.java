package lll69.analyze.v1;

import java.awt.*;
import java.io.File;
import java.io.FileNotFoundException;
import java.util.Date;

import javax.swing.*;
import javax.swing.filechooser.FileFilter;
import javax.swing.filechooser.FileNameExtensionFilter;
import javax.swing.plaf.metal.MetalLookAndFeel;

public class SaveWindow extends JDialog {
    final AnalyzeThread thread;
    final JProgressBar progress;
    final SaveResult s;

    public SaveWindow(Frame owner, AnalyzeThread t) throws FileNotFoundException {
        super(owner, "保存", true);
        // setLayout(new BoxLayout(this, BoxLayout.Y_AXIS));
        thread = t;
        File f = new File(t.root.path + FileItem.SEPARATOR + new Date().getTime() + ".json");
        LookAndFeel prev = UIManager.getLookAndFeel();
        if (Utils.changeTheme)
            AnalyzeWindow.setLookAndFeel(prev instanceof MetalLookAndFeel ? prev : MetalLookAndFeel.class.getName());
        JFileChooser c = new JFileChooser(t.root.path);
        c.setSelectedFile(f);
        FileFilter filter = new FileNameExtensionFilter("JSON", "json");
        c.addChoosableFileFilter(filter);
        c.setFileFilter(filter);
        int flag = c.showSaveDialog(this);
        AnalyzeWindow.setLookAndFeel(prev);
        if (flag == JFileChooser.APPROVE_OPTION) {
            f = c.getSelectedFile();
        } else {
            dispose();
            throw new FileNotFoundException();
        }
        s = new SaveResult(thread.root, f);
        add(progress = new JProgressBar(0, (int) (thread.root.count + thread.root.dirCount)));
        s.setUncaughtExceptionHandler((t1, e) -> {
            JOptionPane.showMessageDialog(this, "错误：" + e.toString(), "错误", JOptionPane.ERROR_MESSAGE);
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
