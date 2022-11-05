package lll69.analyze.view;

import java.awt.*;
import java.awt.event.WindowEvent;
import java.awt.event.WindowListener;
import java.io.File;
import java.io.FileNotFoundException;

import javax.swing.*;
import javax.swing.filechooser.FileFilter;
import javax.swing.filechooser.FileNameExtensionFilter;

import lll69.analyze.BigFilesWindow;
import lll69.analyze.DetailsWindow2;
import lll69.analyze.Utils;

public class LoadWindow extends JDialog implements WindowListener {
    final JPanel buttonPanel;
    final JProgressBar progress;
    final JButton result, bigFiles, deepFiles;
    LoadResult s;

    public LoadWindow(Frame owner) throws FileNotFoundException {
        super(owner, "打开", true);
        setDefaultCloseOperation(DO_NOTHING_ON_CLOSE);
        addWindowListener(this);
        JFileChooser c = new JFileChooser();
        File f = null;
        FileFilter filter = new FileNameExtensionFilter("JSON", "json");
        c.addChoosableFileFilter(filter);
        c.setFileFilter(filter);
        if (c.showOpenDialog(this) == JFileChooser.APPROVE_OPTION) {
            f = c.getSelectedFile();
            if (!f.exists()) {
                JOptionPane.showMessageDialog(this, "文件不存在！", "错误", JOptionPane.ERROR_MESSAGE);
                throw new FileNotFoundException();
            }
        } else {
            dispose();
            throw new FileNotFoundException();
        }
        s = new LoadResult(f);
        add(progress = new JProgressBar(0, (int) f.length()));
        add(buttonPanel = new JPanel(), BorderLayout.SOUTH);
        buttonPanel.setVisible(false);
        buttonPanel.setLayout(new GridLayout(1, 3));
        buttonPanel.add(result = new JButton("查看结果"));
        buttonPanel.add(bigFiles = new JButton("大文件"));
        buttonPanel.add(deepFiles = new JButton("深文件"));
        result.addActionListener(e -> {
            DetailsWindow2 window = new DetailsWindow2(LoadWindow.this, Utils.getRealParent(s.info.dirItem), false);
            window.setLocationRelativeTo(null);
            window.show();
        });
        bigFiles.addActionListener(e -> {
            BigFilesWindow window = new BigFilesWindow(LoadWindow.this, s.info.dirItem, false);
            window.setLocationRelativeTo(null);
            window.show();
        });
        deepFiles.addActionListener(e -> {
            BigFilesWindow window = new BigFilesWindow.DeepFilesWindow(LoadWindow.this, s.info.dirItem, false);
            window.setLocationRelativeTo(null);
            window.show();
        });

        s.setUncaughtExceptionHandler((t1, e) -> {
            JOptionPane.showMessageDialog(this, "错误：" + e.toString(), "错误", JOptionPane.ERROR_MESSAGE);
            s.end = true;
        });
        s.start();
        new Thread() {
            @Override
            public void run() {
                while (s.info == null) {
                    try {
                        sleep(16);
                    } catch (InterruptedException e) {
                        e.printStackTrace();
                        return;
                    }
                    progress.setValue((int) s.getRead());
                }
                buttonPanel.setVisible(true);
            }
        }.start();
        setSize(400, 80);
        setLocationRelativeTo(null);
        show();
        s.info.dirItem.fileItems = null;
        s.info.dirItem = null;
        s.info = null;
        s = null;
    }

    @Override
    public void windowClosing(WindowEvent e) {
        if (JOptionPane.showConfirmDialog(this, "确定退出？",
                UIManager.getString("OptionPane.titleText"), JOptionPane.YES_NO_OPTION) == JOptionPane.YES_OPTION) {
            dispose();
        }
    }

    @Override
    public void windowOpened(WindowEvent e) {

    }

    @Override
    public void windowClosed(WindowEvent e) {

    }

    @Override
    public void windowIconified(WindowEvent e) {

    }

    @Override
    public void windowDeiconified(WindowEvent e) {

    }

    @Override
    public void windowActivated(WindowEvent e) {

    }

    @Override
    public void windowDeactivated(WindowEvent e) {

    }
}
