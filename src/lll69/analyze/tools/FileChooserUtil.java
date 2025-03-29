package lll69.analyze.tools;

import java.awt.*;
import java.io.File;

import javax.swing.*;
import javax.swing.plaf.metal.MetalLookAndFeel;

import lll69.analyze.v2.AnalyzeFrame;
import lll69.analyze.v2.Utils2;

public class FileChooserUtil {
    public static File openFileChooser(Component parent) {
        LookAndFeel laf = UIManager.getLookAndFeel();
        if (!(laf instanceof MetalLookAndFeel) && Utils2.changeTheme)
            AnalyzeFrame.setLookAndFeel("javax.swing.plaf.metal.MetalLookAndFeel");
        JFileChooser chooser = new JFileChooser();
        chooser.setFileHidingEnabled(false);
        chooser.showOpenDialog(parent);
        if (!(laf instanceof MetalLookAndFeel) && Utils2.changeTheme)
            AnalyzeFrame.setLookAndFeel(laf);
        return chooser.getSelectedFile();
    }

    public static File[] openMultiFileChooser(Component parent) {
        LookAndFeel laf = UIManager.getLookAndFeel();
        if (!(laf instanceof MetalLookAndFeel) && Utils2.changeTheme)
            AnalyzeFrame.setLookAndFeel("javax.swing.plaf.metal.MetalLookAndFeel");
        JFileChooser chooser = null;
        try {
            chooser = new JFileChooser();
            chooser.setFileHidingEnabled(false);
            chooser.setMultiSelectionEnabled(true);
            chooser.showOpenDialog(parent);
        } catch (InternalError e) {
            e.printStackTrace();
            JOptionPane.showMessageDialog(parent, "无法选择文件: " + e, "", JOptionPane.ERROR_MESSAGE);
            return null;
        }
        if (!(laf instanceof MetalLookAndFeel) && Utils2.changeTheme)
            AnalyzeFrame.setLookAndFeel(laf);
        File[] files = chooser.getSelectedFiles();
        if (files != null && files.length != 0) return files;
        File file = chooser.getSelectedFile();
        return file != null ? new File[]{file} : null;
    }
}
