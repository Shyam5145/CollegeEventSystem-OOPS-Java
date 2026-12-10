package gui;

import java.awt.BorderLayout;
import java.awt.Dimension;
import java.awt.Font;
import java.awt.Window;
import java.util.List;

import javax.swing.BorderFactory;
import javax.swing.JDialog;
import javax.swing.JPanel;

/** A small read-only pop-up that shows a table (club members, student details...). */
public final class TableDialog {
    private TableDialog() {
    }

    public static void show(Window owner, String title, String subtitle, String[] columns,
                            List<Object[]> rows) {
        JDialog dialog = new JDialog(owner, title, java.awt.Dialog.ModalityType.APPLICATION_MODAL);
        JPanel root = new JPanel(new BorderLayout(0, 12));
        root.setBackground(Theme.BG);
        root.setBorder(BorderFactory.createEmptyBorder(18, 20, 16, 20));
        JPanel head = new JPanel(new BorderLayout(0, 2));
        head.setOpaque(false);
        head.add(Theme.label(title, Font.BOLD, 18f, Theme.TEXT), BorderLayout.NORTH);
        head.add(Theme.label(subtitle, Font.PLAIN, 12.5f, Theme.MUTED), BorderLayout.CENTER);
        root.add(head, BorderLayout.NORTH);

        DataTable table = new DataTable(columns);
        table.hideSearch();
        table.hideToolbar();
        table.setRows(rows);
        table.setEmptyText("No records");
        table.setPreferredSize(new Dimension(560, 300));
        root.add(table, BorderLayout.CENTER);

        ModernButton close = new ModernButton("Close", ModernButton.Kind.PRIMARY);
        close.addActionListener(e -> dialog.dispose());
        JPanel south = new JPanel(new java.awt.FlowLayout(java.awt.FlowLayout.RIGHT, 0, 0));
        south.setOpaque(false);
        south.add(close);
        root.add(south, BorderLayout.SOUTH);

        dialog.setContentPane(root);
        dialog.pack();
        dialog.setLocationRelativeTo(owner);
        dialog.setVisible(true);
    }
}
