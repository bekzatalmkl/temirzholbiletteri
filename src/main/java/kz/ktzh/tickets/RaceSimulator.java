package kz.ktzh.tickets;

import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.ExecutionException;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;

import kz.ktzh.schedule.WagonType;

/** Бірнеше ағын бір мезгілде («бір секундта») орын алуға тырысатын симуляция. */
public final class RaceSimulator {
    private RaceSimulator() { }

    public static List<BookingService.BookingResult> race(BookingService service, String trainId, String from,
                                                          String to, WagonType type, List<String> names)
            throws InterruptedException, ExecutionException {
        ExecutorService pool = Executors.newFixedThreadPool(names.size());
        CountDownLatch ready = new CountDownLatch(names.size());
        CountDownLatch go = new CountDownLatch(1);
        List<Future<BookingService.BookingResult>> futures = new ArrayList<>();
        try {
            for (String name : names) {
                futures.add(pool.submit(() -> {
                    ready.countDown();
                    go.await();
                    return service.request(new Passenger(name), trainId, from, to, type);
                }));
            }
            ready.await();
            go.countDown();
            List<BookingService.BookingResult> results = new ArrayList<>();
            for (Future<BookingService.BookingResult> f : futures) {
                results.add(f.get());
            }
            return results;
        } finally {
            pool.shutdown();
        }
    }
}
