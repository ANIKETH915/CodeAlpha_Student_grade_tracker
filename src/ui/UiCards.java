package ui;

import javax.swing.BorderFactory;
import javax.swing.JPanel;
import javax.swing.border.EmptyBorder;

/**
 * Shared card styling helpers for dashboard panels.
 */
public final class UiCards {

    private UiCards() {
    }

    public static void styleCard(JPanel card, AppTheme theme) {
        String title = String.valueOf(card.getClientProperty("cardTitle"));
        if ("null".equals(title)) {
            title = "";
        }
        card.setBackground(theme.card);
        card.setBorder(BorderFactory.createCompoundBorder(
            BorderFactory.createLineBorder(theme.border, 1, true),
            BorderFactory.createCompoundBorder(
                BorderFactory.createTitledBorder(
                    BorderFactory.createEmptyBorder(),
                    title, 0, 0, AppTheme.FONT_SECTION, theme.primary),
                new EmptyBorder(8, 12, 12, 12)
            )
        ));
    }
}
