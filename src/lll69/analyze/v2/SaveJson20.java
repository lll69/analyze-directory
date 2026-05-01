package lll69.analyze.v2;

import com.google.gson.Gson;
import com.google.gson.stream.JsonWriter;

import java.io.File;
import java.io.IOException;
import java.io.Writer;
import java.util.ArrayList;

public class SaveJson20 {
    public static final String PROGRAM = "AnalyzeDirectory";
    public static final String JSON_VERSION = "2.0";
    public String version;
    public String programVersion;
    public String separator;
    public String path;
    public ArrayList<FileItem> items = new ArrayList<>();

    public SaveJson20(String programVersion) {
        version = JSON_VERSION;
        this.programVersion = programVersion;
        separator = File.separator;
    }

    public void write(Writer out) throws IOException {
        JsonWriter writer = new Gson().newJsonWriter(out);
        writer.beginObject();
        writer.name("version").value(version);
        writer.name("program").value(PROGRAM);
        writer.name("gen").value(programVersion);
        writer.name("separator").value(separator);
        writer.name("path").value(path);
        writeDesc(writer);
        writer.name("data").beginArray();
        for (FileItem item : items) {
            writer.beginObject();
            writer.name("f").value(item.flags);
            writer.name("n").value(StringCache.getOrNew(item.name));
            writer.name("s").value(item.size);
            writer.name("d").value(item.depth);
            writer.name("p").value(item.parent);
            writer.name("c").value(item.childCount);
            if (item.lastModified != 0) {
                writer.name("m").value(item.lastModified);
            }
            writer.endObject();
        }
        writer.endArray();
        writer.endObject();
        out.flush();
        writer.close();
    }

    private void writeDesc(JsonWriter writer) throws IOException {
        writer.name("desc").beginObject();
        writer.name("n").value("name");
        writer.name("s").value("size");
        writer.name("d").value("depth");
        writer.name("p").value("parent");
        writer.name("c").value("childCount");
        writer.name("m").value("lastModified");
        writer.name("f").beginObject();
        writer.name("DIR").value(FileItem.DIR);
        writer.name("LINK").value(FileItem.LINK);
        if ("/".equals(separator)) {
            writer.name("IRUSR").value(FileItem.OWNER_READ);
            writer.name("IWUSR").value(FileItem.OWNER_WRITE);
            writer.name("IXUSR").value(FileItem.OWNER_EXECUTE);
            writer.name("IRGRP").value(FileItem.GROUP_READ);
            writer.name("IWGRP").value(FileItem.GROUP_WRITE);
            writer.name("IXGRP").value(FileItem.GROUP_EXECUTE);
            writer.name("IROTH").value(FileItem.OTHERS_READ);
            writer.name("IWOTH").value(FileItem.OTHERS_WRITE);
            writer.name("IXOTH").value(FileItem.OTHERS_EXECUTE);
        }
        writer.endObject().endObject();
    }
}
