package lll69.analyze.v1.view;

public interface FileItemBase {
    DirItemBase getParent();

    long getSize();

    String getPath();

    String getName();

    int getLevel();

    boolean isFile();
}
