package vn.edu.course.calculator;

import org.junit.Test;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.fail;

public class CalculatorEngineTest {
    @Test public void evaluatesPrecedenceChainedOperationsAndDecimals() {
        assertEquals("14", CalculatorEngine.evaluate("2+3×4"));
        assertEquals("7.5", CalculatorEngine.evaluate("1.5×5"));
        assertEquals("4", CalculatorEngine.evaluate("8÷2÷1"));
    }

    @Test public void evaluatesNegativeAndVeryLargeValuesWithoutDisplayOverflow() {
        assertEquals("-3.25", CalculatorEngine.evaluate("-3.5+0.25"));
        assertEquals("100000000000000000000", CalculatorEngine.evaluate("99999999999999999998+1"));
    }

    @Test public void rejectsDivisionByZeroAndMalformedExpressions() {
        assertThrows(ArithmeticException.class, () -> CalculatorEngine.evaluate("12÷0"));
        assertThrows(IllegalArgumentException.class, () -> CalculatorEngine.evaluate("2.3.4"));
        assertThrows(IllegalArgumentException.class, () -> CalculatorEngine.evaluate("5+"));
    }

    private static void assertThrows(Class<? extends RuntimeException> expected, Runnable action) {
        try {
            action.run();
            fail("Expected " + expected.getSimpleName());
        } catch (RuntimeException error) {
            if (!expected.isInstance(error)) throw error;
        }
    }
}
