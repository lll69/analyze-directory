package lll69.analyze.v2;

import com.google.gson.annotations.SerializedName;

import java.io.File;
import java.util.ArrayList;

import androidx.annotation.Keep;

@Keep
public class GsonData20 {
    @SerializedName("version")
    public String version;
    @SerializedName("gen")
    public String programVersion;
    @SerializedName("separator")
    public String separator;
    @SerializedName("path")
    public String path;
    @SerializedName("data")
    public ArrayList<FileItemGson> data;

    @Keep
    public GsonData20() {
    }

    public GsonData20(String programVersion) {
        version = "2.0";
        this.programVersion = programVersion;
        separator = File.separator;
    }
}
