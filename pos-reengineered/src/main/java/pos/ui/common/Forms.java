package pos.ui.common;

import java.awt.Component;
import java.awt.GridBagConstraints;
import java.awt.GridBagLayout;
import java.awt.Insets;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.format.DateTimeParseException;

import javax.swing.JComponent;
import javax.swing.JLabel;
import javax.swing.JOptionPane;
import javax.swing.JPanel;

import pos.service.ValidationException;

/**
 * Shared UI helpers: a label/field form builder and input parsing.
 * Legacy panels each repeated 50-100 lines of GridBagConstraints code and
 * parsed numbers with Util.parseIntOrDefault(..., 0), silently turning bad
 * input into 0.
 */
public final class Forms {
    private Forms() {}

    /** Two-column form: label (text or component) on the left, field on the right. */
    public static JPanel form(Object... labelFieldPairs) {
        JPanel panel = new JPanel(new GridBagLayout());
        GridBagConstraints c = new GridBagConstraints();
        c.insets = new Insets(4, 4, 4, 4);
        c.fill = GridBagConstraints.HORIZONTAL;
        for (int i = 0; i < labelFieldPairs.length; i += 2) {
            c.gridy = i / 2;
            c.gridx = 0;
            c.weightx = 0;
            Object label = labelFieldPairs[i];
            panel.add(label instanceof JComponent jc ? jc : new JLabel(String.valueOf(label)), c);
            c.gridx = 1;
            c.weightx = 1;
            panel.add((JComponent) labelFieldPairs[i + 1], c);
        }
        return panel;
    }

    public static int parseInt(String text, String field) {
        try {
            return Integer.parseInt(text.trim());
        } catch (NumberFormatException e) {
            throw new ValidationException(field + " must be a whole number");
        }
    }

    public static BigDecimal parseMoney(String text, String field) {
        try {
            return new BigDecimal(text.trim().replace("$", ""));
        } catch (NumberFormatException e) {
            throw new ValidationException(field + " must be a number");
        }
    }

    /** Blank = null (e.g. "always"). Format yyyy-MM-dd. */
    public static LocalDate parseDateOrNull(String text, String field) {
        if (text == null || text.isBlank()) return null;
        try {
            return LocalDate.parse(text.trim());
        } catch (DateTimeParseException e) {
            throw new ValidationException(field + " must be in yyyy-MM-dd format");
        }
    }

    /** Runs a UI action and shows business-rule errors in a dialog. */
    public static boolean run(Component parent, Runnable action) {
        try {
            action.run();
            return true;
        } catch (ValidationException e) {
            JOptionPane.showMessageDialog(parent, e.getMessage(), "Error", JOptionPane.ERROR_MESSAGE);
        } catch (RuntimeException e) {
            JOptionPane.showMessageDialog(parent, "Unexpected error: " + e.getMessage(), "Error",
                    JOptionPane.ERROR_MESSAGE);
        }
        return false;
    }
}
