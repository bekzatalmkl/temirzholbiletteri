package kz.ktzh.tickets;

import java.time.Instant;
import java.util.List;

/** DAO интерфейсі: билеттерді дерекқорда сақтау. */
public interface TicketDao {
    /** Билет пен төлемді БІР транзакцияда сақтайды. */
    void savePaid(Reservation reservation);

    /** Билет күйін REFUNDED етіп, қайтару жазбасын БІР транзакцияда қосады. */
    void markRefunded(long ticketId, long amount, Instant at);

    List<Reservation> findPaid();

    long maxId();
}
