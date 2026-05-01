package lll69.analyze.v2;

import java.util.HashMap;
import java.util.Locale;

public class StringCache {
    private static final boolean ENABLE_INTERN = false;
    private static final boolean ENABLE_INTERN_MAP = false;
    private static final HashMap<char[], String> cache = new HashMap<>();
    private static final HashMap<char[], String> lowCache = new HashMap<>();
    private static final HashMap<String, String> lowStringCache = new HashMap<>();
    private static final HashMap<String, String> internCache = ENABLE_INTERN_MAP ? new HashMap<>() : null;

    public static void clear() {
        cache.clear();
        lowCache.clear();
        lowStringCache.clear();
        StringUtils.strMap.clear();
        if (ENABLE_INTERN_MAP) {
            internCache.clear();
        }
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

    public static String getLow(String str) {
        String result = lowStringCache.get(str);
        if (result == null) {
            result = str.toLowerCase(Locale.ENGLISH);
            if (str.equals(result)) {
                str = result;
            }
            lowStringCache.put(str, result);
        }
        return result;
    }

    public static String getLow(Object obj) {
        return obj instanceof char[] ? getLow((char[]) obj) : getLow(String.valueOf(obj));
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
        String result = put(ch).toLowerCase(Locale.ENGLISH);
        lowCache.put(ch, result);
        return result;
    }

    public static String intern(String str) {
        if (ENABLE_INTERN) {
            if (ENABLE_INTERN_MAP) {
                String interned = internCache.get(str);
                if (interned == null) {
                    interned = str;
                    internCache.put(str, str);
                }
                return interned;
            }
            return str.intern();
        }
        return str;
    }
}
