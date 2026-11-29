package kz.ktzh.schedule;

public class CoupeWagon extends Wagon {
    public CoupeWagon(int number) {
        super(number, 36);
    }

    public CoupeWagon(int number, int seatCount) {
        super(number, seatCount);
    }

    @Override
    public WagonType type() {
        return WagonType.COUPE;
    }
}
