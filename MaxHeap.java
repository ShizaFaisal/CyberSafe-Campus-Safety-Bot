package cybersafe.ds;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;

/** Binary max-heap = Priority Queue. insert/extractMax are O(log n), peek is O(1). */
public class MaxHeap<T> {
    private final ArrayList<T> a = new ArrayList<>();
    private final Comparator<T> cmp;   // cmp.compare(x,y) > 0  means x has HIGHER priority

    public MaxHeap(Comparator<T> cmp) { this.cmp = cmp; }
    public int size() { return a.size(); }
    public boolean isEmpty() { return a.isEmpty(); }
    public T peek() { return a.isEmpty() ? null : a.get(0); }

    public void insert(T v) {
        a.add(v);
        int i = a.size() - 1;
        while (i > 0) {                       // sift up
            int p = (i - 1) / 2;
            if (cmp.compare(a.get(i), a.get(p)) <= 0) break;
            swap(i, p); i = p;
        }
    }
    public T extractMax() {
        if (a.isEmpty()) return null;
        T top = a.get(0);
        T last = a.remove(a.size() - 1);
        if (!a.isEmpty()) { a.set(0, last); siftDown(0); }
        return top;
    }
    private void siftDown(int i) {
        int n = a.size();
        while (true) {
            int l = 2 * i + 1, r = l + 1, m = i;
            if (l < n && cmp.compare(a.get(l), a.get(m)) > 0) m = l;
            if (r < n && cmp.compare(a.get(r), a.get(m)) > 0) m = r;
            if (m == i) return;
            swap(i, m); i = m;
        }
    }
    private void swap(int i, int j) { T t = a.get(i); a.set(i, a.get(j)); a.set(j, t); }

    /** Non-destructive list in priority order (copies the heap, then extracts everything). */
    public List<T> sortedList() {
        MaxHeap<T> copy = new MaxHeap<>(cmp);
        copy.a.addAll(a);
        List<T> out = new ArrayList<>();
        while (!copy.isEmpty()) out.add(copy.extractMax());
        return out;
    }
}
