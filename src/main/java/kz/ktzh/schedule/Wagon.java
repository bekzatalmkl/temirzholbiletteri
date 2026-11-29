package kz.ktzh.schedule;

/** Абстракт вагон класы. Әр түрлі вагон өз түрін береді (полиморфизм). */
public abstract class Wagon implements Priceable {
    /** 1 км үшін базалық тариф (теңге). */
    public static final double BASE_RATE = 8.0;

    private final int number;
    private final int seatCount;

    protected Wagon(int number, int seatCount) {
        if (number <= 0 || seatCount <= 0) {
            throw new IllegalArgumentException("Вагон нөмірі мен орын саны оң болуы керек");
        }
        this.number = number;
        this.seatCount = seatCount;
    }

    public abstract WagonType type();

    public int getNumber() {
        return number;
    }

    public int getSeatCount() {
        return seatCount;
    }

    @Override
    public long price(int km) {
        return Math.round(km * BASE_RATE * type().multiplier());
    }

    @Override
    public String toString() {
        return "№" + number + " " + type().label() + " (" + seatCount + " орын)";
    }
}
