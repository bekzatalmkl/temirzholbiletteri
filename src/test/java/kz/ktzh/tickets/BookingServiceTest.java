package kz.ktzh.tickets;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.time.Duration;
import java.time.LocalTime;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.stream.IntStream;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import kz.ktzh.schedule.PlatzkartWagon;
import kz.ktzh.schedule.Repository;
import kz.ktzh.schedule.SeedData;
import kz.ktzh.schedule.Train;
import kz.ktzh.schedule.WagonType;
import kz.ktzh.tickets.BookingService.BookingResult;
import kz.ktzh.tickets.BookingService.Outcome;

class BookingServiceTest {

    private static final WagonType TYPE = WagonType.PLATZKART;
    private TestClock clock;
    private SqliteTicketDao dao;
    private BookingService service;

    private BookingService newService(int seats) {
        Repository<Train, String> repo = new Repository<>();
        repo.add(new Train("T", "Тест", List.of("Almaty", "Shu", "Karaganda", "Astana"),
                List.of(new PlatzkartWagon(1, seats)), LocalTime.of(8, 0)));
        return new BookingService(repo, SeedData.graph(), dao, Duration.ofMinutes(10), clock);
    }

    @BeforeEach
    void setUp() {
        clock = new TestClock();
        dao = new SqliteTicketDao(Database.open("jdbc:sqlite::memory:"));
        service = newService(1);
    }

    private BookingResult ask(String name, String from, String to) {
        return service.request(new Passenger(name), "T", from, to, TYPE);
    }

    private List<String> queueNames() {
        return service.queueOf("T").stream().map(w -> w.passenger().name()).toList();
    }

    @Test
    void holdThenPayCreatesTicket() {
        BookingResult r = ask("Асқар", "Almaty", "Astana");
        assertEquals(Outcome.HELD, r.outcome());
        assertEquals(1360L * 8, r.reservation().getPrice());
        Reservation paid = service.pay(r.reservation().getId());
        assertEquals(ReservationStatus.PAID, paid.getStatus());
        assertEquals(1, dao.findPaid().size());
    }

    @Test
    void sameSeatIsSoldSeparatelyPerSegment() {
        BookingResult a = ask("Асқар", "Almaty", "Shu");
        BookingResult b = ask("Дана", "Shu", "Astana");
        assertEquals(Outcome.HELD, a.outcome());
        assertEquals(Outcome.HELD, b.outcome());
        assertEquals(a.reservation().getSeat(), b.reservation().getSeat());
        // қиылысатын бөлік қайтадан сатылмайды
        assertEquals(Outcome.QUEUED, ask("Нұрлан", "Almaty", "Karaganda").outcome());
    }

    @Test
    void queueIsFifoAndOnlyOnePersonGetsFreedSeat() {
        BookingResult a = ask("Асқар", "Almaty", "Astana");
        assertEquals(Outcome.QUEUED, ask("Дана", "Almaty", "Astana").outcome());
        assertEquals(Outcome.QUEUED, ask("Нұрлан", "Almaty", "Astana").outcome());

        service.refund(a.reservation().getId());

        List<Reservation> held = service.activeReservations();
        assertEquals(1, held.size());
        assertEquals("Дана", held.get(0).getPassengerName());
        assertEquals(ReservationStatus.HELD, held.get(0).getStatus());
        assertEquals(List.of("Нұрлан"), queueNames());
    }

    @Test
    void unpaidHoldExpiresAndSeatGoesToNextInQueue() {
        BookingResult a = ask("Асқар", "Almaty", "Astana");
        ask("Дана", "Almaty", "Astana");
        ask("Нұрлан", "Almaty", "Astana");

        clock.advance(Duration.ofMinutes(9));
        assertEquals(0, service.expireHolds());
        clock.advance(Duration.ofMinutes(2));
        assertEquals(1, service.expireHolds());

        assertEquals(ReservationStatus.EXPIRED, a.reservation().getStatus());
        List<Reservation> active = service.activeReservations();
        assertEquals(1, active.size());
        assertEquals("Дана", active.get(0).getPassengerName());
        assertEquals(List.of("Нұрлан"), queueNames());
    }

    @Test
    void cannotPayAfterHoldExpired() {
        BookingResult a = ask("Асқар", "Almaty", "Astana");
        clock.advance(Duration.ofMinutes(11));
        assertThrows(IllegalStateException.class, () -> service.pay(a.reservation().getId()));
        assertEquals(0, dao.findPaid().size());
    }

    @Test
    void refundOfPaidTicketReturnsMoneyAndFreesSeat() {
        BookingResult a = ask("Асқар", "Almaty", "Astana");
        service.pay(a.reservation().getId());
        ask("Дана", "Shu", "Karaganda");
        long money = service.refund(a.reservation().getId());
        assertEquals(1360L * 8, money);
        assertEquals(0, dao.findPaid().size());
        assertEquals("Дана", service.activeReservations().get(0).getPassengerName());
    }

    @Test
    void freedSeatGoesToFirstWaitingPersonWhoActuallyFits() {
        BookingResult x = ask("Икс", "Almaty", "Karaganda");
        ask("Игрек", "Karaganda", "Astana");
        assertEquals(Outcome.QUEUED, ask("Асқар", "Almaty", "Astana").outcome());   // сыймайды: Игрек бөгейді
        assertEquals(Outcome.QUEUED, ask("Дана", "Almaty", "Shu").outcome());

        service.refund(x.reservation().getId());

        Set<String> holders = new HashSet<>();
        service.activeReservations().forEach(r -> holders.add(r.getPassengerName()));
        assertEquals(Set.of("Игрек", "Дана"), holders);
        assertEquals(List.of("Асқар"), queueNames());
    }

    @Test
    void invalidRequestsAreRejected() {
        assertThrows(IllegalArgumentException.class, () -> ask("Асқар", "Astana", "Almaty"));
        assertThrows(IllegalArgumentException.class, () -> ask("Асқар", "Almaty", "Париж"));
        assertThrows(IllegalArgumentException.class,
                () -> service.request(new Passenger("Асқар"), "T", "Almaty", "Shu", WagonType.LUX));
        assertThrows(IllegalArgumentException.class, () -> service.pay(999));
    }

    @Test
    void manyThreadsRaceForLastSeatOnlyOneWins() throws Exception {
        List<String> names = IntStream.rangeClosed(1, 30).mapToObj(i -> "Жолаушы" + i).toList();
        List<BookingResult> results = RaceSimulator.race(service, "T", "Almaty", "Astana", TYPE, names);
        long held = results.stream().filter(r -> r.outcome() == Outcome.HELD).count();
        assertEquals(1L, held);
        assertEquals(29, service.queueOf("T").size());
        assertEquals(1, service.activeReservations().size());
    }

    @Test
    void concurrentRequestsNeverGiveSameSeatTwice() throws Exception {
        BookingService big = newService(5);
        List<String> names = IntStream.rangeClosed(1, 40).mapToObj(i -> "P" + i).toList();
        List<BookingResult> results = RaceSimulator.race(big, "T", "Almaty", "Astana", TYPE, names);
        Set<SeatKey> seats = new HashSet<>();
        for (BookingResult r : results) {
            if (r.outcome() == Outcome.HELD) {
                assertTrue(seats.add(r.reservation().getSeat()), "бір орын екі рет берілді!");
            }
        }
        assertEquals(5, seats.size());
        assertEquals(35, big.queueOf("T").size());
    }
}
