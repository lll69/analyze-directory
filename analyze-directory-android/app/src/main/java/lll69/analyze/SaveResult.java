package lll69.analyze;

import com.google.gson.Gson;
import com.google.gson.reflect.TypeToken;
import com.google.gson.stream.JsonWriter;

import java.io.BufferedWriter;
import java.io.File;
import java.io.FileOutputStream;
import java.io.IOException;
import java.io.OutputStreamWriter;
import java.lang.reflect.Type;
import java.nio.charset.StandardCharsets;

import androidx.annotation.NonNull;

public class SaveResult extends Thread {
    public final DirItem root;
    public final File file;
    public final Gson gson;
    JsonWriter writer;
    long written = 0;
    boolean end;

    public SaveResult(DirItem root, File file) {
        this.root = root;
        this.file = file;
        try {
            file.getParentFile().mkdirs();
            file.delete();
            file.createNewFile();
        } catch (IOException e) {
            e.printStackTrace();
        }
        gson = new Gson();
    }

    @Override
    public void run() {
        try (FileOutputStream fo = new FileOutputStream(file);
             OutputStreamWriter ow = new OutputStreamWriter(fo, StandardCharsets.UTF_8);
             BufferedWriter bw = new BufferedWriter(ow);
             JsonWriter w = gson.newJsonWriter(bw)) {
            writer = w;
            writer.beginObject();
            write("version", "1.2");
            writer.name("info");
            write(root);
            writer.endObject();
        } catch (Throwable e) {
            e.printStackTrace();
        }
        end = true;
    }

    public long getWritten() {
        return written;
    }

    public static String stringOrNull(Object obj) {
        return obj == null ? null : obj.toString();
    }

    private void write(String name, Object value) throws IOException {
        writer.name(name);
        writer.value(stringOrNull(value));
    }

    private void write(FileItem item) throws IOException {
        writer.beginObject();
        write("path", item.path);
        write("isFile", item.isFile);
        write("isLink", item.isLink);
        if (item instanceof DirItem) {
            DirItem dir = (DirItem) item;
            write("size", dir.tempSize);
            write("count", dir.count);
            write("dirCount", dir.dirCount);
            writer.name("items");
            writer.beginArray();
            for (FileItem fi : dir.fileItems) {
                write(fi);
            }
            writer.endArray();
        } else {
            write("size", item.fileSize);
            write("count", 1);
        }
        writer.endObject();
        written++;
    }
}
