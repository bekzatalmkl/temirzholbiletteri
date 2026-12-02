package kz.ktzh.schedule;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.HashMap;
import java.util.Map;

import kz.ktzh.tickets.Database;

public class SqliteSeedRepository {

    private final Database database;

    public SqliteSeedRepository(Database database) {
        this.database = database;
    }

    public void save(Repository<Train, String> trains) {
        Connection connection = database.connection();

        try {
            connection.setAutoCommit(false);

            try {
                for (Train train : trains.findAll()) {
                    saveTrain(connection, train);
                }

                connection.commit();
            } catch (SQLException e) {
                connection.rollback();
                throw e;
            } finally {
                connection.setAutoCommit(true);
            }

        } catch (SQLException e) {
            throw new RuntimeException("Could not save railway data", e);
        }
    }

    private void saveTrain(Connection connection, Train train)
            throws SQLException {

        try (PreparedStatement ps = connection.prepareStatement(
                "INSERT OR IGNORE INTO trains(id, name, departure) VALUES (?, ?, ?)")) {
            ps.setString(1, train.getId());
            ps.setString(2, train.getName());
            ps.setString(3, train.getDeparture().toString());
            ps.executeUpdate();
        }

        Map<String, Integer> stationIds = new HashMap<>();

        for (String station : train.getStops()) {
            try (PreparedStatement ps = connection.prepareStatement(
                    "INSERT OR IGNORE INTO stations(name) VALUES (?)")) {
                ps.setString(1, station);
                ps.executeUpdate();
            }

            try (PreparedStatement ps = connection.prepareStatement(
                    "SELECT id FROM stations WHERE name = ?")) {
                ps.setString(1, station);

                try (ResultSet rs = ps.executeQuery()) {
                    if (rs.next()) {
                        stationIds.put(station, rs.getInt("id"));
                    }
                }
            }
        }

        for (int i = 0; i < train.getStops().size(); i++) {
            try (PreparedStatement ps = connection.prepareStatement(
                    "INSERT OR IGNORE INTO train_stops(train_id, station_id, stop_order) VALUES (?, ?, ?)")) {
                ps.setString(1, train.getId());
                ps.setInt(2, stationIds.get(train.getStops().get(i)));
                ps.setInt(3, i);
                ps.executeUpdate();
            }
        }

        for (Wagon wagon : train.getWagons()) {
            try (PreparedStatement ps = connection.prepareStatement(
                    "INSERT OR IGNORE INTO wagons(train_id, wagon_number, wagon_type, seat_count, price_multiplier) VALUES (?, ?, ?, ?, ?)")) {
                ps.setString(1, train.getId());
                ps.setInt(2, wagon.getNumber());
                ps.setString(3, wagon.type().name());
                ps.setInt(4, wagon.getSeatCount());
                ps.setDouble(5, wagon.type().multiplier());
                ps.executeUpdate();
            }
        }
    }
}