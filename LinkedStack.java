package cybersafe.ds;

import java.util.Iterator;
import java.util.NoSuchElementException;

/** Singly linked LIFO stack. push/pop/peek are all O(1). */
public class LinkedStack<T> implements Iterable<T> {
    private static class Node<T> { T val; Node<T> next; Node(T v, Node<T> n) { val = v; next = n; } }
    private Node<T> top;
    private int size;

    public void push(T v) { top = new Node<>(v, top); size++; }
    public T pop() {
        if (top == null) throw new NoSuchElementException("Stack is empty");
        T v = top.val; top = top.next; size--; return v;
    }
    public T peek() { if (top == null) throw new NoSuchElementException("Stack is empty"); return top.val; }
    public boolean isEmpty() { return top == null; }
    public int size() { return size; }

    /** Iterates from the top (newest) to the bottom (oldest). */
    @Override public Iterator<T> iterator() {
        return new Iterator<>() {
            private Node<T> cur = top;
            public boolean hasNext() { return cur != null; }
            public T next() { T v = cur.val; cur = cur.next; return v; }
        };
    }
}
