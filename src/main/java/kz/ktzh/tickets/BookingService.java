package kz.ktzh.tickets;

import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.time.ZoneId;
import java.time.format.DateTimeFormatter;
import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Deque;
import java.util.EnumMap;
import java.util.HashMap;
import java.util.Iterator;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.concurrent.atomic.AtomicLong;
import java.util.concurrent.locks.ReentrantLock;
import java.util.function.Consumer;
import java.util.stream.IntStream;

import kz.ktzh.graph.RailwayGraph;
import kz.ktzh.schedule.Repository;
import kz.ktzh.schedule.Train;
import kz.ktzh.schedule.Wagon;
import kz.ktzh.schedule.WagonType;

/**
 * Ticket booking service.
 * A seat is sold separately for each route segment.
 * For example, a seat on the Almaty–Shu segment can be sold
 * to another passenger on the Shu–Astana segment.
 * All modifications are protected by a fair lock to prevent
 * two passengers from booking the same seat simultaneously.
 */
public class BookingService {

    public enum Outcome { HELD, QUEUED }

    public record BookingResult(Outcome outcome, Reservation reservation, WaitingRequest waiting,
                                int queuePosition) { }

    private static final DateTimeFormatter TIME_FMT =
            DateTimeFormatter.ofPattern("HH:mm:ss").withZone(ZoneId.systemDefault());

    private final ReentrantLock lock = new ReentrantLock(true);
    private final Repository<Train, String> trains;
    private final RailwayGraph graph;
    private final TicketDao dao;
    private final Duration holdDuration;
    private final Clock clock;

    private final Map<SeatKey, List<Reservation>> bySeat = new HashMap<>();
    private final Map<Long, Reservation> reservations = new LinkedHashMap<>();
    private final Map<String, Deque<WaitingRequest>> queues = new HashMap<>();
    private final AtomicLong nextId = new AtomicLong(1);
    private final AtomicLong nextWaitId = new AtomicLong(1);
    private volatile Consumer<String> listener = s -> { };

    public BookingService(Repository<Train, String> trains, RailwayGraph graph, TicketDao dao,
                          Duration holdDuration, Clock clock) {
        this.trains = trains;
        this.graph = graph;
        this.dao = dao;
        this.holdDuration = holdDuration;
        this.clock = clock;
    }

    public static String formatTime(Instant instant) {
        return TIME_FMT.format(instant);
    }

    public void setListener(Consumer<String> listener) {
        this.listener = listener;
    }

    public Duration getHoldDuration() {
        return holdDuration;
    }

    /** Loads previously paid tickets from the database into memory. */
    public void loadFromDatabase() {
        lock.lock();
        try {
            for (Reservation r : dao.findPaid()) {
                register(r);
            }
            nextId.set(Math.max(nextId.get(), dao.maxId() + 1));
        } finally {
            lock.unlock();
        }
    }

    /** Requests a seat. If available, it is held for 10 minutes; otherwise, the passenger joins the waiting queue. */
    public BookingResult request(Passenger p, String trainId, String from, String to, WagonType type) {
        lock.lock();
        try {
            expireLocked();
            Train train = trains.findById(trainId)
                    .orElseThrow(() -> new IllegalArgumentException("Train not found: " + trainId));

            int f = train.indexOf(from);
            int t = train.indexOf(to);

            if (f < 0 || t < 0 || f >= t) {
                throw new IllegalArgumentException(
                        "This train does not operate on the selected route: " + from + " → " + to);
            }

            if (train.wagonsOf(type).isEmpty()) {
                throw new IllegalArgumentException("This train has no " + type.label() + " wagons");
            }

            Optional<Reservation> held = tryHold(p, train, f, t, type);

            if (held.isPresent()) {
                return new BookingResult(Outcome.HELD, held.get(), null, 0);
            }

            WaitingRequest w = new WaitingRequest(
                    nextWaitId.getAndIncrement(), p, trainId, from, to, type, clock.instant());

            Deque<WaitingRequest> q = queues.computeIfAbsent(trainId, k -> new ArrayDeque<>());
            q.addLast(w);

            return new BookingResult(Outcome.QUEUED, null, w, q.size());

        } finally {
            lock.unlock();
        }
    }

    /** Processes payment for a held seat. Payment is rejected if the hold has expired. */
    public Reservation pay(long reservationId) {
        lock.lock();
        try {
            expireLocked();

            Reservation r = reservations.get(reservationId);

            if (r == null) {
                throw new IllegalArgumentException("Reservation not found: #" + reservationId);
            }

            if (r.getStatus() == ReservationStatus.EXPIRED) {
                throw new IllegalStateException("The 10-minute seat hold has expired");
            }

            if (r.getStatus() != ReservationStatus.HELD) {
                throw new IllegalStateException(
                        "This reservation cannot be paid for: " + r.getStatus());
            }

            r.setStatus(ReservationStatus.PAID);
            r.setPaidAt(clock.instant());

            try {
                dao.savePaid(r);
            } catch (RuntimeException e) {
                r.setStatus(ReservationStatus.HELD);
                r.setPaidAt(null);
                throw e;
            }

            return r;

        } finally {
            lock.unlock();
        }
    }

