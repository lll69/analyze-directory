package lll69.analyze.v1.view;

import com.google.gson.Gson;
import com.google.gson.annotations.SerializedName;

import java.io.*;
import java.nio.charset.StandardCharsets;
import java.util.LinkedList;
import java.util.Locale;
import java.util.Objects;
import java.util.Queue;
import java.util.zip.GZIPInputStream;

import lll69.analyze.v1.SaveResult;

public class LoadResult extends Thread {
    public final File file;
    public final Gson gson;
    public Input in;
    public Info info;
    boolean end;

    public LoadResult(File file) {
        this.file = file;
        gson = new Gson();
    }

    private void addName(char split, FileItemWithGson item) {
        if (item.name != null) return;
        String[] names = item.path.split(split == '\\' ? "\\\\" : String.valueOf(split));
        if (names.length < 2)
            item.name = item.path;
        else if (names.length == 2 && "".equals(names[0]) && "".equals(names[1]))
            item.name = item.path;
        else if ("".equals(names[names.length - 1]))
            item.name = names[names.length - 2];
        else
            item.name = names[names.length - 1];
        if (item.name == null || "".equals(item.name)) {
            item.name = item.path;
        }
    }

    private void addInfo(DirItemWithGson item) {
        char split = item.path.contains("/") ? '/' : '\\';
        Queue<DirItemWithGson> q = new LinkedList<>();
        q.add(item);
        while (!q.isEmpty()) {
            item = q.poll();
            addName(split, item);
            for (int i = 0; i < item.fileItems.size(); i++) {
                FileItemWithGson fi = item.fileItems.get(i);
                addName(split, fi);
                fi.parent = item;
                fi.level = item.level + 1;
                if (!fi.isFile) {
                    item.fileItems.set(i, fi = new DirItemWithGson(fi.path, fi.name, item, fi.size, fi.isFile, fi.isLink, fi.count, fi.dirCount, fi.perm, fi.fileItems));
                    q.add((DirItemWithGson) fi);
                }
            }
        }
    }

    @Override
    public void run() {
        try {
            FileInputStream fi = new FileInputStream(file);
            in = new Input(fi);
            InputStreamReader or = new InputStreamReader(file.getPath().toLowerCase(Locale.ROOT).endsWith(".json.gz") ? new GZIPInputStream(in) : in, StandardCharsets.UTF_8);
            BufferedReader br = new BufferedReader(or);
            info = gson.fromJson(br, Info.class);
            if (SaveResult.JSON_VERSION.compareTo(Objects.requireNonNull(info.version, "version")) < 0) {
                throw new UnsupportedVersionException(info.version);
            }
            Objects.requireNonNull(info.dirItem.fileItems);
            addInfo(info.dirItem);
        } catch (Throwable e) {
            e.printStackTrace();
            if (getUncaughtExceptionHandler() != getThreadGroup()) {
                getUncaughtExceptionHandler().uncaughtException(this, e);
            }
        }
        end = true;
    }

    public long getRead() {
        return in.getRead();
    }

    public static String stringOrNull(Object obj) {
        return obj == null ? null : obj.toString();
    }

    public static class Input extends FilterInputStream {
        private long read = 0;

        public long getRead() {
            return read;
        }

        protected Input(InputStream in) {
            super(in);
        }

        @Override
        public int read() throws IOException {
            int result = super.read();
            if (result != -1) read++;
            return result;
        }

        @Override
        public int read(byte[] b, int off, int len) throws IOException {
            int result = super.read(b, off, len);
            if (result != -1) read += result;
            return result;
        }
    }

    public static class UnsupportedVersionException extends RuntimeException {
        public UnsupportedVersionException(String message) {
            super(message);
        }
    }

    public static class Info {
        @SerializedName("version")
        public String version;
        @SerializedName("info")
        public DirItemWithGson dirItem;
    }

}
