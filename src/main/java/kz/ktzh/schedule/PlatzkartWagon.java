package kz.ktzh.schedule;

public class PlatzkartWagon extends Wagon {
    public PlatzkartWagon(int number) {
        super(number, 54);
    }

    public PlatzkartWagon(int number, int seatCount) {
        super(number, seatCount);
    }

    @Override
    public WagonType type() {
        return WagonType.PLATZKART;
    }
}
