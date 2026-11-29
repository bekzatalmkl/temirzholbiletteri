package kz.ktzh.ui;

import java.io.IOException;
import java.io.PrintStream;
import java.nio.charset.StandardCharsets;
import java.nio.file.Path;
import java.time.LocalTime;
import java.time.Clock;
import java.time.Duration;
import java.util.List;
import java.util.Map;
import java.util.NoSuchElementException;
import java.util.Scanner;
import java.util.concurrent.ExecutionException;

import kz.ktzh.graph.RailwayGraph;
import kz.ktzh.graph.Route;
import kz.ktzh.schedule.PlatzkartWagon;
import kz.ktzh.schedule.Repository;
import kz.ktzh.schedule.Train;
import kz.ktzh.schedule.Wagon;
import kz.ktzh.schedule.WagonType;
import kz.ktzh.tickets.BookingService;
import kz.ktzh.tickets.BookingService.BookingResult;
import kz.ktzh.tickets.BookingService.Outcome;
import kz.ktzh.tickets.DataAccessException;
import kz.ktzh.tickets.Database;
import kz.ktzh.tickets.HoldExpiryScheduler;
import kz.ktzh.tickets.Passenger;
import kz.ktzh.tickets.RaceSimulator;
import kz.ktzh.tickets.ReportExporter;
import kz.ktzh.tickets.ReportService;
import kz.ktzh.tickets.Reservation;
import kz.ktzh.tickets.ReservationStatus;
import kz.ktzh.tickets.SqliteTicketDao;
import kz.ktzh.tickets.TicketDao;
import kz.ktzh.tickets.WaitingRequest;

/** Console interface. */
public class ConsoleApp {
    private static final String LINE = "================================";

    private final Scanner in = new Scanner(System.in, StandardCharsets.UTF_8);
    private final PrintStream out;
    private final RailwayGraph graph;
    private final Repository<Train, String> trains;
    private final BookingService service;
    private final TicketDao dao;

    public ConsoleApp(PrintStream out, RailwayGraph graph,
                      Repository<Train, String> trains,
                      BookingService service, TicketDao dao) {
        this.out = out;
        this.graph = graph;
        this.trains = trains;
        this.service = service;
        this.dao = dao;

        service.setListener(msg -> out.println("  [SYSTEM] " + msg));
    }

    public void run() {
        while (true) {
            printMenu();
            try {
                int choice = readInt("Choose an option: ");

                switch (choice) {
                    case 1 -> routeSearch();
                    case 2 -> schedule();
                    case 3 -> freeSeats();
                    case 4 -> book();
                    case 5 -> pay();
                    case 6 -> refund();
                    case 7 -> showBookings();
                    case 8 -> reports();
                    case 9 -> export();
                    case 10 -> simulate();
                    case 0 -> {
                        out.println("Goodbye!");
                        return;
                    }
                    default -> out.println("Invalid option!");
                }

            } catch (NoSuchElementException e) {
                return;
            } catch (IllegalArgumentException | IllegalStateException
                     | DataAccessException e) {
                out.println("Error: " + e.getMessage());
            }
        }
    }

    private void printMenu() {
        out.println();
        out.println(LINE);
        out.println("       KTZH RAILWAY SYSTEM");
        out.println("       Railway Ticket Booking");
        out.println(LINE);
        out.println();

        out.println("1. Search Shortest Route (Dijkstra)");
        out.println("2. Train Schedule");
        out.println("3. Available Seats");
        out.println("4. Book a Ticket (seat held for 10 minutes)");
        out.println("5. Make Payment");
        out.println("6. Refund Ticket / Cancel Reservation");
        out.println("7. View Reservations and Waiting Queues");
        out.println("8. Reports (Stream API)");
        out.println("9. Export Reports to CSV/JSON");
        out.println("10. Concurrency Simulation (one seat, multiple passengers)");
        out.println("0. Exit");
    }

    // ------------------------------------------------------------
    // Main operations

    private void routeSearch() {
        List<String> stations = graph.stations();

        for (int i = 0; i < stations.size(); i++) {
            out.println((i + 1) + ". " + stations.get(i));
        }

        String from = stations.get(index(
                readInt("Departure station (number): "),
                stations.size()
        ));

        String to = stations.get(index(
                readInt("Destination station (number): "),
                stations.size()
        ));

        Route route = graph.shortestRoute(from, to)
                .orElseThrow(() ->
                        new IllegalArgumentException(
                                "No route exists between these stations"
                        )
                );

        out.println("Shortest route: " + route);

        for (WagonType type : WagonType.values()) {
            long price = Math.round(
                    route.km() * Wagon.BASE_RATE * type.multiplier()
            );

            out.println("  " + type.label() + ": " + price + " KZT");
        }

        List<Train> found = trains.find(t -> t.serves(from, to));

        if (found.isEmpty()) {
            out.println("No direct trains are available for this route.");
        } else {
            out.println("Available direct trains:");
            found.forEach(t -> out.println("  " + t));
        }
    }

