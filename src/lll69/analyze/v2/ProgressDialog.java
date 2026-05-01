package lll69.analyze.v2;

import java.awt.*;
import java.awt.event.ActionEvent;
import java.awt.event.ActionListener;

import javax.swing.*;

public class ProgressDialog extends JDialog implements ActionListener {
    StreamWithProgress stream;
    final JProgressBar bar;
    final boolean in;
    volatile boolean disposed = false;
    Timer timer;

    public ProgressDialog(Frame owner, boolean in, int max) {
        super(owner, "请稍候");
        this.in = in;
        setSize(200, 80);
        setLocationRelativeTo(owner);
        bar = new JProgressBar(0, max);
        setLayout(new BorderLayout());
        add(bar, BorderLayout.CENTER);
        if (in) {
            timer = new Timer(16, this);
        } else {
            bar.setStringPainted(true);
            SwingUtilities.invokeLater(() -> {
                bar.setIndeterminate(true);
                SwingUtilities.updateComponentTreeUI(bar);
            });
            timer = new Timer(100, this);
        }
        timer.setRepeats(true);
        timer.start();
    }

    @Override
    public void actionPerformed(ActionEvent event) {
        if (!disposed) {
            if (stream != null)
                if (in) {
                    bar.setValue((int) stream.getProgress());
                } else {
                    bar.setString(Utils2.formatSize(stream.getProgress(), false));
                }
        } else if (timer != null) {
            timer.stop();
        }
    }

    @Override
    public void dispose() {
        super.dispose();
        disposed = true;
        if (timer != null) timer.stop();
    }
}
