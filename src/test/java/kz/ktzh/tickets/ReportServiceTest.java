package kz.ktzh.tickets;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.Instant;
import java.util.List;
import java.util.Map;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import kz.ktzh.schedule.WagonType;

class ReportServiceTest {

    private static Reservation r(long id, String name, String train, WagonType type, String from, String to,
                                 long price) {
        return new Reservation(id, name, train, new SeatKey(train, 1, (int) id), type, 0, 1, from, to, price,
                ReservationStatus.PAID, null, Instant.parse("2026-12-01T08:00:00Z"));
    }

    private final List<Reservation> data = List.of(
            r(1, "Асқар", "T001", WagonType.COUPE, "Almaty", "Shu", 4480),
            r(2, "Дана", "T001", WagonType.PLATZKART, "Almaty", "Shu", 2800),
            r(3, "Нұрлан", "T003", WagonType.LUX, "Shu", "Taraz", 4000),
            r(4, "Асқар", "T003", WagonType.COUPE, "Almaty", "Shu", 4480));

    @Test
    void revenueGroupedByTrain() {
        ReportService rs = new ReportService(data);
        assertEquals(15760L, rs.totalRevenue());
        assertEquals(Map.of("T001", 7280L, "T003", 8480L), rs.revenueByTrain());
    }

    @Test
    void ticketsGroupedByWagonTypeAndTopRoutes() {
        ReportService rs = new ReportService(data);
        assertEquals(2L, rs.ticketsByWagonType().get(WagonType.COUPE));
        assertEquals("Almaty → Shu", rs.topRoutes(1).get(0).getKey());
        assertEquals(3L, rs.topRoutes(1).get(0).getValue());
    }

    @Test
    void filterAndMapAreWorking() {
        ReportService rs = new ReportService(data);
        assertEquals(List.of("Асқар", "Дана", "Нұрлан"), rs.passengerNames());
        assertEquals(2, rs.ticketsAbove(4000).size());
    }

    @Test
    void exportsCsvAndJson(@TempDir Path dir) throws IOException {
        Path csv = dir.resolve("report.csv");
        Path json = dir.resolve("report.json");
        ReportExporter.exportCsv(csv, data);
        ReportExporter.exportJson(json, data);
        assertEquals(5, Files.readAllLines(csv).size());
        String j = Files.readString(json);
        assertTrue(j.contains("\"passenger\": \"Асқар\""));
        assertTrue(j.startsWith("["));
    }
}
