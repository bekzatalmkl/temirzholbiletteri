package kz.ktzh.graph;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.List;

import org.junit.jupiter.api.Test;

import kz.ktzh.schedule.SeedData;

class RailwayGraphTest {

    private final RailwayGraph graph = SeedData.graph();

    @Test
    void shortestRouteAlmatyAstana() {
        Route r = graph.shortestRoute("Almaty", "Astana").orElseThrow();
        assertEquals(1360, r.km());
        assertEquals(List.of("Almaty", "Shu", "Karaganda", "Astana"), r.path());
    }

    @Test
    void dijkstraChoosesShorterOfTwoPaths() {
        // Turkistan → Kyzylorda → Karaganda = 1330 км, ал Shymkent–Taraz–Shu арқылы = 1310 км
        Route r = graph.shortestRoute("Turkistan", "Karaganda").orElseThrow();
        assertEquals(1310, r.km());
        assertEquals(List.of("Turkistan", "Shymkent", "Taraz", "Shu", "Karaganda"), r.path());
    }

    @Test
    void sameStationHasZeroDistance() {
        Route r = graph.shortestRoute("Shu", "Shu").orElseThrow();
        assertEquals(0, r.km());
        assertEquals(List.of("Shu"), r.path());
    }

    @Test
    void unknownOrDisconnectedStationGivesEmpty() {
        assertTrue(graph.shortestRoute("Almaty", "Париж").isEmpty());
        graph.addStation("Оқшау");
        assertTrue(graph.shortestRoute("Almaty", "Оқшау").isEmpty());
    }

    @Test
    void invalidEdgeIsRejected() {
        assertThrows(IllegalArgumentException.class, () -> graph.addEdge("A", "B", 0));
        assertThrows(IllegalArgumentException.class, () -> graph.edgeKm("Almaty", "Astana"));
    }
}
