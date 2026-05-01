package lll69.analyze.v2;

import java.util.AbstractList;
import java.util.Arrays;

public class ClampedArrayWrapper<E> extends AbstractList<E> {
    public final E[] arr;
    public final int len;

    public ClampedArrayWrapper(E[] array, int len) {
        arr = array;
        this.len = len;
    }

    @Override
    public E get(int index) {
        return arr[index];
    }

    @Override
    public int size() {
        return len;
    }

    @Override
    public Object[] toArray() {
        return Arrays.copyOf(arr, len);
    }
}
