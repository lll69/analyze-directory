/*
 * Copyright 2022 lll69
 *
 * Licensed under the Apache License, Version 2.0 (the "License");
 * you may not use this file except in compliance with the License.
 * You may obtain a copy of the License at
 *
 *     http://www.apache.org/licenses/LICENSE-2.0
 *
 * Unless required by applicable law or agreed to in writing, software
 * distributed under the License is distributed on an "AS IS" BASIS,
 * WITHOUT WARRANTIES OR CONDITIONS OF ANY KIND, either express or implied.
 * See the License for the specific language governing permissions and
 * limitations under the License.
 */

package lll69.analyze.v1;

import com.google.gson.Gson;

import java.awt.*;
import java.awt.event.ActionEvent;
import java.awt.event.ActionListener;
import java.awt.event.WindowEvent;
import java.awt.event.WindowListener;
import java.io.File;
import java.io.FileNotFoundException;

import javax.swing.*;

import lll69.analyze.ui.FontScale;
import lll69.analyze.v1.view.LoadWindow;
import lll69.analyze.v2.SettingsWindow2;

public class AnalyzeWindow extends JFrame implements WindowListener {
    AnalyzeThread thread;
    final JPanel root, progressPanel, pathPanel;
    final JTextField pathField;
    final JLabel progressLabel, resultLabel;
    final JProgressBar progressBar;
    final JButton settings, ok, pause, result, save, bigFiles, deepFiles, saved;
    long startTime, endTime;
    boolean activated = true;

    public AnalyzeWindow() {
        super("分析文件夹");
        setSize(512, 150);
        setLocationRelativeTo(null);
        setDefaultCloseOperation(DO_NOTHING_ON_CLOSE);
        addWindowListener(this);
        add(root = new JPanel());
        root.setLayout(new BoxLayout(root, BoxLayout.Y_AXIS));
        root.add(pathPanel = new JPanel());
        pathPanel.setLayout(new BoxLayout(pathPanel, BoxLayout.X_AXIS));
        pathPanel.add(pathField = new JTextField("/".equals(FileItem.SEPARATOR) ? "/" : "C:\\"));
        root.add(progressBar = new JProgressBar());
        progressBar.setStringPainted(true);
        progressBar.setMaximum(100000);
        root.add(progressPanel = new JPanel());
        progressPanel.setLayout(new BoxLayout(progressPanel, BoxLayout.X_AXIS));
        progressPanel.setAlignmentX(LEFT_ALIGNMENT);
        progressPanel.add(ok = new JButton("分析"));
        progressPanel.add(settings = new JButton("设置"));
        progressPanel.add(pause = new JButton("暂停"));
        progressPanel.add(result = new JButton("查看结果"));
        progressPanel.add(bigFiles = new JButton("大文件"));
        progressPanel.add(deepFiles = new JButton("深文件"));
        progressPanel.add(save = new JButton("保存结果"));
        pause.setVisible(false);
        result.setVisible(false);
        bigFiles.setVisible(false);
        deepFiles.setVisible(false);
        save.setVisible(false);
        ok.setAlignmentX(LEFT_ALIGNMENT);
        progressPanel.add(progressLabel = new JLabel());
        progressPanel.add(saved = new JButton("查看JSON"));
        progressPanel.add(resultLabel = new JLabel(String.format("当前版本：%s，请输入路径后点击“分析”按钮", Utils.VERSION)));
        ok.addActionListener(new ActionListener() {
            @Override
            public void actionPerformed(ActionEvent e) {
                if ("停止".equals(ok.getText())) {
                    if (!thread.paused) {
                        JOptionPane.showMessageDialog(AnalyzeWindow.this, "请先暂停！");
                    } else {
                        if (JOptionPane.showConfirmDialog(AnalyzeWindow.this, "确定停止？停止后将无法继续！",
                                UIManager.getString("OptionPane.titleText"), JOptionPane.YES_NO_OPTION) == JOptionPane.YES_OPTION) {
                            thread.interrupt();
                        }
                    }
                } else {
                    File file = new File(pathField.getText());
                    if (!file.exists() || !file.isDirectory()) {
                        JOptionPane.showMessageDialog(AnalyzeWindow.this, "文件夹不存在！");
                    } else {
                        String path = pathField.getText();
                        if (path.length() == 2 && path.charAt(1) == ':' && Character.isAlphabetic(path.charAt(0))) {
                            path += FileItem.SEPARATOR;
                            pathField.setText(path);
                        }
                        analyze(path);
                    }
                }
            }
        });
        pause.addActionListener(e -> {
            if (thread != null) {
                pause.setText(pause.getText() + "中");
                thread.pause = !thread.pause;
                pause.setEnabled(false);
            }
        });
        settings.addActionListener(e -> {
            Window window = new SettingsWindow2(this);
            window.setLocationRelativeTo(null);
            window.show();
            SwingUtilities.updateComponentTreeUI(this);
        });
        result.addActionListener(e -> {
            Window window = new DetailsWindow(this, thread.root, true);
            window.setLocationRelativeTo(null);
            new Thread(window::show).start();
        });
        bigFiles.addActionListener(e -> {
            BigFilesWindow window = new BigFilesWindow(AnalyzeWindow.this, thread.root, true);
            window.setLocationRelativeTo(null);
            new Thread(window::show).start();
        });
        deepFiles.addActionListener(e -> {
            BigFilesWindow window = new BigFilesWindow.DeepFilesWindow(this, thread.root, true);
            window.setLocationRelativeTo(null);
            new Thread(window::show).start();
        });
        save.addActionListener(e -> {
            try {
                new SaveWindow(this, thread);
            } catch (FileNotFoundException ex) {
                //ex.printStackTrace();
            }
        });
        saved.addActionListener(e -> {
            try {
                new LoadWindow(this, null);
            } catch (FileNotFoundException ex) {
                //ex.printStackTrace();
            }
            System.gc();
        });
        checkGson();
    }

