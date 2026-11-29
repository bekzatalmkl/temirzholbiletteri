package kz.ktzh.schedule;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.time.LocalTime;
import java.util.List;

import org.junit.jupiter.api.Test;

class TrainWagonTest {

    @Test
    void wagonsAreMorphicBySeatCountAndType() {
        List<Wagon> wagons = List.of(new PlatzkartWagon(1), new CoupeWagon(2), new LuxWagon(3));
        assertEquals(List.of(54, 36, 18), wagons.stream().map(Wagon::getSeatCount).toList());
        assertEquals(List.of(WagonType.PLATZKART, WagonType.COUPE, WagonType.LUX),
                wagons.stream().map(Wagon::type).toList());
    }

    @Test
    void priceDependsOnWagonType() {
        assertEquals(800, new PlatzkartWagon(1).price(100));
        assertEquals(1280, new CoupeWagon(1).price(100));
        assertEquals(2000, new LuxWagon(1).price(100));
    }

    @Test
    void trainServesOnlyForwardDirection() {
        Train t = SeedData.trains().findById("T001").orElseThrow();
        assertTrue(t.serves("Almaty", "Astana"));
        assertTrue(t.serves("Shu", "Karaganda"));
        assertFalse(t.serves("Astana", "Almaty"));
        assertFalse(t.serves("Almaty", "Shymkent"));
    }

    @Test
    void genericRepositoryStoresAndFilters() {
        Repository<Train, String> repo = SeedData.trains();
        assertEquals(3, repo.size());
        assertTrue(repo.findById("T002").isPresent());
        assertEquals(2, repo.find(t -> t.serves("Shu", "Taraz")).size());
        assertTrue(repo.remove("T003"));
        assertTrue(repo.findById("T003").isEmpty());
    }

    @Test
    void invalidWagonAndTrainAreRejected() {
        assertThrows(IllegalArgumentException.class, () -> new CoupeWagon(0));
        assertThrows(IllegalArgumentException.class,
                () -> new Train("X", "x", List.of("A"), List.of(), LocalTime.NOON));
    }
}
