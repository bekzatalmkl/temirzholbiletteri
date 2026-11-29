package kz.ktzh.tickets;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.stream.Collectors;

/** Есепті CSV және JSON файлдарына экспорттау. */
public final class ReportExporter {
    private ReportExporter() { }

    public static void exportCsv(Path path, List<Reservation> list) throws IOException {
        StringBuilder sb = new StringBuilder("\uFEFF");
        sb.append("id,passenger,train,wagon,seat,from,to,wagon_type,price,paid_at\n");
        for (Reservation r : list) {
            sb.append(r.getId()).append(',')
                    .append(csv(r.getPassengerName())).append(',')
                    .append(csv(r.getTrainId())).append(',')
                    .append(r.getSeat().wagon()).append(',')
                    .append(r.getSeat().seat()).append(',')
                    .append(csv(r.getFromStation())).append(',')
                    .append(csv(r.getToStation())).append(',')
                    .append(r.getWagonType()).append(',')
                    .append(r.getPrice()).append(',')
                    .append(r.getPaidAt() == null ? "" : r.getPaidAt()).append('\n');
        }
        write(path, sb.toString());
    }

    public static void exportJson(Path path, List<Reservation> list) throws IOException {
        String body = list.stream().map(r -> "  {"
                + "\"id\": " + r.getId()
                + ", \"passenger\": " + json(r.getPassengerName())
                + ", \"train\": " + json(r.getTrainId())
                + ", \"wagon\": " + r.getSeat().wagon()
                + ", \"seat\": " + r.getSeat().seat()
                + ", \"from\": " + json(r.getFromStation())
                + ", \"to\": " + json(r.getToStation())
                + ", \"wagonType\": " + json(r.getWagonType().name())
                + ", \"price\": " + r.getPrice()
                + ", \"paidAt\": " + (r.getPaidAt() == null ? "null" : json(r.getPaidAt().toString()))
                + "}").collect(Collectors.joining(",\n"));
        write(path, "[\n" + body + "\n]\n");
    }

    private static void write(Path path, String text) throws IOException {
        if (path.getParent() != null) {
            Files.createDirectories(path.getParent());
        }
        Files.writeString(path, text, StandardCharsets.UTF_8);
    }

    private static String csv(String s) {
        if (s.contains(",") || s.contains("\"") || s.contains("\n")) {
            return "\"" + s.replace("\"", "\"\"") + "\"";
        }
        return s;
    }

    private static String json(String s) {
        return "\"" + s.replace("\\", "\\\\").replace("\"", "\\\"").replace("\n", "\\n") + "\"";
    }
}
