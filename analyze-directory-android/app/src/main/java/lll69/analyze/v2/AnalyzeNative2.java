package lll69.analyze.v2;

import java.lang.annotation.Native;
import java.util.concurrent.atomic.AtomicInteger;

import androidx.annotation.Keep;

public class AnalyzeNative2 {
    private static final AtomicInteger lastId = new AtomicInteger();
    private static native void nativeInitClass();

    static {
        System.loadLibrary("analyze");
        nativeInitClass();
    }

    @Native
    @Keep
    public final int id;
    private String lastPath;

    public AnalyzeNative2() {
        id = lastId.getAndIncrement();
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
     * @return 项目名称，null为失败
     */
    public native String getItemAt(FileItem out, int position) throws IndexOutOfBoundsException;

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

    private native int saveJson(String rootPath, String writePath);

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
}