    private void schedule() {
        for (Train t : trains.findAll()) {
            out.println(t);
            out.println("  Stops: " + String.join(" -> ", t.getStops()));
            out.println("  Wagons: " + t.getWagons());
        }
    }

    private void freeSeats() {
        Train t = pickTrain();

        String from = pickStop(t, "Departure station");
        String to = pickStop(t, "Destination station");

        Map<WagonType, Long> free =
                service.freeSeatCount(t.getId(), from, to);

        out.println("Available seats (" + from + " -> " + to + "):");

        free.forEach((type, n) ->
                out.println("  " + type.label() + ": " + n)
        );
    }

    private void book() {
        Train t = pickTrain();

        String from = pickStop(t, "Departure station");
        String to = pickStop(t, "Destination station");

        WagonType type = pickType();

        String name = ask("Passenger name: ");

        BookingResult r = service.request(
                new Passenger(name),
                t.getId(),
                from,
                to,
                type
        );

        if (r.outcome() == Outcome.HELD) {
            Reservation res = r.reservation();

            out.println(
                    "Seat successfully reserved! Reservation ID: "
                            + res.getId()
                            + ", Seat: " + res.getSeat()
                            + ", Price: " + res.getPrice() + " KZT"
            );

            out.println(
                    "Payment deadline: "
                            + BookingService.formatTime(res.getHoldUntil())
                            + " (" + service.getHoldDuration().toMinutes()
                            + " minutes). If payment is not completed, "
                            + "the seat will be offered to the next passenger."
            );

        } else {
            out.println(
                    "No available seats. You have been added to the waiting queue "
                            + "(Request ID: " + r.waiting().id()
                            + ", Queue position: " + r.queuePosition() + ")."
            );

            out.println(
                    "When a seat becomes available, the system will "
                            + "automatically reserve it for you for 10 minutes. "
                            + "Check option 7."
            );
        }
    }

    private void pay() {
        long id = readLong("Reservation ID: ");

        Reservation r = service.pay(id);

        out.println("Payment successful! " + r);
    }

    private void refund() {
        long id = readLong("Reservation/Ticket ID: ");

        long amount = service.refund(id);

        out.println(
                amount > 0
                        ? "Ticket refunded. Refund amount: " + amount + " KZT"
                        : "Reservation cancelled."
        );
    }

    private void showBookings() {
        List<Reservation> active = service.activeReservations();

        out.println("--- Active Reservations ---");

        if (active.isEmpty()) {
            out.println("  (none)");
        }

        active.forEach(r ->
                out.println(
                        "  " + r
                                + (r.getStatus() == ReservationStatus.HELD
                                ? " — Payment deadline: "
                                + BookingService.formatTime(r.getHoldUntil())
                                : "")
                )
        );

        out.println("--- Waiting Queues ---");

        boolean any = false;

        for (Train t : trains.findAll()) {
            List<WaitingRequest> q = service.queueOf(t.getId());

            int pos = 1;

            for (WaitingRequest w : q) {
                any = true;

                out.println(
                        "  " + t.getId()
                                + " #" + pos++
                                + " (Request ID: " + w.id() + ") "
                                + w.passenger().name()
                                + ": " + w.from()
                                + " -> " + w.to()
                                + ", " + w.type().label()
                );
            }
        }

        if (!any) {
            out.println("  (The waiting queues are empty)");
        }
    }

    private void reports() {
        List<Reservation> paid = dao.findPaid();

        if (paid.isEmpty()) {
            out.println("No tickets have been sold yet.");
            return;
        }

        ReportService rs = new ReportService(paid);

        out.println(
                "Sold tickets: " + paid.size()
                        + ", Total revenue: " + rs.totalRevenue() + " KZT"
        );

        out.println("Revenue by train:");

        rs.revenueByTrain().forEach((k, v) ->
                out.println("  " + k + ": " + v + " KZT")
        );

        out.println("Tickets by wagon type:");

        rs.ticketsByWagonType().forEach((k, v) ->
                out.println("  " + k.label() + ": " + v)
        );

        out.println("Top routes:");

        rs.topRoutes(3).forEach(e ->
                out.println("  " + e.getKey() + ": " + e.getValue())
        );

        out.println(
                "Passengers: " + String.join(", ", rs.passengerNames())
        );
    }

