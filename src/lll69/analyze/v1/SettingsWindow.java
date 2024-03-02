package lll69.analyze.v1;

import java.awt.*;
import java.awt.event.ActionEvent;
import java.awt.event.ActionListener;
import java.lang.reflect.Constructor;
import java.util.ArrayList;

import javax.swing.*;

import lll69.analyze.v2.AnalyzeFrame;
import lll69.analyze.v2.Utils2;

public class SettingsWindow extends JDialog {
    LookAndFeel prev;
    final Box box;
    final JPanel themePanel;
    final JPanel analyze;
    final JCheckBox changeTheme;
    final JCheckBox useNewLoader, useNewWriter;
    final ArrayList<ThemeActionListener> listeners = new ArrayList<>();
    final ArrayList<JButton> buttons = new ArrayList<>();

    public SettingsWindow(Frame owner) {
        super(owner, "设置", true);
        setSize(400, 800);
        setLocationRelativeTo(null);
        add(box = new Box(BoxLayout.Y_AXIS));
        prev = UIManager.getLookAndFeel();
        box.add(themePanel = new JPanel(new FlowLayout()));
        themePanel.setBorder(BorderFactory.createTitledBorder("主题"));
        addThemeButtons();
        themePanel.add(changeTheme = new JCheckBox("选择文件时改变主题", Utils.changeTheme));
        changeTheme.addActionListener(e -> {
            Utils.changeTheme = changeTheme.isSelected();
            Utils2.changeTheme = changeTheme.isSelected();
        });
        box.add(analyze = new JPanel(new FlowLayout()));
        analyze.setBorder(BorderFactory.createTitledBorder("分析设置"));
        analyze.add(useNewLoader = new JCheckBox("(v2) 使用新JSON加载器", AnalyzeFrame.USE_NEW_LOADER));
        useNewLoader.addActionListener(e -> AnalyzeFrame.USE_NEW_LOADER = useNewLoader.isSelected());
        analyze.add(useNewWriter = new JCheckBox("(v2) 使用新JSON保存器", AnalyzeFrame.USE_NEW_WRITER));
        useNewWriter.addActionListener(e -> AnalyzeFrame.USE_NEW_WRITER = useNewWriter.isSelected());

    }

    void addThemeButtons() {
        JButton b = new JButton("系统");
        b.addActionListener(new ThemeActionListener(b, UIManager.getSystemLookAndFeelClassName()));
        b.setEnabled(true);
        buttons.add(b);
        themePanel.add(b);
        b = new JButton("GTK");
        b.addActionListener(new ThemeActionListener(b, "com.sun.java.swing.plaf.gtk.GTKLookAndFeel"));
        buttons.add(b);
        themePanel.add(b);
        b = new JButton("Metal");
        b.addActionListener(new ThemeActionListener(b, "javax.swing.plaf.metal.MetalLookAndFeel"));
        buttons.add(b);
        themePanel.add(b);
        b = new JButton("Motif");
        b.addActionListener(new ThemeActionListener(b, "com.sun.java.swing.plaf.motif.MotifLookAndFeel"));
        buttons.add(b);
        themePanel.add(b);
        b = new JButton("Nimbus");
        b.addActionListener(new ThemeActionListener(b, "javax.swing.plaf.nimbus.NimbusLookAndFeel"));
        buttons.add(b);
        themePanel.add(b);
        b = new JButton("Synth");
        b.addActionListener(new ThemeActionListener(b, "javax.swing.plaf.synth.SynthLookAndFeel"));
        b.setVisible(false);
        buttons.add(b);
        themePanel.add(b);
        b = new JButton("Windows");
        b.addActionListener(new ThemeActionListener(b, "com.sun.java.swing.plaf.windows.WindowsLookAndFeel"));
        buttons.add(b);
        themePanel.add(b);
        b = new JButton("WindowsClassic");
        b.addActionListener(new ThemeActionListener(b, "com.sun.java.swing.plaf.windows.WindowsClassicLookAndFeel"));
        buttons.add(b);
        themePanel.add(b);
    }

    private class ThemeActionListener implements ActionListener {
        private final String theme;
        private final String text;
        private final JButton button;

        public ThemeActionListener(JButton b, String theme) {
            this.theme = theme;
            button = b;
            text = b.getText();
            listeners.add(this);
            try {
                Class<?> c = Class.forName(theme);
                b.setToolTipText(c.getName());
                Constructor<?> con = c.getDeclaredConstructor();
                con.setAccessible(true);
                LookAndFeel look = (LookAndFeel) con.newInstance();
                if (!look.isSupportedLookAndFeel()) throw new UnsupportedOperationException();
            } catch (Throwable e) {
                b.setEnabled(false);
            }
            update();
        }

        @Override
        public void actionPerformed(ActionEvent e) {
            prev = UIManager.getLookAndFeel();
            if (theme.equals(prev.getClass().getName()))
                return;
            try {
                UIManager.setLookAndFeel(theme);
                SwingUtilities.updateComponentTreeUI(SettingsWindow.this);
                prev = UIManager.getLookAndFeel();
                for (ThemeActionListener l : listeners) {
                    l.update();
                }
                return;
            } catch (Throwable ex) {
                ex.printStackTrace();
            }
            try {
                UIManager.setLookAndFeel(prev);
            } catch (Throwable ex) {
                ex.printStackTrace();
            }
        }

        void update() {
            //button.setSelected(theme.equals(prev.getClass().getName()));
            button.setText(text + (theme.equals(prev.getClass().getName()) ? '✔' : ""));
        }
    }
}
