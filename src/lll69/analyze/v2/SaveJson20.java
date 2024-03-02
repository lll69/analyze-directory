package lll69.analyze.v2;

import com.google.gson.Gson;
import com.google.gson.stream.JsonWriter;

import java.io.File;
import java.io.IOException;
import java.io.Writer;
import java.util.ArrayList;

public class SaveJson20 {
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
        writer.name("gen").value(programVersion);
        writer.name("separator").value(separator);
        writer.name("path").value(path);
        writer.name("data").beginArray();
        for (FileItem item : items) {
            writer.beginObject();
            writer.name("f").value(item.flags);
            writer.name("n").value(StringCache.getOrNew(item.name));
            writer.name("s").value(item.size);
            writer.name("d").value(item.depth);
            writer.name("p").value(item.parent);
            writer.name("c").value(item.childCount);
            writer.endObject();
        }
        writer.endArray();
        writer.endObject();
        out.flush();
        writer.close();
    }
}