    private void export() {
        List<Reservation> paid = dao.findPaid();

        try {
            ReportExporter.exportCsv(
                    Path.of("data", "report.csv"), paid
            );

            ReportExporter.exportJson(
                    Path.of("data", "report.json"), paid
            );

            out.println(
                    "Reports saved: data/report.csv and data/report.json "
                            + "(" + paid.size() + " tickets)"
            );

        } catch (IOException e) {
            out.println("File writing error: " + e.getMessage());
        }
    }

    private void simulate() {
        out.println(
                "--- Simulation: 1 seat, 4 passengers trying to book simultaneously ---"
        );

        Train demo = new Train(
                "D1",
                "Demo Train",
                List.of("Almaty", "Shu", "Karaganda"),
                List.of(new PlatzkartWagon(1, 1)),
                LocalTime.of(12, 0)
        );

        Repository<Train, String> repo = new Repository<>();
        repo.add(demo);

        Database db = Database.open("jdbc:sqlite::memory:");

        BookingService demoService = new BookingService(
                repo,
                graph,
                new SqliteTicketDao(db),
                Duration.ofSeconds(4),
                Clock.systemUTC()
        );

        demoService.setListener(
                msg -> out.println("  [SYSTEM] " + msg)
        );

        try (HoldExpiryScheduler scheduler =
                     HoldExpiryScheduler.start(demoService, 300)) {

            List<String> names = List.of(
                    "Askar", "Dana", "Nurlan", "Aigul"
            );

            List<BookingResult> results = RaceSimulator.race(
                    demoService,
                    "D1",
                    "Almaty",
                    "Karaganda",
                    WagonType.PLATZKART,
                    names
            );

            long held = 0;

            for (int i = 0; i < names.size(); i++) {
                BookingResult r = results.get(i);

                if (r.outcome() == Outcome.HELD) {
                    held++;

                    out.println(
                            "  " + names.get(i)
                                    + " -> SEAT RESERVED "
                                    + "(held for 4 seconds, demo)"
                    );

                } else {
                    out.println(
                            "  " + names.get(i)
                                    + " -> Added to waiting queue, position #"
                                    + r.queuePosition()
                    );
                }
            }

            out.println(
                    "Number of reserved seats: " + held
                            + " (must always be 1)"
            );

            out.println(
                    "The passenger does not pay. Waiting 5 seconds..."
            );

            Thread.sleep(5500);

            Reservation now = demoService.activeReservations()
                    .stream()
                    .filter(r -> r.getStatus() == ReservationStatus.HELD)
                    .findFirst()
                    .orElseThrow();

            out.println(
                    "Current seat holder: " + now.getPassengerName()
                            + " — payment will be made now."
            );

            out.println("  " + demoService.pay(now.getId()));

            out.println(
                    "Refunding the paid ticket -> the seat "
                            + "will be offered to the next passenger:"
            );

            demoService.refund(now.getId());

            Thread.sleep(300);

            out.println("Simulation completed successfully.");

        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();

        } catch (ExecutionException e) {
            out.println("Simulation error: " + e.getMessage());

        } finally {
            db.close();
        }
    }

    // ------------------------------------------------------------
    // Helper methods

    private Train pickTrain() {
        List<Train> all = trains.findAll();

        for (int i = 0; i < all.size(); i++) {
            out.println((i + 1) + ". " + all.get(i));
        }

        return all.get(
                index(readInt("Train number: "), all.size())
        );
    }

    private String pickStop(Train t, String label) {
        List<String> stops = t.getStops();

        for (int i = 0; i < stops.size(); i++) {
            out.println("  " + (i + 1) + ". " + stops.get(i));
        }

        return stops.get(
                index(readInt(label + " (number): "), stops.size())
        );
    }

    private WagonType pickType() {
        WagonType[] types = WagonType.values();

        for (int i = 0; i < types.length; i++) {
            out.println((i + 1) + ". " + types[i].label());
        }

        return types[
                index(readInt("Wagon type (number): "), types.length)
        ];
    }

    private int index(int number, int size) {
        if (number < 1 || number > size) {
            throw new IllegalArgumentException(
                    "Invalid number: " + number
            );
        }

        return number - 1;
    }

    private String ask(String prompt) {
        out.print(prompt);
        out.flush();

        return in.nextLine().trim();
    }

    private int readInt(String prompt) {
        while (true) {
            try {
                return Integer.parseInt(ask(prompt));

            } catch (NumberFormatException e) {
                out.println("Please enter a valid number!");
            }
        }
    }

    private long readLong(String prompt) {
        while (true) {
            try {
                return Long.parseLong(ask(prompt));

            } catch (NumberFormatException e) {
                out.println("Please enter a valid number!");
            }
        }
    }
}