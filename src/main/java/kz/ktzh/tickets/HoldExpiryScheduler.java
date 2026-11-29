package kz.ktzh.tickets;

import java.util.concurrent.Executors;
import java.util.concurrent.ScheduledExecutorService;
import java.util.concurrent.TimeUnit;

/** Фон ағыны: мерзімі өткен ұстауларды үнемі тексеріп тұрады. */
public final class HoldExpiryScheduler implements AutoCloseable {
    private final ScheduledExecutorService executor;

    private HoldExpiryScheduler(BookingService service, long periodMillis) {
        executor = Executors.newSingleThreadScheduledExecutor(r -> {
            Thread t = new Thread(r, "hold-expiry");
            t.setDaemon(true);
            return t;
        });
        executor.scheduleAtFixedRate(() -> {
            try {
                service.expireHolds();
            } catch (RuntimeException e) {
                System.err.println("Hold тексеру қатесі: " + e.getMessage());
            }
        }, periodMillis, periodMillis, TimeUnit.MILLISECONDS);
    }

    public static HoldExpiryScheduler start(BookingService service, long periodMillis) {
        return new HoldExpiryScheduler(service, periodMillis);
    }

    @Override
    public void close() {
        executor.shutdownNow();
    }
}
