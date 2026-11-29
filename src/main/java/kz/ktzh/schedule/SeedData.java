package kz.ktzh.schedule;

import java.time.LocalTime;
import java.util.List;

import kz.ktzh.graph.RailwayGraph;

/** Бастапқы деректер: станциялар желісі және пойыздар кестесі. */
public final class SeedData {
    private SeedData() { }

    public static RailwayGraph graph() {
        RailwayGraph g = new RailwayGraph();
        g.addEdge("Almaty", "Shu", 350);
        g.addEdge("Shu", "Taraz", 200);
        g.addEdge("Taraz", "Shymkent", 170);
        g.addEdge("Shymkent", "Turkistan", 160);
        g.addEdge("Turkistan", "Kyzylorda", 330);
        g.addEdge("Shu", "Karaganda", 780);
        g.addEdge("Karaganda", "Astana", 230);
        g.addEdge("Kyzylorda", "Karaganda", 1000);
        return g;
    }

    public static Repository<Train, String> trains() {
        Repository<Train, String> repo = new Repository<>();
        repo.add(new Train("T001", "Almaty – Astana",
                List.of("Almaty", "Shu", "Karaganda", "Astana"),
                List.of(new PlatzkartWagon(1), new PlatzkartWagon(2), new CoupeWagon(3),
                        new CoupeWagon(4), new LuxWagon(5)),
                LocalTime.of(18, 30)));
        repo.add(new Train("T002", "Astana – Shymkent",
                List.of("Astana", "Karaganda", "Shu", "Taraz", "Shymkent"),
                List.of(new PlatzkartWagon(1), new CoupeWagon(2), new LuxWagon(3)),
                LocalTime.of(20, 15)));
        repo.add(new Train("T003", "Almaty – Turkistan",
                List.of("Almaty", "Shu", "Taraz", "Shymkent", "Turkistan"),
                List.of(new PlatzkartWagon(1), new CoupeWagon(2), new LuxWagon(3)),
                LocalTime.of(9, 40)));
        return repo;
    }
}
