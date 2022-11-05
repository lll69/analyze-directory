package lll69.analyze.view;

import java.util.ArrayList;

public interface DirItemBase extends FileItemBase {
    ArrayList<? extends FileItemBase> getFileItems();
}
