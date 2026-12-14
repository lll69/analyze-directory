package lll69.analyze.v2;

import lll69.analyze.ui.FontScale;
import lll69.analyze.ui.FontScaleListener;
import lll69.analyze.v1.Utils;
import uk.co.timwise.wraplayout.WrapLayout;

import javax.swing.*;
import java.awt.*;
import java.awt.event.ActionEvent;
import java.awt.event.ActionListener;
import java.lang.reflect.Constructor;
import java.text.NumberFormat;
import java.text.ParseException;
import java.util.ArrayList;
import java.util.Locale;

public class SettingsWindow2 extends JDialog {
    LookAndFeel prev;
    final Box box;
    final Box themeSettingPanel;
    final JPanel themePanel;
    final JPanel explorerPanel;
    final JCheckBox changeTheme;
    final JPanel fontScalePanel, tableRowScalePanel;
    final JFormattedTextField fontScaleField, tableRowScaleField;
    final JButton fontScaleApplyButton, tableRowScaleApplyButton;
    final ArrayList<ThemeActionListener> listeners = new ArrayList<>();
    final ArrayList<JButton> buttons = new ArrayList<>();

    public SettingsWindow2(Frame owner) {
        super(owner, "设置", true);
        setSize(400, 800);
        setLocationRelativeTo(null);
        add(box = new Box(BoxLayout.Y_AXIS));
        prev = UIManager.getLookAndFeel();
        box.add(themeSettingPanel = new Box(BoxLayout.Y_AXIS));
        themeSettingPanel.setBorder(BorderFactory.createTitledBorder("主题"));
        themeSettingPanel.add(themePanel = new JPanel(new WrapLayout()), BorderLayout.NORTH);
        addThemeButtons();
        themePanel.add(changeTheme = new JCheckBox("选择文件时改变主题为Metal", Utils2.changeTheme));
        changeTheme.addActionListener(e -> {
            Utils.changeTheme = changeTheme.isSelected();
            Utils2.changeTheme = changeTheme.isSelected();
        });
        themeSettingPanel.add(fontScalePanel = new JPanel(new BorderLayout()), BorderLayout.SOUTH);
        fontScalePanel.add(new JLabel("字体缩放"), BorderLayout.WEST);
        fontScalePanel.add(fontScaleField = new JFormattedTextField(NumberFormat.getPercentInstance(Locale.ROOT)));
        fontScalePanel.add(fontScaleApplyButton = new JButton("应用"), BorderLayout.EAST);
        fontScaleField.setValue(FontScale.scale);
        ActionListener fontScaleListener = e -> {
            float newScale;
            try {
                fontScaleField.commitEdit();
                newScale = ((Number) fontScaleField.getValue()).floatValue();
            } catch (ParseException | NumberFormatException | ClassCastException ignored) {
                return;
            }
            if (Float.isFinite(newScale)) {
                FontScale.scale = newScale;
                FontScale.applyScale();
                updateAllWindows();
            }
        };
        fontScaleField.addActionListener(fontScaleListener);
        fontScaleApplyButton.addActionListener(fontScaleListener);
        fontScalePanel.setMaximumSize(new Dimension(Integer.MAX_VALUE, fontScalePanel.getPreferredSize().height));
        themeSettingPanel.add(tableRowScalePanel = new JPanel(new BorderLayout()), BorderLayout.SOUTH);
        tableRowScalePanel.add(new JLabel("行高缩放"), BorderLayout.WEST);
        tableRowScalePanel.add(tableRowScaleField = new JFormattedTextField(NumberFormat.getPercentInstance(Locale.ROOT)));
        tableRowScalePanel.add(tableRowScaleApplyButton = new JButton("应用"), BorderLayout.EAST);
        tableRowScaleField.setValue(FontScale.tableRowScale);
        ActionListener tableRowScaleListener = e -> {
            float newScale;
            try {
                tableRowScaleField.commitEdit();
                newScale = ((Number) tableRowScaleField.getValue()).floatValue();
            } catch (ParseException | NumberFormatException | ClassCastException ignored) {
                return;
            }
            if (Float.isFinite(newScale)) {
                FontScale.tableRowScale = newScale;
                FontScale.applyScale();
                updateAllWindows();
            }
        };
        tableRowScaleField.addActionListener(tableRowScaleListener);
        tableRowScaleApplyButton.addActionListener(tableRowScaleListener);
        tableRowScalePanel.setMaximumSize(new Dimension(Integer.MAX_VALUE, tableRowScalePanel.getPreferredSize().height));
        box.add(explorerPanel = new JPanel(new FlowLayout()));
        explorerPanel.setBorder(BorderFactory.createTitledBorder("资源管理器设置"));
    }

    void updateAllWindows() {
        SwingUtilities.updateComponentTreeUI(this);
        for (Window window : Window.getWindows()) {
            if (window != this) SwingUtilities.updateComponentTreeUI(window);
            if (window instanceof FontScaleListener) {
                ((FontScaleListener) window).onFontScaleChange();
            }
        }
    }

    void addThemeButtons() {
        JButton b = new JButton("系统");
        b.addActionListener(new ThemeActionListener(b, UIManager.getSystemLookAndFeelClassName(), true));
        buttons.add(b);
        themePanel.add(b);

        UIManager.LookAndFeelInfo[] infoArray = UIManager.getInstalledLookAndFeels();
        for (UIManager.LookAndFeelInfo info : infoArray) {
            String className = info.getClassName();
            if (className == null) continue;
            String name = info.getName();
            if (name == null) name = className;
            b = new JButton(name);
            b.addActionListener(new ThemeActionListener(b, className, true));
            buttons.add(b);
            themePanel.add(b);
        }
        b = new JButton("无主题");
        b.addActionListener(new ThemeActionListener(b, "javax.swing.plaf.synth.SynthLookAndFeel", false));
        b.setVisible(false);
        buttons.add(b);
        themePanel.add(b);
    }

    private class ThemeActionListener implements ActionListener {
        private final String theme;
        private final String text;
        private final JButton button;

        public ThemeActionListener(JButton b, String theme, boolean enable) {
            this.theme = theme;
            button = b;
            text = b.getText();
            listeners.add(this);
            if (!enable) {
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
                FontScale.applyScale();
                updateAllWindows();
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
                FontScale.applyScale();
            } catch (Throwable ex) {
                ex.printStackTrace();
            }
        }

        void update() {
            button.setText(text + (theme.equals(prev.getClass().getName()) ? "✔" : ""));
        }
    }
}
