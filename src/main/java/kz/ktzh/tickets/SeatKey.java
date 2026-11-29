package kz.ktzh.tickets;

/** Орынның бірегей мекенжайы: пойыз, вагон, орын нөмірі. */
public record SeatKey(String trainId, int wagon, int seat) {
    @Override
    public String toString() {
        return trainId + ", вагон " + wagon + ", орын " + seat;
    }
}
