package kz.ktzh.graph;

import java.util.ArrayList;
import java.util.Collections;
import java.util.Comparator;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.LinkedList;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.PriorityQueue;

/** Станциялар желісі (өлшенген граф) және Дейкстра алгоритмі. */
public class RailwayGraph {

    private record Node(String name, int dist) { }

    private final Map<String, Map<String, Integer>> adj = new LinkedHashMap<>();

    public void addStation(String name) {
        adj.computeIfAbsent(name, k -> new LinkedHashMap<>());
    }

    public void addEdge(String a, String b, int km) {
        if (km <= 0) {
            throw new IllegalArgumentException("Қашықтық оң болуы керек: " + km);
        }
        addStation(a);
        addStation(b);
        adj.get(a).put(b, km);
        adj.get(b).put(a, km);
    }

    public boolean hasStation(String name) {
        return adj.containsKey(name);
    }

    public List<String> stations() {
        List<String> list = new ArrayList<>(adj.keySet());
        Collections.sort(list);
        return list;
    }

    /** Екі көрші станция арасындағы тікелей қашықтық. */
    public int edgeKm(String a, String b) {
        Integer km = adj.getOrDefault(a, Map.of()).get(b);
        if (km == null) {
            throw new IllegalArgumentException("Станциялар көрші емес: " + a + " – " + b);
        }
        return km;
    }

    /** Дейкстра алгоритмі: ең қысқа маршрут. Жол жоқ болса — бос Optional. */
    public Optional<Route> shortestRoute(String from, String to) {
        if (!adj.containsKey(from) || !adj.containsKey(to)) {
            return Optional.empty();
        }
        Map<String, Integer> dist = new HashMap<>();
        Map<String, String> prev = new HashMap<>();
        PriorityQueue<Node> pq = new PriorityQueue<>(Comparator.comparingInt(Node::dist));
        dist.put(from, 0);
        pq.add(new Node(from, 0));
        while (!pq.isEmpty()) {
            Node cur = pq.poll();
            if (cur.dist() > dist.get(cur.name())) {
                continue;
            }
            if (cur.name().equals(to)) {
                break;
            }
            for (Map.Entry<String, Integer> e : adj.get(cur.name()).entrySet()) {
                int nd = cur.dist() + e.getValue();
                if (nd < dist.getOrDefault(e.getKey(), Integer.MAX_VALUE)) {
                    dist.put(e.getKey(), nd);
                    prev.put(e.getKey(), cur.name());
                    pq.add(new Node(e.getKey(), nd));
                }
            }
        }
        if (!dist.containsKey(to)) {
            return Optional.empty();
        }
        LinkedList<String> path = new LinkedList<>();
        for (String at = to; at != null; at = prev.get(at)) {
            path.addFirst(at);
        }
        return Optional.of(new Route(new ArrayList<>(path), dist.get(to)));
    }
}
