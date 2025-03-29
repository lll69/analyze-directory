/*
 * Copyright 2022 lll69
 *
 * Licensed under the Apache License, Version 2.0 (the "License");
 * you may not use this file except in compliance with the License.
 * You may obtain a copy of the License at
 *
 *     http://www.apache.org/licenses/LICENSE-2.0
 *
 * Unless required by applicable law or agreed to in writing, software
 * distributed under the License is distributed on an "AS IS" BASIS,
 * WITHOUT WARRANTIES OR CONDITIONS OF ANY KIND, either express or implied.
 * See the License for the specific language governing permissions and
 * limitations under the License.
 */

package lll69.analyze.tools;

public class SizeUtil {
    public static final long KB = 1024;
    public static final long MB = KB * KB;
    public static final long GB = MB * KB;
    public static final long TB = GB * KB;

    public static String formatSize(long size, int digit) {
        if (size >= TB)
            return String.format("%." + digit + "fTB", (double) size / TB);
        else if (size >= GB)
            return String.format("%." + digit + "fGB", (double) size / GB);
        else if (size >= MB)
            return String.format("%." + digit + "fMB", (double) size / MB);
        else if (size >= KB)
            return String.format("%." + digit + "fKB", (double) size / KB);
        return size + "B";
    }

    public static String formatSize(long size) {
        if (size >= TB)
            return String.format("%.3fTB", (double) size / TB);
        else if (size >= GB)
            return String.format("%.3fGB", (double) size / GB);
        else if (size >= MB)
            return String.format("%.3fMB", (double) size / MB);
        else if (size >= KB)
            return String.format("%.3fKB", (double) size / KB);
        return size + "B";
    }
}
