package lll69.analyze.v1.view;

import java.util.ArrayList;

public interface DirItemBase extends FileItemBase {
    ArrayList<? extends FileItemBase> getFileItems();

    int getCount();

    int getDirCount();
}
