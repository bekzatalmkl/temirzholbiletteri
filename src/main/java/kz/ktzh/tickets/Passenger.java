package kz.ktzh.tickets;

public record Passenger(String name) {
    public Passenger {
        if (name == null || name.isBlank()) {
            throw new IllegalArgumentException("Жолаушы аты бос болмауы керек");
        }
    }
}
