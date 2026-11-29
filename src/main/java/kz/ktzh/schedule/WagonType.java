package kz.ktzh.schedule;

/** Wagon types and their price multipliers. */
public enum WagonType {
    PLATZKART("Third Class", 1.0),
    COUPE("Coupe", 1.6),
    LUX("Luxury", 2.5);

    private final String label;
    private final double multiplier;

    WagonType(String label, double multiplier) {
        this.label = label;
        this.multiplier = multiplier;
    }

    public String label() {
        return label;
    }

    public double multiplier() {
        return multiplier;
    }
}