package kz.ktzh.tickets;

import java.time.Instant;

import kz.ktzh.schedule.WagonType;

/** Бронь / билет. HELD — уақытша ұсталған, PAID — төленген. */
public class Reservation {
    private final long id;
    private final String passengerName;
    private final String trainId;
    private final SeatKey seat;
    private final WagonType wagonType;
    private final int fromIdx;
    private final int toIdx;
    private final String fromStation;
    private final String toStation;
    private final long price;
    private final Instant holdUntil;
    private volatile ReservationStatus status;
    private volatile Instant paidAt;

    public Reservation(long id, String passengerName, String trainId, SeatKey seat, WagonType wagonType,
                       int fromIdx, int toIdx, String fromStation, String toStation, long price,
                       ReservationStatus status, Instant holdUntil, Instant paidAt) {
        this.id = id;
        this.passengerName = passengerName;
        this.trainId = trainId;
        this.seat = seat;
        this.wagonType = wagonType;
        this.fromIdx = fromIdx;
        this.toIdx = toIdx;
        this.fromStation = fromStation;
        this.toStation = toStation;
        this.price = price;
        this.status = status;
        this.holdUntil = holdUntil;
        this.paidAt = paidAt;
    }

    public long getId() { return id; }
    public String getPassengerName() { return passengerName; }
    public String getTrainId() { return trainId; }
    public SeatKey getSeat() { return seat; }
    public WagonType getWagonType() { return wagonType; }
    public int getFromIdx() { return fromIdx; }
    public int getToIdx() { return toIdx; }
    public String getFromStation() { return fromStation; }
    public String getToStation() { return toStation; }
    public long getPrice() { return price; }
    public Instant getHoldUntil() { return holdUntil; }
    public ReservationStatus getStatus() { return status; }
    public Instant getPaidAt() { return paidAt; }

    void setStatus(ReservationStatus status) { this.status = status; }
    void setPaidAt(Instant paidAt) { this.paidAt = paidAt; }

    public boolean isActive() {
        return status == ReservationStatus.HELD || status == ReservationStatus.PAID;
    }

    /** Бағыттың [from, to) бөліктерімен қиылыса ма? */
    public boolean overlaps(int from, int to) {
        return fromIdx < to && from < toIdx;
    }

    @Override
    public String toString() {
        return "Бронь №" + id + " " + passengerName + ": " + fromStation + " → " + toStation
                + ", " + seat + ", " + price + " тг [" + status + "]";
    }
}
