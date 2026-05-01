package lll69.analyze.v2;

import java.util.AbstractList;

public class ArrayWrapper<E> extends AbstractList<E> {
    public final E[] arr;

    public ArrayWrapper(E[] array) {
        arr = array;
    }

    @Override
    public E get(int index) {
        return arr[index];
    }

    @Override
    public int size() {
        return arr.length;
    }

    @Override
    public Object[] toArray() {
        return arr;
    }
}
