package lll69.analyze.v2;

import lll69.analyze.androidx.collection.LruCacheX;

import java.util.HashMap;
import java.util.Locale;

public class StringCache {
    private static final boolean ENABLE_INTERN = false;
    private static final boolean ENABLE_INTERN_MAP = false;
    private static final LruCacheX<String, String> lowStringCache = new LruCacheX<>(256);
    private static final HashMap<String, String> internCache = ENABLE_INTERN_MAP ? new HashMap<>() : null;

    public static void clear() {
        lowStringCache.evictAll();
        if (ENABLE_INTERN_MAP) {
            internCache.clear();
        }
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

    public static String getLow(CharSequence obj) {
        return getLow(String.valueOf(obj));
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
