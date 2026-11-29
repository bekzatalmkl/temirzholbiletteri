package kz.ktzh.graph;

import java.util.List;

/** Ең қысқа маршрут нәтижесі: станциялар тізбегі және жалпы қашықтық (км). */
public record Route(List<String> path, int km) {
    @Override
    public String toString() {
        return String.join(" → ", path) + " (" + km + " км)";
    }
}
