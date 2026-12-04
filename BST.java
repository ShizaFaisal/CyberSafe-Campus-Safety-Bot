package cybersafe.ds;

import java.util.ArrayList;
import java.util.List;

/** Binary Search Tree keyed by a String (the case reference). Average O(log n) search. */
public class BST<V> {
    private class Node { String key; V val; Node left, right; Node(String k, V v) { key = k; val = v; } }
    private Node root;
    private int size;

    public int size() { return size; }

    public void insert(String key, V val) { root = insert(root, key, val); }
    private Node insert(Node n, String k, V v) {
        if (n == null) { size++; return new Node(k, v); }
        int c = k.compareTo(n.key);
        if (c < 0) n.left = insert(n.left, k, v);
        else if (c > 0) n.right = insert(n.right, k, v);
        else n.val = v;
        return n;
    }

    public V find(String key) {
        Node n = root;
        while (n != null) {
            int c = key.compareTo(n.key);
            if (c == 0) return n.val;
            n = c < 0 ? n.left : n.right;
        }
        return null;
    }

    public void delete(String key) { root = delete(root, key); }
    private Node delete(Node n, String k) {
        if (n == null) return null;
        int c = k.compareTo(n.key);
        if (c < 0) n.left = delete(n.left, k);
        else if (c > 0) n.right = delete(n.right, k);
        else {
            if (n.left == null) { size--; return n.right; }
            if (n.right == null) { size--; return n.left; }
            Node s = n.right; while (s.left != null) s = s.left;   // in-order successor
            n.key = s.key; n.val = s.val;
            n.right = delete(n.right, s.key);
        }
        return n;
    }

    /** In-order traversal: values sorted by reference. */
    public List<V> inOrder() { List<V> out = new ArrayList<>(); inOrder(root, out); return out; }
    private void inOrder(Node n, List<V> out) {
        if (n == null) return;
        inOrder(n.left, out); out.add(n.val); inOrder(n.right, out);
    }

    public int height() { return height(root); }
    private int height(Node n) { return n == null ? 0 : 1 + Math.max(height(n.left), height(n.right)); }
}
