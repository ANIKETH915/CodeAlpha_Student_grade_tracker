package ui;

import javax.swing.JComponent;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.border.EmptyBorder;
import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.Dimension;
import java.awt.Font;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.RenderingHints;

/**
 * Shared card styling — soft shadow, rounded corners, section headers.
 */
public final class UiCards {

    private UiCards() {
    }

    public static ShadowCard createCard(AppTheme theme) {
        return new ShadowCard(theme);
    }

    public static void styleCard(JPanel card, AppTheme theme) {
        card.setBackground(theme.card);
        card.setOpaque(false);
        if (card instanceof ShadowCard sc) {
            sc.setTheme(theme);
        }
        String title = String.valueOf(card.getClientProperty("cardTitle"));
        if (title != null && !"null".equals(title) && !title.isBlank()) {
            Object existing = card.getClientProperty("titleLabel");
            if (existing instanceof JLabel label) {
                label.setText(title);
                label.setForeground(theme.text);
            }
        }
        card.revalidate();
        card.repaint();
    }

    public static JLabel sectionTitle(String text, AppTheme theme) {
        JLabel l = new JLabel(text);
        l.setFont(AppTheme.FONT_SECTION);
        l.setForeground(theme.text);
        return l;
    }

    public static JLabel fieldLabel(String text, AppTheme theme) {
        JLabel l = new JLabel(text);
        l.setFont(AppTheme.FONT_LABEL);
        l.setForeground(theme.textMuted);
        return l;
    }

    public static void styleField(JComponent field, AppTheme theme) {
        field.setFont(AppTheme.FONT_BODY);
        field.setBackground(theme.fieldBg);
        field.setForeground(theme.text);
        field.setBorder(javax.swing.BorderFactory.createCompoundBorder(
            new RoundedLineBorder(theme.border, 8),
            new EmptyBorder(8, 12, 8, 12)));
        if (field instanceof javax.swing.JTextField tf) {
            tf.setCaretColor(theme.text);
            if (tf.getClientProperty("sgtFocusStyled") == null) {
                tf.putClientProperty("sgtFocusStyled", Boolean.TRUE);
                tf.addFocusListener(new java.awt.event.FocusAdapter() {
                    @Override
                    public void focusGained(java.awt.event.FocusEvent e) {
                        Color accent = theme.primary;
                        tf.setBorder(javax.swing.BorderFactory.createCompoundBorder(
                            new RoundedLineBorder(accent, 8),
                            new EmptyBorder(8, 12, 8, 12)));
                    }

                    @Override
                    public void focusLost(java.awt.event.FocusEvent e) {
                        tf.setBorder(javax.swing.BorderFactory.createCompoundBorder(
                            new RoundedLineBorder(theme.border, 8),
                            new EmptyBorder(8, 12, 8, 12)));
                    }
                });
            }
        }
    }

    /** Soft-shadow rounded card panel. */
    @SuppressWarnings({"serial", "this-escape"})
    public static class ShadowCard extends JPanel {
        private AppTheme theme;
        private final int arc = 14;
        private final int shadowPad = 6;

        public ShadowCard(AppTheme theme) {
            this.theme = theme;
            setOpaque(false);
            setLayout(new BorderLayout());
            setBorder(new EmptyBorder(shadowPad + 4, shadowPad + 4, shadowPad + 6, shadowPad + 4));
        }

        public void setTheme(AppTheme theme) {
            this.theme = theme;
            repaint();
        }

        @Override
        protected void paintComponent(Graphics g) {
            Graphics2D g2 = (Graphics2D) g.create();
            g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);

            int x = shadowPad / 2;
            int y = shadowPad / 2;
            int w = getWidth() - shadowPad;
            int h = getHeight() - shadowPad;

            // Soft layered shadow
            Color sh = theme != null ? theme.shadow : new Color(15, 23, 42, 28);
            g2.setColor(new Color(sh.getRed(), sh.getGreen(), sh.getBlue(), 12));
            g2.fillRoundRect(x + 2, y + 3, w, h, arc, arc);
            g2.setColor(new Color(sh.getRed(), sh.getGreen(), sh.getBlue(), 18));
            g2.fillRoundRect(x + 1, y + 2, w, h, arc, arc);

