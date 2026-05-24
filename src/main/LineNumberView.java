package main;

import javax.swing.*;
import javax.swing.event.*;
import javax.swing.text.*;
import java.awt.*;

public class LineNumberView extends JTextArea implements DocumentListener {

    private JTextPane textPane;
    private int lastLineCount = -1;

    public LineNumberView(JTextPane textPane) {
        this.textPane = textPane;

        setEditable(false);
        setBackground(new Color(50, 50, 50));
        setForeground(Color.LIGHT_GRAY);

        // 🔥 Match editor font EXACTLY
        setFont(new Font("Consolas", Font.PLAIN, 16));

        // 🔥 IMPORTANT: match top padding of editor
        setBorder(BorderFactory.createEmptyBorder(10, 8, 0, 8));

        textPane.getDocument().addDocumentListener(this);

        updateLineNumbers();
    }

    private void updateLineNumbers() {

    	int lines = textPane.getDocument().getDefaultRootElement().getElementCount();

    	if (lines == lastLineCount) return; // 🔥 skip unnecessary update
    	lastLineCount = lines;

        StringBuilder sb = new StringBuilder();

        // 🔥 Dynamic width (alignment fix)
        int digits = String.valueOf(lines).length();

        for (int i = 1; i <= lines; i++) {
            sb.append(String.format("%" + digits + "d", i)).append("\n");
        }

        setText(sb.toString());
    }

    @Override
    public void insertUpdate(DocumentEvent e) {
        updateLineNumbers();
    }

    @Override
    public void removeUpdate(DocumentEvent e) {
        updateLineNumbers();
    }

    @Override
    public void changedUpdate(DocumentEvent e) {
        updateLineNumbers();
    }
}