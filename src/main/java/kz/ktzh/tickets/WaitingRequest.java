package kz.ktzh.tickets;

import java.time.Instant;

import kz.ktzh.schedule.WagonType;

/** Кезектегі өтінім: орын босағанда жүйе осы тізімді басынан қарайды. */
public record WaitingRequest(long id, Passenger passenger, String trainId, String from, String to,
                             WagonType type, Instant createdAt) {
}