            g2.setColor(theme != null ? theme.card : Color.WHITE);
            g2.fillRoundRect(x, y, w, h, arc, arc);

            g2.setColor(theme != null ? theme.border : new Color(0xE2, 0xE8, 0xF0));
            g2.drawRoundRect(x, y, w - 1, h - 1, arc, arc);

            g2.dispose();
            super.paintComponent(g);
        }
    }

    /** Compact metric card used in analytics / details. Accent role: primary|success|warning|danger|accent */
    public static JPanel metricCard(String title, JLabel value, String accentRole, AppTheme theme) {
        JLabel titleLabel = new JLabel(title);
        titleLabel.setFont(new Font("Segoe UI", Font.BOLD, 10));
        titleLabel.putClientProperty("accentRole", accentRole);

        JPanel p = new JPanel(new BorderLayout(0, 4)) {
            @Override
            protected void paintComponent(Graphics g) {
                Graphics2D g2 = (Graphics2D) g.create();
                g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
                Color accent = resolveAccent(accentRole, theme);
                g2.setColor(theme.fieldBg);
                g2.fillRoundRect(0, 0, getWidth(), getHeight(), 10, 10);
                g2.setColor(accent);
                g2.fillRoundRect(0, 0, 4, getHeight(), 4, 4);
                g2.dispose();
                super.paintComponent(g);
            }
        };
        p.setOpaque(false);
        p.putClientProperty("titleLabel", titleLabel);
        p.putClientProperty("valueLabel", value);
        p.putClientProperty("accentRole", accentRole);
        p.setBorder(new EmptyBorder(10, 14, 10, 12));
        titleLabel.setForeground(resolveAccent(accentRole, theme));
        value.setFont(AppTheme.FONT_STAT_SM);
        value.setForeground(theme.text);
        value.setVerticalAlignment(javax.swing.SwingConstants.TOP);
        p.add(titleLabel, BorderLayout.NORTH);
        p.add(value, BorderLayout.CENTER);
        p.setMinimumSize(new Dimension(80, 56));
        // Grow with content — never clip long names
        Dimension pref = value.getPreferredSize();
        int h = Math.max(50, pref.height + 28);
        p.setPreferredSize(new Dimension(0, h));
        return p;
    }

    public static void refreshMetricCard(JPanel card, AppTheme theme) {
        Object role = card.getClientProperty("accentRole");
        Object titleObj = card.getClientProperty("titleLabel");
        Object valueObj = card.getClientProperty("valueLabel");
        Color accent = resolveAccent(role != null ? role.toString() : "primary", theme);
        if (titleObj instanceof JLabel t) {
            t.setForeground(accent);
        }
        if (valueObj instanceof JLabel v) {
            v.setForeground(theme.text);
        }
        card.repaint();
    }

    private static Color resolveAccent(String role, AppTheme theme) {
        if (role == null) return theme.primary;
        return switch (role) {
            case "success" -> theme.success;
            case "warning" -> theme.warning;
            case "danger" -> theme.danger;
            case "accent" -> theme.accent;
            default -> theme.primary;
        };
    }

    /** Simple rounded line border. */
    @SuppressWarnings("serial")
    public static class RoundedLineBorder extends javax.swing.border.AbstractBorder {
        private final Color color;
        private final int arc;

        public RoundedLineBorder(Color color, int arc) {
            this.color = color;
            this.arc = arc;
        }

        @Override
        public void paintBorder(java.awt.Component c, Graphics g, int x, int y, int width, int height) {
            Graphics2D g2 = (Graphics2D) g.create();
            g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
            g2.setColor(color);
            g2.drawRoundRect(x, y, width - 1, height - 1, arc, arc);
            g2.dispose();
        }

        @Override
        public java.awt.Insets getBorderInsets(java.awt.Component c) {
            return new java.awt.Insets(1, 1, 1, 1);
        }
    }
}
