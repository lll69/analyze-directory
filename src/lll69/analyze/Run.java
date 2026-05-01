package lll69.analyze;

import java.io.File;
import java.util.Arrays;

import javax.swing.*;
import javax.swing.filechooser.FileSystemView;

import lll69.analyze.v1.Utils;
import lll69.analyze.v2.AnalyzeFrame;
import lll69.analyze.v2.Utils2;

public class Run {
    public static void main(String[] args) {
        SwingUtilities.invokeLater(new Runnable(){
            @Override
            public void run(){
                AnalyzeFrame.setLookAndFeel(UIManager.getSystemLookAndFeelClassName());
                Utils.changeTheme = File.separatorChar != '\\';
                Utils2.changeTheme = File.separatorChar != '\\';
                boolean handled = false;
                if (args.length > 0) {
                    for (String arg : args) {
                        File file = new File(arg);
                        if (file.exists()) {
                            if (file.isDirectory()) {
                                if (File.separatorChar == '\\' && arg.length() == 2 && arg.charAt(1) == ':') {
                                    file = new File(arg + '\\');
                                }
                                AnalyzeFrame frame = new AnalyzeFrame();
                                frame.setVisible(true);
                                frame.analyze(file);
                                handled = true;
                            } else {
                                AnalyzeFrame frame = new AnalyzeFrame();
                                frame.setVisible(true);
                                frame.loadJson(arg);
                                handled = true;
                            }
                        }
                    }
                }
                if (!handled) {
                    new AnalyzeFrame().setVisible(true);
                }
            }
        });
    }
}
