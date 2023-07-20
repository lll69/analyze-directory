package lll69.analyze.v2;

import java.awt.*;
import java.awt.datatransfer.DataFlavor;
import java.awt.dnd.DnDConstants;
import java.awt.dnd.DropTarget;
import java.awt.dnd.DropTargetDragEvent;
import java.awt.dnd.DropTargetDropEvent;
import java.io.File;
import java.lang.reflect.Field;
import java.util.List;

import javax.swing.*;
import javax.swing.plaf.OptionPaneUI;

public class DragOptionPane extends JOptionPane {

    public static String showInputDialog(Component parentComponent, Object message, String title, int messageType, Object initialSelectionValue, boolean isFile)
            throws HeadlessException {
        DropTarget origin = parentComponent.getDropTarget();
        parentComponent.setDropTarget(null);
        parentComponent.setVisible(false);

        JOptionPane pane = new JOptionPane(message, messageType,
                OK_CANCEL_OPTION, null,
                null, null);

        pane.setWantsInput(true);
        pane.setInitialSelectionValue(initialSelectionValue);
        JDialog dialog = pane.createDialog(title);
        class Drop extends DropTarget {
            @Override
            public synchronized void dragEnter(DropTargetDragEvent dtde) {
                Component focus = dialog.getFocusOwner();
                if (focus instanceof JTextField) {
                    focus.transferFocus();
                }
                super.dragEnter(dtde);
            }

            @Override
            public synchronized void drop(DropTargetDropEvent e) {
                try {
                    e.acceptDrop(DnDConstants.ACTION_COPY);
                    java.util.List<File> files = (List<File>) e.getTransferable().getTransferData(DataFlavor.javaFileListFlavor);
                    if (files.size() == 1) {
                        File file = files.get(0);
                        if (file.exists()) {
                            if (file.isDirectory()) {
                                if (!isFile) {
                                    pane.setInputValue(file.getPath());
                                    dialog.dispose();
                                }
                            } else if (isFile) {
                                pane.setInputValue(file.getPath());
                                dialog.dispose();
                            }
                        }
                    }
                } catch (Throwable ex) {
                    ex.printStackTrace();
                }
            }
        }
        try {
            OptionPaneUI ui = pane.getUI();
            Field field = ui.getClass().getDeclaredField("inputComponent");
            field.setAccessible(true);
            ((JComponent) field.get(ui)).setDropTarget(new Drop());
        } catch (Throwable e) {
            e.printStackTrace();
        }

        dialog.show();
        dialog.dispose();

        Object value = pane.getInputValue();

        parentComponent.setDropTarget(origin);
        parentComponent.setVisible(true);
        if (value == UNINITIALIZED_VALUE || value == null) {
            return null;
        }

        return value.toString();
    }
}
