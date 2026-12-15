package lll69.analyze.v2;

import com.google.gson.Gson;
import com.google.gson.stream.JsonReader;
import com.google.gson.stream.JsonToken;

import java.io.FileInputStream;
import java.io.IOException;
import java.io.InputStreamReader;
import java.io.Reader;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;

public class ReadJson20 {
    public static final String JSON_VERSION = SaveJson20.JSON_VERSION;
    public static final int READ_UNSUPPORTED_VERSION = -1;
    public static final int READ_SUCCESS = 0;
    public static final int READ_VERSION_1 = 1;
    public String version;
    public String programVersion;
    public String separator;
    public String path;
    public ArrayList<FileItem> items = new ArrayList<>();
    public int startIndex = 0;

    public int read(Reader in) throws IOException {
        JsonReader reader = new Gson().newJsonReader(in);
        reader.beginObject();
        String name = null;
        String value;
        loop:
        while (true) {
            switch (reader.peek()) {
                case NAME:
                    name = reader.nextName();
                    break;
                case STRING:
                    value = reader.nextString();
                    if (name != null) switch (name) {
                        case "version":
                            version = value;
                            if (value != null && value.startsWith("1.")) {
                                reader.close();
                                return READ_VERSION_1;
                            } else if (value == null || Utils2.MAX_JSON_VERSION.compareTo(version) < 0 || "2.0".compareTo(version) > 0) {
                                return READ_UNSUPPORTED_VERSION;
                            }
                            break;
                        case "gen":
                            programVersion = value;
                            break;
                        case "separator":
                            separator = value;
                            break;
                        case "path":
                            path = value;
                            break;
                    }
                    break;
                case BEGIN_ARRAY:
                    if ("data".equals(name))
                        readData(reader);
                    break;
                case BEGIN_OBJECT:
                    if ("desc".equals(name)) {
                        reader.skipValue();
                    }
                    break;
                case END_OBJECT:
                    reader.endObject();
                    break loop;
            }
        }
        reader.close();
        return READ_SUCCESS;
    }

    private void readData(JsonReader reader) throws IOException {
        reader.beginArray();
        int index = 0;
        String name = null;
        FileItem item = null;
        while (true) {
            JsonToken token = reader.peek();
            switch (token) {
                case BEGIN_OBJECT:
                    reader.beginObject();
                    item = new FileItem();
                    break;
                case NAME:
                    name = reader.nextName();
                    break;
                case NUMBER:
                    if (name != null && item != null) switch (name) {
                        case "f"://flags
                            item.flags = reader.nextInt();
                            break;
                        case "s"://size
                            item.size = reader.nextLong();
                            break;
                        case "d"://depth
                            item.depth = (short) reader.nextInt();
                            break;
                        case "p"://parent
                            item.parent = reader.nextInt();
                            break;
                        case "c"://childCount
                            item.childCount = reader.nextInt();
                            break;
                        case "m"://lastModified
                            item.lastModified = reader.nextLong();
                            break;
                    }
                    break;
                case NULL:
                    reader.nextNull();
                    break;
                case STRING:
                    if (item != null && "n".equals(name))
                        item.name = StringCache.intern(reader.nextString());
                    break;
                case END_OBJECT:
                    if (index >= startIndex)
                        items.add(item);
                    index++;
                    item = null;
                    reader.endObject();
                    break;
                case END_ARRAY:
                    reader.endArray();
                    return;
            }
        }
    }

    public static void main(String[] args) throws IOException {
        ReadJson20 read = new ReadJson20();
        read.read(new InputStreamReader(new FileInputStream(args[0]), StandardCharsets.UTF_8));
        AnalyzeFrame frame = new AnalyzeFrame();
        frame.thread = new AnalyzeThread();
        frame.thread.windows.add(frame);
        frame.thread.file = read.path;
        frame.thread.separator = read.separator.charAt(0);
        frame.thread.items = read.items;
        frame.thread.finished = true;
        frame.setVisible(true);
    }
}
