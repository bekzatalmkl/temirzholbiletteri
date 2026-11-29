package kz.ktzh.schedule;

public class LuxWagon extends Wagon {
    public LuxWagon(int number) {
        super(number, 18);
    }

    public LuxWagon(int number, int seatCount) {
        super(number, seatCount);
    }

    @Override
    public WagonType type() {
        return WagonType.LUX;
    }
}
