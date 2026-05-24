package main;

import javax.swing.*;
import javax.swing.text.*;
import java.awt.*;
import java.util.regex.*;

public class SyntaxHighlighter {

    private JTextPane textPane;
    private StyledDocument doc;
    private Timer timer;

    private Style keywordStyle;
    private Style numberStyle;
    private Style stringStyle;
    private Style normalStyle;

    public SyntaxHighlighter(JTextPane textPane) {
        this.textPane = textPane;
        this.doc = textPane.getStyledDocument();

        // Styles
        keywordStyle = doc.addStyle("Keyword", null);
        StyleConstants.setForeground(keywordStyle, new Color(86, 156, 214)); // blue

        numberStyle = doc.addStyle("Number", null);
        StyleConstants.setForeground(numberStyle, new Color(181, 206, 168)); // green

        stringStyle = doc.addStyle("String", null);
        StyleConstants.setForeground(stringStyle, new Color(206, 145, 120)); // orange

        normalStyle = doc.addStyle("Normal", null);
        StyleConstants.setForeground(normalStyle, Color.WHITE);

        // Listen for changes
        timer = new Timer(200, e -> highlight()); // delay = 200ms
        timer.setRepeats(false);

        textPane.getDocument().addDocumentListener(new javax.swing.event.DocumentListener() {
            public void insertUpdate(javax.swing.event.DocumentEvent e) { restart(); }
            public void removeUpdate(javax.swing.event.DocumentEvent e) { restart(); }
            public void changedUpdate(javax.swing.event.DocumentEvent e) { restart(); }

            private void restart() {
                timer.restart();
            }
        });
    }

    private void highlight() {
        SwingUtilities.invokeLater(() -> {

            String text = textPane.getText();

            // reset
            doc.setCharacterAttributes(0, text.length(), normalStyle, false);

            // keywords
            String[] keywords = {"int", "String", "if", "else", "print"};

            for (String kw : keywords) {
                highlightPattern("\\b" + kw + "\\b", keywordStyle);
            }

            // numbers
            highlightPattern("\\b[0-9]+\\b", numberStyle);

            // strings
            highlightPattern("\".*?\"", stringStyle);
        });
    }

    private void highlightPattern(String pattern, Style style) {
        Matcher matcher = Pattern.compile(pattern).matcher(textPane.getText());

        while (matcher.find()) {
            doc.setCharacterAttributes(
                matcher.start(),
                matcher.end() - matcher.start(),
                style,
                false
            );
        }
    }
}