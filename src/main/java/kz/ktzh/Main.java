package kz.ktzh;

import java.io.PrintStream;
import java.nio.charset.StandardCharsets;
import java.time.Clock;
import java.time.Duration;

import kz.ktzh.graph.RailwayGraph;
import kz.ktzh.schedule.Repository;
import kz.ktzh.schedule.SeedData;
import kz.ktzh.schedule.SqliteSeedRepository;
import kz.ktzh.schedule.SqliteTrainRepository;
import kz.ktzh.schedule.Train;
import kz.ktzh.tickets.BookingService;
import kz.ktzh.tickets.Database;
import kz.ktzh.tickets.HoldExpiryScheduler;
import kz.ktzh.tickets.SqliteTicketDao;
import kz.ktzh.ui.ConsoleApp;

public class Main {

    public static void main(String[] args) {

        // Set UTF-8 encoding for the Windows terminal
        if (System.getProperty("os.name").toLowerCase().contains("win")) {
            try {
                new ProcessBuilder("cmd", "/c", "chcp 65001 > nul")
                        .inheritIO()
                        .start()
                        .waitFor();
            } catch (Exception ignored) {
                // Encoding change is optional
            }
        }

        PrintStream out = new PrintStream(
                System.out, true, StandardCharsets.UTF_8
        );
        System.setOut(out);

        // Initialize database
        Database db = Database.open("jdbc:sqlite:data/ktzh.db");

        // Initialize railway graph
        RailwayGraph graph = SeedData.graph();

        // Save initial railway data into SQLite
        SqliteSeedRepository seedRepository =
                new SqliteSeedRepository(db);

        Repository<Train, String> initialTrains =
                SeedData.trains();

        seedRepository.save(initialTrains);

        out.println("Railway data saved successfully!");

        // Load trains from SQLite database
        SqliteTrainRepository trainRepository =
                new SqliteTrainRepository(db);

        Repository<Train, String> trains =
                trainRepository.loadAll();

        out.println("Trains loaded from SQLite successfully!");

        // Initialize ticket booking services
        SqliteTicketDao dao = new SqliteTicketDao(db);

        BookingService service = new BookingService(
                trains,
                graph,
                dao,
                Duration.ofMinutes(10),
                Clock.systemUTC()
        );

        ConsoleApp app = new ConsoleApp(
                out, graph, trains, service, dao
        );

        // Load previous booking data
        service.loadFromDatabase();

        out.println("Previous booking data loaded successfully!");

        // Start automatic ticket expiration scheduler
        try (HoldExpiryScheduler scheduler =
                     HoldExpiryScheduler.start(service, 1000)) {

            app.run();
        }

        // Close database connection
        db.close();
    }
}