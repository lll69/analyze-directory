

package lll69.fileexplorer;

import android.content.Context;
import android.net.Uri;
import android.webkit.MimeTypeMap;

import com.ipaulpro.afilechooser.utils.FileUtils;

import java.io.File;

import androidx.annotation.NonNull;

public class FileUtil {

    public static String getPath(@NonNull Context context, Uri uri) {
        if (uri == null) return null;
        String path = null;
        try {
            path = FileUtils.getPath(context, uri);
        } catch (Exception e) {
            e.printStackTrace();
        }
        if (path != null)
            return path;
        String authority = uri.getAuthority();
        return null;
    }

    public static class FileSize {
        public File file;
        public long size;
        public double sizeDouble;
        public String sizeUnit;

        FileSize(File file) {
            this.file = file;
        }
    }

    public static FileSize getSize(File file) {
        long size = file.length();
        final long k = 1024;
        final double kb = k;
        final double mb = k * k;
        final double gb = k * k * k;
        final double tb = k * k * k * k;
        FileSize result = new FileSize(file);
        if (size < kb) {
            result.sizeUnit = "B";
            result.sizeDouble = size;
        } else if (size < mb) {
            result.sizeUnit = "KB";
            result.sizeDouble = size / kb;
        } else if (size < gb) {
            result.sizeUnit = "MB";
            result.sizeDouble = size / mb;
        } else if (size < tb) {
            result.sizeUnit = "GB";
            result.sizeDouble = size / gb;
        } else {
            result.sizeUnit = "TB";
            result.sizeDouble = size / tb;
        }
        result.size = Math.round(result.sizeDouble);
        return result;
    }

    public static String getExtension(String name) {

        if (name == null) return null;
        int index = name.lastIndexOf('.');
        if (index == -1) return null;
        else if (index + 1 >= name.length()) return null;
        return name.substring(index + 1);

        //return MimeTypeMap.getFileExtensionFromUrl(Util.FILE + name);
    }
}
