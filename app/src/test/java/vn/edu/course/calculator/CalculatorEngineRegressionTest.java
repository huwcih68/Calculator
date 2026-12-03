package vn.edu.course.calculator;

import org.junit.Test;
import static org.junit.Assert.*;

/** Baseline contracts before a visual redesign; intentionally leaves the engine unchanged. */
public class CalculatorEngineRegressionTest {
    @Test public void exactDecimalInputsAndTrailingZeros() {
        assertEquals("0.3", CalculatorEngine.evaluate("0.1+0.2"));
        assertEquals("0.02", CalculatorEngine.evaluate("0.1×0.2"));
        assertEquals("0.125", CalculatorEngine.evaluate("1÷8"));
        assertEquals("3", CalculatorEngine.evaluate("1.50+1.50"));
        assertEquals("0", CalculatorEngine.evaluate("-0.00"));
        assertEquals("0.5", CalculatorEngine.evaluate(".5"));
    }

    @Test public void precedenceAssociativityAndUnaryMinus() {
        assertEquals("14", CalculatorEngine.evaluate("2+3×4"));
        assertEquals("2", CalculatorEngine.evaluate("8÷2÷2"));
        assertEquals("5", CalculatorEngine.evaluate("10-3-2"));
        assertEquals("-6", CalculatorEngine.evaluate("2×-3"));
        assertEquals("5", CalculatorEngine.evaluate("2--3"));
        assertEquals("-0.5", CalculatorEngine.evaluate("1÷-2"));
        assertEquals("0.5", CalculatorEngine.evaluate("-.5+1"));
    }

    @Test public void unicodeAndAsciiOperatorsAreEquivalent() {
        assertEquals(CalculatorEngine.evaluate("6*7-12/3"),
                CalculatorEngine.evaluate("6×7−12÷3"));
    }

    @Test public void decimal64PrecisionPolicyIsExplicit() {
        assertEquals("0.3333333333333333", CalculatorEngine.evaluate("1÷3"));
        // Existing DECIMAL64 arithmetic rounds to 16 significant digits.
        assertEquals("100000000000000000000",
                CalculatorEngine.evaluate("99999999999999999998+1"));
        // A literal alone is not rounded by the parser.
        assertEquals("12345678901234567890", CalculatorEngine.evaluate("12345678901234567890"));
    }

    @Test public void malformedAndUnsupportedInputIsNeverSilentlyAccepted() {
        for (String input : new String[]{null, "", ".", "-", "2.3.4", "2+", "2×",
                "+2", "2 3", "(2+3)", "2%", "sin(0)", "NaN", "Infinity"}) {
            try {
                CalculatorEngine.evaluate(input);
                fail("Accepted invalid expression: " + input);
            } catch (IllegalArgumentException expected) {
                // Includes NumberFormatException; invalid input must not produce a value.
            }
        }
    }

    @Test public void everyRepresentationOfZeroDivisorIsRejected() {
        for (String input : new String[]{"1/0", "0÷0", "12÷0.000", "2/-0", "2÷-.0"}) {
            try {
                CalculatorEngine.evaluate(input);
                fail("Accepted zero divisor: " + input);
            } catch (ArithmeticException expected) {
                // Existing activity maps this to its localized divide-by-zero message.
            }
        }
    }
}
