package lab;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class CartContentsTest {
    private final CartContents cart = new CartContents();

    @Test
    void keepsBothTitlesAndCombinesRepeatedAdds() {
        cart.add("phoenix-project");
        cart.add("unicorn-project");
        cart.add("phoenix-project");

        assertEquals("phoenix-project=2\nunicorn-project=1", cart.snapshot());
    }

    @Test
    void decreasingTheLastCopyRemovesOnlyThatTitle() {
        cart.add("phoenix-project");
        cart.add("unicorn-project");
        cart.decrease("phoenix-project");

        assertEquals("unicorn-project=1", cart.snapshot());
    }

    @Test
    void rejectsCheckoutWhenTheCartChanged() {
        cart.add("phoenix-project");
        String stale = cart.snapshot();
        cart.add("unicorn-project");

        assertFalse(cart.checkout(stale));
        assertEquals("phoenix-project=1\nunicorn-project=1", cart.snapshot());
    }

    @Test
    void successfulCheckoutClearsTheCart() {
        cart.add("phoenix-project");

        assertTrue(cart.checkout(cart.snapshot()));
        assertEquals("", cart.snapshot());
    }
}
