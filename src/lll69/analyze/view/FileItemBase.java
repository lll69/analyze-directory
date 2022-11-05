package lll69.analyze.view;

public interface FileItemBase {
    DirItemBase getParent();

    long getSize();

    String getPath();

    String getName();

    int getLevel();

    boolean isFile();
}
