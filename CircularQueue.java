package cybersafe.ds;

import java.util.ArrayList;
import java.util.List;

/** Fixed-size array based circular queue (FIFO). Used for each user's alert inbox. */
public class CircularQueue<T> {
    private final Object[] data;
    private int head, count;

    public CircularQueue(int capacity) { data = new Object[capacity]; }

    public boolean isFull() { return count == data.length; }
    public boolean isEmpty() { return count == 0; }
    public int size() { return count; }

    public boolean enqueue(T v) {
        if (isFull()) return false;
        data[(head + count) % data.length] = v;   // wrap-around index
        count++;
        return true;
    }
    @SuppressWarnings("unchecked")
    public T dequeue() {
        if (isEmpty()) return null;
        T v = (T) data[head];
        data[head] = null;
        head = (head + 1) % data.length;
        count--;
        return v;
    }
    /** Adds a value; when the queue is full the oldest value is dropped first. */
    public void enqueueOverwrite(T v) { if (isFull()) dequeue(); enqueue(v); }

    /** Snapshot from oldest to newest. */
    @SuppressWarnings("unchecked")
    public List<T> toList() {
        List<T> out = new ArrayList<>();
        for (int i = 0; i < count; i++) out.add((T) data[(head + i) % data.length]);
        return out;
    }
    public void clear() { while (!isEmpty()) dequeue(); }
}
