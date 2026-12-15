package lll69.analyze.v2;

import com.google.gson.annotations.SerializedName;

import androidx.annotation.Keep;

public class FileItemGson {
    @SerializedName("f")
    public int flags;
    @SerializedName("n")
    public String name;
    @SerializedName("s")
    public long size;
    @SerializedName("d")
    public short depth;
    @SerializedName("p")
    public int parent;
    @SerializedName("c")
    public int childCount;
    @SerializedName("m")
    public long lastModified;

    public static void copyFrom(FileItemGson to, FileItem item) {
        to.flags = item.flags;
        to.name = String.valueOf(item.name);
        to.size = item.size;
        to.depth = item.depth;
        to.parent = item.parent;
        to.childCount = item.childCount;
        to.lastModified = item.lastModified;
    }

    public static void copyTo(FileItemGson item, FileItem to) {
        to.flags = item.flags;
        to.name = StringCache.intern(item.name);
        to.size = item.size;
        to.depth = item.depth;
        to.parent = item.parent;
        to.childCount = item.childCount;
        to.lastModified = item.lastModified;
    }

    public static void clear(FileItemGson item) {
        item.flags = 0;
        item.name = null;
        item.size = 0;
        item.depth = 0;
        item.parent = 0;
        item.childCount = 0;
        item.lastModified = 0;
    }

    public static void copy(FileItem item, FileItem source) {
        item.flags = source.flags;
        item.name = source.name;
        item.size = source.size;
        item.depth = source.depth;
        item.parent = source.parent;
        item.childCount = source.childCount;
        item.lastModified = source.lastModified;
    }
}
