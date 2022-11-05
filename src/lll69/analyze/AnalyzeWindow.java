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

package lll69.analyze;

import java.awt.event.ActionEvent;
import java.awt.event.ActionListener;
import java.awt.event.WindowEvent;
import java.awt.event.WindowListener;
import java.io.File;
import java.io.FileNotFoundException;

import javax.swing.*;

import lll69.analyze.view.LoadWindow;

public class AnalyzeWindow extends JFrame implements WindowListener {
    AnalyzeThread thread;
    final JPanel root, progressPanel, pathPanel;
    final JTextField pathField;
    final JLabel progressLabel, resultLabel;
    final JProgressBar progressBar;
    final JButton ok, result, save, bigFiles, deepFiles, saved;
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
        progressPanel.add(result = new JButton("查看结果"));
        progressPanel.add(bigFiles = new JButton("大文件"));
        progressPanel.add(deepFiles = new JButton("深文件"));
        progressPanel.add(save = new JButton("保存结果"));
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
                File file = new File(pathField.getText());
                if (!file.exists() || !file.isDirectory()) {
                    JOptionPane.showMessageDialog(AnalyzeWindow.this, "文件夹不存在！");
                } else {
                    ok.setEnabled(false);
                    String path = pathField.getText();
                    if (path.length() == 2 && path.charAt(1) == ':' && Character.isAlphabetic(path.charAt(0))) {
                        path += FileItem.SEPARATOR;
                        pathField.setText(path);
                    }
                    analyze(path);
                }
            }
        });
        result.addActionListener(new ActionListener() {
            @Override
            public void actionPerformed(ActionEvent e) {
                DetailsWindow window = new DetailsWindow(AnalyzeWindow.this, thread.root, true);
                window.setLocationRelativeTo(null);
                new Thread(window::show).start();
            }
        });
        bigFiles.addActionListener(new ActionListener() {
            @Override
            public void actionPerformed(ActionEvent e) {
                BigFilesWindow window = new BigFilesWindow(AnalyzeWindow.this, thread.root, true);
                window.setLocationRelativeTo(null);
                new Thread(window::show).start();
            }
        });
        deepFiles.addActionListener(new ActionListener() {
            @Override
            public void actionPerformed(ActionEvent e) {
                BigFilesWindow window = new BigFilesWindow.DeepFilesWindow(AnalyzeWindow.this, thread.root, true);
                window.setLocationRelativeTo(null);
                new Thread(window::show).start();
            }
        });
        save.addActionListener(new ActionListener() {
            @Override
            public void actionPerformed(ActionEvent e) {
                try {
                    new SaveWindow(AnalyzeWindow.this, thread);
                } catch (FileNotFoundException ex) {
                    //ex.printStackTrace();
                }
            }
        });
        saved.addActionListener(new ActionListener() {
            @Override
            public void actionPerformed(ActionEvent e) {
                try {
                    new LoadWindow(AnalyzeWindow.this);
                } catch (FileNotFoundException ex) {
                    ex.printStackTrace();
                }
                System.gc();
            }
        });
    }

    public void analyze(String path) {
        startTime = System.currentTimeMillis();
        thread = new AnalyzeThread();
        thread.path = path;
        thread.start();
        new ProgressThread().start();
        result.setVisible(true);
        bigFiles.setVisible(true);
        deepFiles.setVisible(true);
        save.setVisible(false);
        saved.setVisible(false);
    }

    void finish() {
        progressLabel.setText("");
        resultLabel.setText(String.format("大小:%d,时间:%.3fs", thread.root.calcSize, (endTime - startTime) / 1000.));
        ok.setEnabled(true);
        save.setVisible(true);
        DetailsWindow window = new DetailsWindow(this, thread.root);
        window.setLocationRelativeTo(null);
        window.show();
    }

    public static void main(String[] args) throws Exception {
        if ("\\".equals(FileItem.SEPARATOR))
            UIManager.setLookAndFeel(UIManager.getSystemLookAndFeelClassName());
        new AnalyzeWindow().show();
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
            }
            endTime = System.currentTimeMillis();
            SwingUtilities.invokeLater(AnalyzeWindow.this::finish);
        }

    }
}
