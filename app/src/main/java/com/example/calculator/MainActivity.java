package com.example.calculator;

import android.os.Bundle;
import android.view.View;
import android.widget.Button;
import android.widget.TextView;

import androidx.appcompat.app.AppCompatActivity;

import java.util.ArrayList;
import java.util.List;

public class MainActivity extends AppCompatActivity {

    private static final String OPERATORS = "+−×÷";

    private TextView tvDisplay;
    private final StringBuilder expression = new StringBuilder();

    // True right after "=" was pressed: the display is showing a result,
    // not an expression currently being typed.
    private boolean showingResult = false;
    // True if the last "=" produced an error (e.g. division by zero).
    private boolean inErrorState = false;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_main);

        tvDisplay = findViewById(R.id.tvDisplay);
        updateDisplay("0");

        setupNumberButton(R.id.btn0, "0");
        setupNumberButton(R.id.btn1, "1");
        setupNumberButton(R.id.btn2, "2");
        setupNumberButton(R.id.btn3, "3");
        setupNumberButton(R.id.btn4, "4");
        setupNumberButton(R.id.btn5, "5");
        setupNumberButton(R.id.btn6, "6");
        setupNumberButton(R.id.btn7, "7");
        setupNumberButton(R.id.btn8, "8");
        setupNumberButton(R.id.btn9, "9");

        findViewById(R.id.btnDecimal).setOnClickListener(v -> onDecimalPressed());

        setupOperatorButton(R.id.btnAdd, "+");
        setupOperatorButton(R.id.btnSubtract, "−");
        setupOperatorButton(R.id.btnMultiply, "×");
        setupOperatorButton(R.id.btnDivide, "÷");

        findViewById(R.id.btnEquals).setOnClickListener(v -> onEqualsPressed());
        findViewById(R.id.btnClear).setOnClickListener(v -> onClearPressed());
        findViewById(R.id.btnBackspace).setOnClickListener(v -> onBackspacePressed());
    }

    private void setupNumberButton(int id, String digit) {
        Button button = findViewById(id);
        button.setOnClickListener(v -> onDigitPressed(digit));
    }

    private void setupOperatorButton(int id, String operator) {
        Button button = findViewById(id);
        button.setOnClickListener(v -> onOperatorPressed(operator));
    }

    // ---------- Button handlers ----------

    private void onDigitPressed(String digit) {
        if (inErrorState || showingResult) {
            // Start a brand-new expression after an error or a completed result
            expression.setLength(0);
            showingResult = false;
            inErrorState = false;
        }
        expression.append(digit);
        updateDisplay(expression.toString());
    }

    private void onDecimalPressed() {
        if (inErrorState || showingResult) {
            expression.setLength(0);
            expression.append("0");
            showingResult = false;
            inErrorState = false;
        }

        String currentNumber = currentNumberSegment();
        if (currentNumber.contains(".")) {
            // Already has a decimal point in the number being typed — ignore extra taps
            return;
        }
        if (currentNumber.isEmpty()) {
            expression.append("0");
        }
        expression.append(".");
        updateDisplay(expression.toString());
    }

    private void onOperatorPressed(String operator) {
        if (inErrorState) {
            // Can't continue an errored expression
            return;
        }
        if (showingResult) {
            // Continue calculating from the previous result
            showingResult = false;
        }
        if (expression.length() == 0) {
            if (operator.equals("−")) {
                // Allow a leading minus for negative numbers
                expression.append(operator);
            }
            updateDisplay(expression.toString());
            return;
        }

        char lastChar = expression.charAt(expression.length() - 1);
        if (isOperator(lastChar)) {
            // Replace the trailing operator instead of stacking two in a row
            expression.setCharAt(expression.length() - 1, operator.charAt(0));
        } else {
            expression.append(operator);
        }
        updateDisplay(expression.toString());
    }

    private void onEqualsPressed() {
        if (inErrorState) {
            return;
        }
        if (expression.length() == 0) {
            return;
        }

        String toEvaluate = stripTrailingOperator(expression.toString());
        if (toEvaluate.isEmpty()) {
            return;
        }

        try {
            double result = evaluate(toEvaluate);
            String formatted = formatResult(result);
            expression.setLength(0);
            expression.append(formatted);
            updateDisplay(formatted);
            showingResult = true;
        } catch (ArithmeticException divisionByZero) {
            showError();
        } catch (Exception malformedExpression) {
            showError();
        }
    }

    private void onClearPressed() {
        expression.setLength(0);
        showingResult = false;
        inErrorState = false;
        updateDisplay("0");
    }

    private void onBackspacePressed() {
        if (inErrorState) {
            onClearPressed();
            return;
        }
        if (showingResult) {
            // Backspacing a finished result just starts a fresh entry
            onClearPressed();
            return;
        }
        if (expression.length() > 0) {
            expression.deleteCharAt(expression.length() - 1);
        }
        updateDisplay(expression.length() == 0 ? "0" : expression.toString());
    }

    // ---------- Helpers ----------

    private void showError() {
        expression.setLength(0);
        inErrorState = true;
        showingResult = false;
        updateDisplay("Error");
    }

    private void updateDisplay(String text) {
        tvDisplay.setText(text);
    }

    private boolean isOperator(char c) {
        return OPERATORS.indexOf(c) >= 0;
    }

    // Returns the number currently being typed (after the last operator), for decimal-point checks
    private String currentNumberSegment() {
        String text = expression.toString();
        int lastOpIndex = -1;
        for (int i = 0; i < text.length(); i++) {
            if (isOperator(text.charAt(i)) && i != 0) { // ignore a leading minus sign
                lastOpIndex = i;
            }
        }
        return text.substring(lastOpIndex + 1);
    }

    private String stripTrailingOperator(String text) {
        int end = text.length();
        while (end > 0 && isOperator(text.charAt(end - 1))) {
            end--;
        }
        return text.substring(0, end);
    }

    /** Tokenizes and evaluates a simple arithmetic string, respecting × ÷ before + −. */
    private double evaluate(String text) {
        List<String> tokens = tokenize(text);

        // First pass: resolve × and ÷ left to right
        List<String> reduced = new ArrayList<>();
        reduced.add(tokens.get(0));
        int i = 1;
        while (i < tokens.size()) {
            String op = tokens.get(i);
            String nextNumber = tokens.get(i + 1);
            if (op.equals("×") || op.equals("÷")) {
                double left = Double.parseDouble(reduced.get(reduced.size() - 1));
                double right = Double.parseDouble(nextNumber);
                double result;
                if (op.equals("×")) {
                    result = left * right;
                } else {
                    if (right == 0) {
                        throw new ArithmeticException("Division by zero");
                    }
                    result = left / right;
                }
                reduced.set(reduced.size() - 1, String.valueOf(result));
            } else {
                reduced.add(op);
                reduced.add(nextNumber);
            }
            i += 2;
        }

        // Second pass: resolve + and − left to right
        double total = Double.parseDouble(reduced.get(0));
        int j = 1;
        while (j < reduced.size()) {
            String op = reduced.get(j);
            double value = Double.parseDouble(reduced.get(j + 1));
            if (op.equals("+")) {
                total += value;
            } else { // "−"
                total -= value;
            }
            j += 2;
        }
        return total;
    }

    /** Splits "12+5×3" into ["12", "+", "5", "×", "3"], handling a leading negative number. */
    private List<String> tokenize(String text) {
        List<String> tokens = new ArrayList<>();
        StringBuilder currentNumber = new StringBuilder();

        for (int i = 0; i < text.length(); i++) {
            char c = text.charAt(i);
            if (isOperator(c) && !(i == 0 && c == '−')) {
                tokens.add(currentNumber.toString());
                currentNumber.setLength(0);
                tokens.add(String.valueOf(c));
            } else {
                currentNumber.append(c);
            }
        }
        tokens.add(currentNumber.toString());
        return tokens;
    }

    private String formatResult(double result) {
        if (result == Math.floor(result) && !Double.isInfinite(result)) {
            return String.valueOf((long) result);
        }
        // Trim excess decimal noise from floating point math
        String formatted = String.valueOf(Math.round(result * 1_000_000d) / 1_000_000d);
        return formatted;
    }
}
