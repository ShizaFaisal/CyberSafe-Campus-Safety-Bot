package cybersafe.ds;

import java.util.*;

/** Weighted directed graph (adjacency list). BFS = fewest steps, Dijkstra = lowest effort. */
public class Graph {
    public record Edge(String to, int cost) {}
    private final Map<String, List<Edge>> adj = new LinkedHashMap<>();

    public void addNode(String n) { adj.putIfAbsent(n, new ArrayList<>()); }
    public void addEdge(String from, String to, int cost) {
        addNode(from); addNode(to);
        adj.get(from).add(new Edge(to, cost));
    }
    public boolean has(String n) { return adj.containsKey(n); }
    public Set<String> nodes() { return adj.keySet(); }
    public List<Edge> neighbours(String n) { return adj.getOrDefault(n, List.of()); }

    /** Breadth-first search: path with the fewest hops. O(V+E). */
    public List<String> bfsPath(String src, String dst) {
        Map<String, String> prev = new HashMap<>();
        Deque<String> q = new ArrayDeque<>();
        Set<String> seen = new HashSet<>();
        q.add(src); seen.add(src);
        while (!q.isEmpty()) {
            String u = q.poll();
            if (u.equals(dst)) break;
            for (Edge e : neighbours(u))
                if (seen.add(e.to())) { prev.put(e.to(), u); q.add(e.to()); }
        }
        return build(prev, src, dst);
    }

    /** Dijkstra: path with the lowest total cost. O((V+E) log V). */
    public List<String> dijkstraPath(String src, String dst) {
        Map<String, Integer> dist = new HashMap<>();
        Map<String, String> prev = new HashMap<>();
        PriorityQueue<Map.Entry<String, Integer>> pq = new PriorityQueue<>(Map.Entry.comparingByValue());
        dist.put(src, 0); pq.add(Map.entry(src, 0));
        while (!pq.isEmpty()) {
            var cur = pq.poll();
            String u = cur.getKey();
            if (cur.getValue() > dist.getOrDefault(u, Integer.MAX_VALUE)) continue;
            if (u.equals(dst)) break;
            for (Edge e : neighbours(u)) {
                int nd = cur.getValue() + e.cost();
                if (nd < dist.getOrDefault(e.to(), Integer.MAX_VALUE)) {
                    dist.put(e.to(), nd); prev.put(e.to(), u); pq.add(Map.entry(e.to(), nd));
                }
            }
        }
        return build(prev, src, dst);
    }

    public int cost(List<String> path) {
        int t = 0;
        for (int i = 0; i + 1 < path.size(); i++)
            for (Edge e : neighbours(path.get(i))) if (e.to().equals(path.get(i + 1))) { t += e.cost(); break; }
        return t;
    }

    private List<String> build(Map<String, String> prev, String src, String dst) {
        LinkedList<String> path = new LinkedList<>();
        if (!src.equals(dst) && !prev.containsKey(dst)) return path;   // unreachable
        for (String at = dst; at != null; at = prev.get(at)) path.addFirst(at);
        return path;
    }
}