    /** Refunds a paid ticket or cancels a held reservation. Returns the refunded amount. */
    public long refund(long reservationId) {
        lock.lock();
        try {
            expireLocked();

            Reservation r = reservations.get(reservationId);

            if (r == null) {
                throw new IllegalArgumentException("Reservation not found: #" + reservationId);
            }

            long amount;

            if (r.getStatus() == ReservationStatus.HELD) {
                amount = 0;
            } else if (r.getStatus() == ReservationStatus.PAID) {
                amount = r.getPrice();
                dao.markRefunded(r.getId(), amount, clock.instant());
            } else {
                throw new IllegalStateException(
                        "This reservation cannot be refunded: " + r.getStatus());
            }

            r.setStatus(ReservationStatus.CANCELLED);
            release(r);
            processQueueLocked(r.getTrainId());

            return amount;

        } finally {
            lock.unlock();
        }
    }

    /** Releases expired seat holds and offers the seats to passengers in the waiting queue. */
    public int expireHolds() {
        lock.lock();
        try {
            return expireLocked();
        } finally {
            lock.unlock();
        }
    }

    public boolean cancelWaiting(long waitingId) {
        lock.lock();
        try {
            return queues.values().stream()
                    .anyMatch(q -> q.removeIf(w -> w.id() == waitingId));
        } finally {
            lock.unlock();
        }
    }

    public List<WaitingRequest> queueOf(String trainId) {
        lock.lock();
        try {
            return new ArrayList<>(queues.getOrDefault(trainId, new ArrayDeque<>()));
        } finally {
            lock.unlock();
        }
    }

    /** Returns all active HELD and PAID reservations. */
    public List<Reservation> activeReservations() {
        lock.lock();
        try {
            expireLocked();
            return reservations.values()
                    .stream()
                    .filter(Reservation::isActive)
                    .toList();
        } finally {
            lock.unlock();
        }
    }

    public Map<WagonType, Long> freeSeatCount(String trainId, String from, String to) {
        lock.lock();
        try {
            expireLocked();

            Train train = trains.findById(trainId)
                    .orElseThrow(() -> new IllegalArgumentException("Train not found: " + trainId));

            int f = train.indexOf(from);
            int t = train.indexOf(to);

            if (f < 0 || t < 0 || f >= t) {
                throw new IllegalArgumentException("Invalid route");
            }

            Map<WagonType, Long> result = new EnumMap<>(WagonType.class);

            for (Wagon w : train.getWagons()) {
                long free = IntStream.rangeClosed(1, w.getSeatCount())
                        .filter(s -> isFree(new SeatKey(trainId, w.getNumber(), s), f, t))
                        .count();

                result.merge(w.type(), free, Long::sum);
            }

            return result;

        } finally {
            lock.unlock();
        }
    }

    // Internal methods called while the lock is held.

    private boolean isFree(SeatKey key, int f, int t) {
        return bySeat.getOrDefault(key, List.of())
                .stream()
                .noneMatch(r -> r.overlaps(f, t));
    }

    private int km(Train train, int f, int t) {
        int sum = 0;

        for (int i = f; i < t; i++) {
            sum += graph.edgeKm(
                    train.getStops().get(i),
                    train.getStops().get(i + 1));
        }

        return sum;
    }

    private Optional<Reservation> tryHold(
            Passenger p, Train train, int f, int t, WagonType type) {

        for (Wagon w : train.wagonsOf(type)) {
            for (int s = 1; s <= w.getSeatCount(); s++) {

                SeatKey key = new SeatKey(train.getId(), w.getNumber(), s);

                if (isFree(key, f, t)) {
                    Reservation r = new Reservation(
                            nextId.getAndIncrement(),
                            p.name(),
                            train.getId(),
                            key,
                            type,
                            f,
                            t,
                            train.getStops().get(f),
                            train.getStops().get(t),
                            w.price(km(train, f, t)),
                            ReservationStatus.HELD,
                            clock.instant().plus(holdDuration),
                            null
                    );

                    register(r);
                    return Optional.of(r);
                }
            }
        }

        return Optional.empty();
    }

    private void register(Reservation r) {
        bySeat.computeIfAbsent(r.getSeat(), k -> new ArrayList<>()).add(r);
        reservations.put(r.getId(), r);
    }

    private void release(Reservation r) {
        List<Reservation> list = bySeat.get(r.getSeat());

        if (list != null) {
            list.remove(r);
        }
    }

    private int expireLocked() {
        Instant now = clock.instant();
        Set<String> affected = new LinkedHashSet<>();
        int count = 0;

        for (Reservation r : new ArrayList<>(reservations.values())) {

            if (r.getStatus() == ReservationStatus.HELD
                    && !r.getHoldUntil().isAfter(now)) {

                r.setStatus(ReservationStatus.EXPIRED);
                release(r);
                affected.add(r.getTrainId());
                count++;

                listener.accept(
                        r.getPassengerName()
                                + " did not pay: hold for seat "
                                + r.getSeat()
                                + " has expired");
            }
        }

        for (String trainId : affected) {
            processQueueLocked(trainId);
        }

        return count;
    }

    /** Checks the queue and holds the seat for the first passenger who can use it. */
    private void processQueueLocked(String trainId) {
        Deque<WaitingRequest> q = queues.get(trainId);
        Train train = trains.findById(trainId).orElse(null);

        if (q == null || train == null) {
            return;
        }

        Iterator<WaitingRequest> it = q.iterator();

        while (it.hasNext()) {
            WaitingRequest w = it.next();

            int f = train.indexOf(w.from());
            int t = train.indexOf(w.to());

            Optional<Reservation> r = tryHold(
                    w.passenger(), train, f, t, w.type());

            if (r.isPresent()) {
                it.remove();

                listener.accept(
                        "A seat is now available. Seat "
                                + r.get().getSeat()
                                + " has been held for "
                                + w.passenger().name()
                                + " (payment deadline: "
                                + formatTime(r.get().getHoldUntil())
                                + "), reservation #"
                                + r.get().getId());
            }
        }
    }
}