package kz.ktzh.tickets;

import java.util.EnumMap;
import java.util.List;
import java.util.Map;
import java.util.TreeMap;
import java.util.stream.Collectors;

import kz.ktzh.schedule.WagonType;

/** Stream API арқылы есептер мен аналитика. */
public class ReportService {
    private final List<Reservation> paid;

    public ReportService(List<Reservation> paid) {
        this.paid = List.copyOf(paid);
    }

    public long totalRevenue() {
        return paid.stream().mapToLong(Reservation::getPrice).sum();
    }

    public Map<String, Long> revenueByTrain() {
        return paid.stream().collect(Collectors.groupingBy(Reservation::getTrainId, TreeMap::new,
                Collectors.summingLong(Reservation::getPrice)));
    }

    public Map<WagonType, Long> ticketsByWagonType() {
        return paid.stream().collect(Collectors.groupingBy(Reservation::getWagonType,
                () -> new EnumMap<>(WagonType.class), Collectors.counting()));
    }

    public List<Map.Entry<String, Long>> topRoutes(int n) {
        return paid.stream()
                .collect(Collectors.groupingBy(r -> r.getFromStation() + " → " + r.getToStation(),
                        Collectors.counting()))
                .entrySet().stream()
                .sorted(Map.Entry.<String, Long>comparingByValue().reversed()
                        .thenComparing(Map.Entry.comparingByKey()))
                .limit(n)
                .toList();
    }

    public List<String> passengerNames() {
        return paid.stream().map(Reservation::getPassengerName).distinct().sorted().toList();
    }

    public List<Reservation> ticketsAbove(long minPrice) {
        return paid.stream().filter(r -> r.getPrice() > minPrice).toList();
    }
}
