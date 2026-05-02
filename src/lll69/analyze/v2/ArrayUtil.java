package lll69.analyze.v2;

public class ArrayUtil {
    public static <T> int indexOf(T[] array, T item) {
        int len = array.length;
        if (item == null) {
            for (int i = 0; i < len; i++) {
                if (null == array[i]) return i;
            }
        } else {
            for (int i = 0; i < len; i++) {
                if (item.equals(array[i])) return i;
            }
        }
        return -1;
    }
}
