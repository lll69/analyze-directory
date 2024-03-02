package lll69.analyze.v2;

import java.util.HashMap;

public class StringCache {
    private static final HashMap<char[], String> cache = new HashMap<>();
    private static final HashMap<char[], String> lowCache = new HashMap<>();

    public static void clear() {
        cache.clear();
        lowCache.clear();
    }

    public static String get(Object obj) {
        return obj instanceof char[] ? get((char[]) obj) : String.valueOf(obj);
    }

    public static String get(char[] ch) {
        String result = cache.get(ch);
        if (result == null)
            result = put(ch);
        return result;
    }

    public static String getOrNew(Object obj) {
        return obj instanceof char[] ? getOrNew((char[]) obj) : String.valueOf(obj);
    }

    public static String getOrNew(char[] ch) {
        String result = cache.get(ch);
        if (result == null)
            result = String.valueOf(ch);
        return result;
    }

    public static String getLow(Object obj) {
        return obj instanceof char[] ? getLow((char[]) obj) : getLow(StringUtils.toCharArray(String.valueOf(obj)));
    }

    public static String getLow(char[] ch) {
        String result = lowCache.get(ch);
        if (result == null)
            result = putLow(ch);
        return result;
    }

    public static String put(char[] ch) {
        String result = String.valueOf(ch);
        cache.put(ch, result);
        return result;
    }

    public static char[] put(String str) {
        char[] result = StringUtils.toCharArray(str);
        cache.put(result, str);
        return result;
    }

    public static String putLow(char[] ch) {
        String result = put(ch).toLowerCase();
        lowCache.put(ch, result);
        return result;
    }
}
