package lll69.analyze.v2;

import java.io.IOException;
import java.io.OutputStream;
import java.lang.annotation.Native;
import java.util.concurrent.atomic.AtomicInteger;

import androidx.annotation.Keep;
import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.collection.LruCache;

public class AnalyzeNative2 {
    private static final AtomicInteger lastId = new AtomicInteger();

    private static native void nativeInitClass();

    static {
        System.loadLibrary("analyze");
        nativeInitClass();
    }

    @Keep
    public final int id;
    private String lastPath;
    private final LruCache<NativeString, String> itemNameCache;

    public AnalyzeNative2() {
        id = lastId.getAndIncrement();
        itemNameCache = new LruCache<>(256);
        nativeInit();
    }

    private native void nativeInit();

    public String getLastPath() {
        return lastPath;
    }

    /**
     * 获取指定路径的真实路径
     *
     * @param path 路径
     */
    public static native String getRealPath(String path);

    /**
     * 分析文件夹
     *
     * @param path 路径
     * @return 文件夹总数
     */
    public int analyzePath(String path) {
        lastPath = getRealPath(path);
        return analyze(lastPath);
    }

    private native int analyze(String path);

    /**
     * @return 项目总数
     */
    public native int getCount();

    /**
     * 获取指定位置项目
     *
     * @param out      写入的项目
     * @param position 位置
     * @return 项目名称
     */
    public native String getItemAt(FileItem out, int position) throws IndexOutOfBoundsException;

    /**
     * 获取指定位置项目名称
     *
     * @param position 位置
     * @return 项目名称
     */
    public native String getItemNameAt(int position) throws IndexOutOfBoundsException;

    /**
     * 复制大小到数组的0位置
     *
     * @param out      写入大小数组
     * @param startPos 复制开始位置
     * @param len      长度
     * @return 是否成功
     */
    public native boolean copySizes(long[] out, int startPos, int len) throws IndexOutOfBoundsException;

    /**
     * 复制修改时间到数组的0位置
     *
     * @param out      写入数组
     * @param startPos 复制开始位置
     * @param len      长度
     * @return 是否成功
     */
    public native boolean copyLastModifiedTimes(long[] out, int startPos, int len) throws IndexOutOfBoundsException;

    /**
     * 复制子项目数量到数组的0位置
     *
     * @param out      写入数组
     * @param startPos 复制开始位置
     * @param len      长度
     * @return 是否成功
     */
    public native boolean copyChildCounts(int[] out, int startPos, int len) throws IndexOutOfBoundsException;

    /**
     * 复制项目到数组的0位置
     *
     * @param out      写入项目数组
     * @param startPos 复制开始位置
     * @param len      长度
     * @return 是否成功
     */
    public native boolean copyItems(FileItem[] out, int startPos, int len) throws IndexOutOfBoundsException;

    /**
     * 保存JSON
     *
     * @param writePath 写入JSON路径
     * @return 成功为0
     */
    public int saveJson(String writePath) {
        return saveJson(lastPath, writePath);
    }

    /**
     * 保存JSON
     *
     * @param jStream 写入JSON
     */
    public void saveJson(OutputStream jStream) throws IOException {
        saveJson(lastPath, jStream);
    }

    private native int saveJson(String rootPath, String writePath);

    private native void saveJson(String rootPath, OutputStream jStream) throws IOException;

    /**
     * 清除结果
     */
    private native void nativeFinalize();

    public static native String strError(int err);

    @Override
    protected void finalize() throws Throwable {
        nativeFinalize();
        super.finalize();
    }

    // used by native
    @Keep
    private CharSequence createNativeString(int itemIndex) {
        return new NativeString(itemIndex);
    }

    String getCachedItemName(NativeString string) {
        String name = itemNameCache.get(string);
        if (name == null) {
            name = getItemNameAt(string.itemIndex);
            itemNameCache.put(string, name);
        }
        return name;
    }

    private class NativeString implements CharSequence {
        final int itemIndex;

        NativeString(int itemIndex) {
            this.itemIndex = itemIndex;
        }

        @Override
        public int length() {
            return toString().length();
        }

        @Override
        public char charAt(int index) {
            return toString().charAt(index);
        }

        @Override
        public CharSequence subSequence(int start, int end) {
            return toString().subSequence(start, end);
        }

        @Override
        public String toString() {
            return getCachedItemName(this);
        }

        @Override
        public int hashCode() {
            return itemIndex;
        }

        @Override
        public boolean equals(Object obj) {
            return obj == this || (obj instanceof NativeString && ((NativeString) obj).itemIndex == itemIndex);
        }
    }

    public static class ErrnoException extends RuntimeException {
        public final int errno;

        public ErrnoException(int errno) {
            super(errno + " (" + strError(errno) + ')');
            this.errno = errno;
        }
    }
}
