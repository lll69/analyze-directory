package lll69.analyze.v2;

import java.lang.reflect.Field;

public class StringUtils {
    private static final Field valueField;

    static {
        Field field;
        try {
            field = String.class.getDeclaredField("value");
            field.setAccessible(true);
            if (field.getType() != char[].class) throw new AssertionError();
        } catch (Throwable e) {
            field = null;
            e.printStackTrace();
        }
        valueField = field;
    }

    public static char[] toCharArray(String str) {
        if (valueField != null) {
            try {
                return (char[]) valueField.get(str);
            } catch (Throwable ignored) {
            }
        }
        return str.toCharArray();
    }
}
