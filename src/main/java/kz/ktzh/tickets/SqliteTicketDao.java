package kz.ktzh.tickets;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.time.Instant;
import java.util.ArrayList;
import java.util.List;

import kz.ktzh.schedule.WagonType;

public class SqliteTicketDao implements TicketDao {

    @FunctionalInterface
    private interface SqlWork {
        void run(Connection c) throws SQLException;
    }

    private final Connection conn;

    public SqliteTicketDao(Database db) {
        this.conn = db.connection();
    }

    /** Транзакция: сәтті болса commit, қате болса rollback. */
    private synchronized void inTransaction(SqlWork work) {
        try {
            conn.setAutoCommit(false);
            try {
                work.run(conn);
                conn.commit();
            } catch (SQLException | RuntimeException e) {
                conn.rollback();
                throw e;
            } finally {
                conn.setAutoCommit(true);
            }
        } catch (SQLException e) {
            throw new DataAccessException("Дерекқор қатесі: " + e.getMessage(), e);
        }
    }

    @Override
    public void savePaid(Reservation r) {
        inTransaction(c -> {
            try (PreparedStatement ps = c.prepareStatement(
                    "INSERT INTO tickets(id, passenger, train_id, wagon_no, seat_no, wagon_type, from_idx, "
                            + "to_idx, from_station, to_station, price, status, paid_at) "
                            + "VALUES (?,?,?,?,?,?,?,?,?,?,?,?,?)")) {
                ps.setLong(1, r.getId());
                ps.setString(2, r.getPassengerName());
                ps.setString(3, r.getTrainId());
                ps.setInt(4, r.getSeat().wagon());
                ps.setInt(5, r.getSeat().seat());
                ps.setString(6, r.getWagonType().name());
                ps.setInt(7, r.getFromIdx());
                ps.setInt(8, r.getToIdx());
                ps.setString(9, r.getFromStation());
                ps.setString(10, r.getToStation());
                ps.setLong(11, r.getPrice());
                ps.setString(12, "PAID");
                ps.setString(13, r.getPaidAt().toString());
                ps.executeUpdate();
            }
            try (PreparedStatement ps = c.prepareStatement(
                    "INSERT INTO payments(ticket_id, amount, paid_at) VALUES (?,?,?)")) {
                ps.setLong(1, r.getId());
                ps.setLong(2, r.getPrice());
                ps.setString(3, r.getPaidAt().toString());
                ps.executeUpdate();
            }
        });
    }

    @Override
    public void markRefunded(long ticketId, long amount, Instant at) {
        inTransaction(c -> {
            try (PreparedStatement ps = c.prepareStatement(
                    "UPDATE tickets SET status = 'REFUNDED' WHERE id = ? AND status = 'PAID'")) {
                ps.setLong(1, ticketId);
                if (ps.executeUpdate() != 1) {
                    throw new SQLException("Төленген билет табылмады: " + ticketId);
                }
            }
            try (PreparedStatement ps = c.prepareStatement(
                    "INSERT INTO refunds(ticket_id, amount, refunded_at) VALUES (?,?,?)")) {
                ps.setLong(1, ticketId);
                ps.setLong(2, amount);
                ps.setString(3, at.toString());
                ps.executeUpdate();
            }
        });
    }

    @Override
    public synchronized List<Reservation> findPaid() {
        List<Reservation> list = new ArrayList<>();
        try (Statement st = conn.createStatement();
             ResultSet rs = st.executeQuery("SELECT * FROM tickets WHERE status = 'PAID' ORDER BY id")) {
            while (rs.next()) {
                list.add(new Reservation(rs.getLong("id"), rs.getString("passenger"), rs.getString("train_id"),
                        new SeatKey(rs.getString("train_id"), rs.getInt("wagon_no"), rs.getInt("seat_no")),
                        WagonType.valueOf(rs.getString("wagon_type")), rs.getInt("from_idx"),
                        rs.getInt("to_idx"), rs.getString("from_station"), rs.getString("to_station"),
                        rs.getLong("price"), ReservationStatus.PAID, null, Instant.parse(rs.getString("paid_at"))));
            }
        } catch (SQLException e) {
            throw new DataAccessException("Билеттерді оқу қатесі: " + e.getMessage(), e);
        }
        return list;
    }

    @Override
    public synchronized long maxId() {
        try (Statement st = conn.createStatement();
             ResultSet rs = st.executeQuery("SELECT COALESCE(MAX(id), 0) FROM tickets")) {
            return rs.next() ? rs.getLong(1) : 0;
        } catch (SQLException e) {
            throw new DataAccessException("Қате: " + e.getMessage(), e);
        }
    }

    public synchronized int countPayments() {
        return count("payments");
    }

    public synchronized int countRefunds() {
        return count("refunds");
    }

    private int count(String table) {
        try (Statement st = conn.createStatement();
             ResultSet rs = st.executeQuery("SELECT COUNT(*) FROM " + table)) {
            return rs.next() ? rs.getInt(1) : 0;
        } catch (SQLException e) {
            throw new DataAccessException("Қате: " + e.getMessage(), e);
        }
    }
}
