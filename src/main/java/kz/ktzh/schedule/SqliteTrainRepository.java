package kz.ktzh.schedule;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.time.LocalTime;
import java.util.ArrayList;
import java.util.List;

import kz.ktzh.tickets.Database;

public class SqliteTrainRepository {

    private final Database database;

    public SqliteTrainRepository(Database database) {
        this.database = database;
    }

    public Repository<Train, String> loadAll() {

        Repository<Train, String> repository = new Repository<>();

        Connection connection = database.connection();

        String sql = """
                SELECT id, name, departure
                FROM trains
                ORDER BY id
                """;

        try (PreparedStatement ps = connection.prepareStatement(sql);
             ResultSet rs = ps.executeQuery()) {

            while (rs.next()) {

                String trainId = rs.getString("id");
                String name = rs.getString("name");
                LocalTime departure =
                        LocalTime.parse(rs.getString("departure"));

                List<String> stops = loadStops(connection, trainId);
                List<Wagon> wagons = loadWagons(connection, trainId);

                Train train = new Train(
                        trainId,
                        name,
                        stops,
                        wagons,
                        departure
                );

                repository.add(train);
            }

            return repository;

        } catch (SQLException e) {
            throw new RuntimeException(
                    "Could not load trains from SQLite", e
            );
        }
    }

    private List<String> loadStops(
            Connection connection, String trainId)
            throws SQLException {

        List<String> stops = new ArrayList<>();

        String sql = """
                SELECT s.name
                FROM train_stops ts
                JOIN stations s ON ts.station_id = s.id
                WHERE ts.train_id = ?
                ORDER BY ts.stop_order
                """;

        try (PreparedStatement ps = connection.prepareStatement(sql)) {

            ps.setString(1, trainId);

            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    stops.add(rs.getString("name"));
                }
            }
        }

        return stops;
    }

    private List<Wagon> loadWagons(
            Connection connection, String trainId)
            throws SQLException {

        List<Wagon> wagons = new ArrayList<>();

        String sql = """
                SELECT wagon_number, wagon_type, seat_count
                FROM wagons
                WHERE train_id = ?
                ORDER BY wagon_number
                """;

        try (PreparedStatement ps = connection.prepareStatement(sql)) {

            ps.setString(1, trainId);

            try (ResultSet rs = ps.executeQuery()) {

                while (rs.next()) {

                    int number = rs.getInt("wagon_number");
                    int seatCount = rs.getInt("seat_count");

                    WagonType type = WagonType.valueOf(
                            rs.getString("wagon_type")
                    );

                    Wagon wagon;

                    switch (type) {
                        case PLATZKART ->
                                wagon = new PlatzkartWagon(number, seatCount);

                        case COUPE ->
                                wagon = new CoupeWagon(number, seatCount);

                        case LUX ->
                                wagon = new LuxWagon(number, seatCount);

                        default ->
                                throw new IllegalArgumentException(
                                        "Unknown wagon type: " + type
                                );
                    }

                    wagons.add(wagon);
                }
            }
        }

        return wagons;
    }
}
