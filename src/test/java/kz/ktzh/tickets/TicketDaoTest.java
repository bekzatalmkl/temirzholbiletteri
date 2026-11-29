package kz.ktzh.tickets;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

import java.time.Instant;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import kz.ktzh.schedule.WagonType;

class TicketDaoTest {
    private SqliteTicketDao dao;

    private static Reservation ticket(long id) {
        return new Reservation(id, "Асқар", "T001", new SeatKey("T001", 1, 5), WagonType.COUPE, 0, 2,
                "Almaty", "Karaganda", 14000, ReservationStatus.PAID, null, Instant.parse("2026-12-01T08:00:00Z"));
    }

    @BeforeEach
    void setUp() {
        dao = new SqliteTicketDao(Database.open("jdbc:sqlite::memory:"));
    }

    @Test
    void savePaidStoresTicketAndPayment() {
        dao.savePaid(ticket(1));
        assertEquals(1, dao.findPaid().size());
        assertEquals("Асқар", dao.findPaid().get(0).getPassengerName());
        assertEquals(1, dao.countPayments());
        assertEquals(1L, dao.maxId());
    }

    @Test
    void duplicateInsertRollsBackWholeTransaction() {
        dao.savePaid(ticket(1));
        assertThrows(DataAccessException.class, () -> dao.savePaid(ticket(1)));
        assertEquals(1, dao.findPaid().size());
        assertEquals(1, dao.countPayments());
    }

    @Test
    void refundUpdatesStatusAndLogsRefund() {
        dao.savePaid(ticket(7));
        dao.markRefunded(7, 14000, Instant.now());
        assertEquals(0, dao.findPaid().size());
        assertEquals(1, dao.countRefunds());
        assertThrows(DataAccessException.class, () -> dao.markRefunded(7, 14000, Instant.now()));
        assertEquals(1, dao.countRefunds());
    }
}
