package lab;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class PaymentAmountTest {
    @Test
    void acceptsPositiveAmountsInWholeCents() {
        assertTrue(Service.isValidAmount("1"));
        assertTrue(Service.isValidAmount("2600"));
    }

    @Test
    void rejectsZeroAndNegativeAmounts() {
        assertFalse(Service.isValidAmount("0"));
        assertFalse(Service.isValidAmount("-2600"));
    }

    @Test
    void rejectsDecimalAmountsAndAmountsAboveTheLimit() {
        assertFalse(Service.isValidAmount("26.00"));
        assertFalse(Service.isValidAmount("1000000000"));
    }
}
