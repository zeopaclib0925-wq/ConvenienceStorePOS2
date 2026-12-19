package pos;

public class NoDiscount implements DiscountPolicy {

    @Override
    public double getDiscount(double subtotal) {
        return 0.0;
    }
}
 