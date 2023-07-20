package lll69.analyze.v2;

import java.awt.*;

import javax.swing.*;

public class ProgressDialog extends JDialog {
    StreamWithProgress stream;
    final JProgressBar bar;
    volatile boolean disposed = false;

    public ProgressDialog(Frame owner, boolean in, int max) {
        super(owner, "请稍候");
        setSize(200, 80);
        setLocationRelativeTo(null);
        bar = new JProgressBar(0, max);
        setLayout(new BorderLayout());
        add(bar, BorderLayout.CENTER);
        if (in) {
            new Thread(() -> {
                while (!disposed) {
                    try {
                        if (stream != null)
                            bar.setValue((int) stream.getProgress());
                        Thread.sleep(100);
                    } catch (Exception e) {
                        return;
                    }
                }
            }).start();
        } else {
            SwingUtilities.invokeLater(() -> {
                bar.setIndeterminate(true);
                SwingUtilities.updateComponentTreeUI(bar);
            });
        }
    }

    @Override
    public void show() {
        super.show();
        getRootPane().setWindowDecorationStyle(JRootPane.NONE);
    }

    @Override
    public void dispose() {
        super.dispose();
        disposed = true;
    }
}
