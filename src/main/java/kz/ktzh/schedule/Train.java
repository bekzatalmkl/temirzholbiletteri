package kz.ktzh.schedule;

import java.time.LocalTime;
import java.util.List;
import java.util.Optional;

/** Train: route stops, wagons, and departure time. */
public class Train implements Identifiable<String> {
    private final String id;
    private final String name;
    private final List<String> stops;
    private final List<Wagon> wagons;
    private final LocalTime departure;

    public Train(String id, String name, List<String> stops, List<Wagon> wagons, LocalTime departure) {
        if (stops.size() < 2) {
            throw new IllegalArgumentException("A train must have at least 2 stops");
        }
        this.id = id;
        this.name = name;
        this.stops = List.copyOf(stops);
        this.wagons = List.copyOf(wagons);
        this.departure = departure;
    }

    @Override
    public String getId() {
        return id;
    }

    public String getName() {
        return name;
    }

    public List<String> getStops() {
        return stops;
    }

    public List<Wagon> getWagons() {
        return wagons;
    }

    public LocalTime getDeparture() {
        return departure;
    }

    public int indexOf(String station) {
        return stops.indexOf(station);
    }

    /** Checks whether the train travels from the specified starting station to the destination station. */
    public boolean serves(String from, String to) {
        int f = indexOf(from);
        int t = indexOf(to);
        return f >= 0 && t > f;
    }

    public List<Wagon> wagonsOf(WagonType type) {
        return wagons.stream().filter(w -> w.type() == type).toList();
    }

    public Optional<Wagon> wagon(int number) {
        return wagons.stream().filter(w -> w.getNumber() == number).findFirst();
    }

    @Override
    public String toString() {
        return id + " " + name + " (" + departure + ")";
    }
}