    void checkGson() {
        try {
            Class.forName(Gson.class.getCanonicalName());
        } catch (ClassNotFoundException e) {
            e.printStackTrace();
            JOptionPane.showMessageDialog(this, "没有 GSON，无法加载或保存 JSON 文件");
        }
    }

    public void analyze(String path) {
        startTime = System.currentTimeMillis();
        thread = new AnalyzeThread();
        thread.path = path;
        thread.setUncaughtExceptionHandler(new Thread.UncaughtExceptionHandler() {
            @Override
            public void uncaughtException(Thread t, Throwable e) {
                if (!(e instanceof InterruptedError))
                    JOptionPane.showMessageDialog(AnalyzeWindow.this,
                            "错误：" + (e instanceof OutOfMemoryError || e instanceof StackOverflowError ? "内存不够！\n" : "") + e.toString(),
                            "错误", JOptionPane.ERROR_MESSAGE);
                if (thread.root != null) {
                    thread.root.end = true;
                    thread.size = thread.root.calcSize;
                }
            }
        });
        thread.start();
        new ProgressThread().start();
        ok.setText("停止");
        pause.setVisible(true);
        result.setVisible(true);
        bigFiles.setVisible(true);
        deepFiles.setVisible(true);
        save.setVisible(false);
        saved.setVisible(false);
    }

    void finish() {
        progressLabel.setText("");
        resultLabel.setText(String.format("大小:%d,时间:%.3fs", thread.root.calcSize, (endTime - startTime) / 1000.));
        pause.setVisible(false);
        ok.setText("分析");
        ok.setEnabled(true);
        save.setVisible(true);
        DetailsWindow window = new DetailsWindow(this, thread.root);
        window.setLocationRelativeTo(null);
        window.show();
    }

    public static void main(String[] args) throws Exception {
        //if ("\\".equals(FileItem.SEPARATOR))
        setLookAndFeel(UIManager.getSystemLookAndFeelClassName());
        //setLookAndFeel("javax.swing.plaf.nimbus.NimbusLookAndFeel");
        new AnalyzeWindow().setVisible(true);
    }

    public static void setLookAndFeel(Object lookAndFeel) {
        try {
            if (lookAndFeel instanceof LookAndFeel) {
                UIManager.setLookAndFeel((LookAndFeel) lookAndFeel);
            } else {
                UIManager.setLookAndFeel(lookAndFeel.toString());
            }
            FontScale.applyScale();
        } catch (Throwable e) {
            e.printStackTrace();
        }
    }

    @Override
    public void windowOpened(WindowEvent e) {

    }

    @Override
    public void windowClosing(WindowEvent e) {
        if (JOptionPane.showConfirmDialog(this, "确定退出？",
                UIManager.getString("OptionPane.titleText"), JOptionPane.YES_NO_OPTION) == JOptionPane.YES_OPTION) {
            dispose();
            System.exit(0);
        }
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
        activated = true;
    }

    @Override
    public void windowDeactivated(WindowEvent e) {
        activated = false;
    }

    private class ProgressThread extends Thread {
        private String speed = "";

        public ProgressThread() {
            super("ProgressThread");
        }

        @Override
        public void run() {
            double progress = 0;
            long count = 0;
            while (!(progress >= 1 || (thread != null && thread.size >= 0))) {
                long d = System.currentTimeMillis();
                try {
                    Thread.sleep(activated ? 16 : 512);
                } catch (Exception e) {
                    e.printStackTrace();
                }
                count += System.currentTimeMillis() - d;
                if (count >= 1000) {
                    speed = Math.round(thread.count / (count / 1000.)) + "项目/秒 ";
                    count = 0;
                    thread.count = 0;
                }
                if (thread.root != null) {
                    progress = thread.root.getProgress();
                    progressBar.setValue((int) (progress * 100000));
                    progressLabel.setText(String.format("%.8f%% ", progress * 100));
                    resultLabel.setText(speed + thread.currentFile + thread.currentType);
                }
                if (thread.pause == thread.paused) {
                    pause.setText(thread.pause ? "继续" : "暂停");
                    pause.setEnabled(true);
                }
            }
            endTime = System.currentTimeMillis();
            SwingUtilities.invokeLater(AnalyzeWindow.this::finish);
        }
    }
}
