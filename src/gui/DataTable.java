package gui;

import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.Component;
import java.awt.Cursor;
import java.awt.Dimension;
import java.awt.Font;
import java.awt.FontMetrics;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.RenderingHints;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

import javax.swing.BorderFactory;
import javax.swing.JComboBox;
import javax.swing.JComponent;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.JTable;
import javax.swing.JTextField;
import javax.swing.ListSelectionModel;
import javax.swing.RowFilter;
import javax.swing.SwingConstants;
import javax.swing.Timer;
import javax.swing.table.AbstractTableModel;
import javax.swing.table.DefaultTableCellRenderer;
import javax.swing.table.JTableHeader;
import javax.swing.table.TableCellRenderer;
import javax.swing.table.TableColumn;
import javax.swing.table.TableRowSorter;

/**
 * A card with a search box, filter drop-downs, action buttons and a styled, sortable table.
 * Columns named Status, You, Membership or Rating-like words are drawn as coloured badges,
 * and Fmt.Seats values are drawn as progress bars.
 */
public class DataTable extends Card {
    private static final long serialVersionUID = 1L;
    private static final int ROW_HEIGHT = 40;

    private final String[] columns;
    private final List<Object[]> rows = new ArrayList<>();
    private final RowModel model = new RowModel();
    private final JTable table;
    private final TableRowSorter<RowModel> sorter = new TableRowSorter<>(model);
    private final JPanel toolbar = new JPanel(new WrapLayout(java.awt.FlowLayout.LEFT, 8, 4));
    private final JPanel north = new JPanel(new BorderLayout());
    private final JTextField search = new JTextField(14) {
        private static final long serialVersionUID = 1L;

        /** Draws a grey "Search..." hint while the box is empty. */
        @Override
        protected void paintComponent(Graphics g) {
            super.paintComponent(g);
            if (getText().isEmpty()) {
                Graphics2D g2 = (Graphics2D) g.create();
                g2.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING,
                        RenderingHints.VALUE_TEXT_ANTIALIAS_ON);
                g2.setFont(getFont());
                g2.setColor(new Color(0x9AA3B5));
                g2.drawString("Search...", getInsets().left,
                        (getHeight() - g2.getFontMetrics().getHeight()) / 2
                                + g2.getFontMetrics().getAscent());
                g2.dispose();
            }
        }
    };
    private final List<JComboBox<String>> filterBoxes = new ArrayList<>();
    private final List<Integer> filterColumns = new ArrayList<>();
    private final List<Runnable> selectionListeners = new ArrayList<>();
    private final Timer searchDelay;
    private boolean localSearch = true;
    private Runnable onQueryChange;
    private String emptyText = "Nothing to show here yet";
    private int lastToolbarHeight = -1;

    public DataTable(String... columns) {
        super(new BorderLayout(0, 8));
        this.columns = columns;
        table = new JTable(model) {
            private static final long serialVersionUID = 1L;
    
            /** Draws a friendly message in the empty table area. */
            @Override
            protected void paintComponent(Graphics g) {
                super.paintComponent(g);
                if (getRowCount() == 0) {
                    Graphics2D g2 = (Graphics2D) g.create();
                    g2.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING,
                            RenderingHints.VALUE_TEXT_ANTIALIAS_ON);
                    g2.setFont(Theme.font(Font.PLAIN, 13f));
                    g2.setColor(Theme.MUTED);
                    FontMetrics fm = g2.getFontMetrics();
                    g2.drawString(emptyText, (getWidth() - fm.stringWidth(emptyText)) / 2,
                            Math.max(60, getHeight() / 2));
                    g2.dispose();
                }
            }
        };
        setBorder(BorderFactory.createEmptyBorder(12, 14, 14, 14));

        Theme.styleField(search);
        search.setToolTipText("Type to filter the rows");
        searchDelay = new Timer(250, e -> queryChanged());
        searchDelay.setRepeats(false);
        search.getDocument().addDocumentListener(new javax.swing.event.DocumentListener() {
            @Override
            public void insertUpdate(javax.swing.event.DocumentEvent e) {
                searchDelay.restart();
            }

            @Override
            public void removeUpdate(javax.swing.event.DocumentEvent e) {
                searchDelay.restart();
            }

            @Override
            public void changedUpdate(javax.swing.event.DocumentEvent e) {
                searchDelay.restart();
            }
        });
        toolbar.setOpaque(false);
        toolbar.add(search);
        toolbar.addComponentListener(new java.awt.event.ComponentAdapter() {
            @Override
            public void componentResized(java.awt.event.ComponentEvent e) {
                int height = toolbar.getPreferredSize().height;
                if (height != lastToolbarHeight) {        // wrapped onto another row
                    lastToolbarHeight = height;
                    toolbar.revalidate();
                }
            }
        });
        north.setOpaque(false);
        north.add(toolbar, BorderLayout.CENTER);
        add(north, BorderLayout.NORTH);

        buildTable();
        JScrollPane scroll = new JScrollPane(table);
        scroll.setBorder(BorderFactory.createLineBorder(Theme.LINE));
        scroll.getViewport().setBackground(Color.WHITE);
        scroll.getVerticalScrollBar().setUnitIncrement(18);
        add(scroll, BorderLayout.CENTER);
    }

    private void buildTable() {
        table.setRowHeight(ROW_HEIGHT);
        table.setShowGrid(false);
        table.setIntercellSpacing(new Dimension(0, 0));
        table.setFillsViewportHeight(true);
        table.setFont(Theme.font(Font.PLAIN, 13f));
        table.setForeground(Theme.TEXT);
        table.setSelectionMode(ListSelectionModel.SINGLE_SELECTION);
        table.setRowSorter(sorter);
        table.setSelectionBackground(Theme.PRIMARY_SOFT);
        table.setSelectionForeground(Theme.TEXT);
        CellRenderer renderer = new CellRenderer();
        table.setDefaultRenderer(Object.class, renderer);
        table.setDefaultRenderer(Number.class, renderer);   // JTable has its own for numbers
        table.getSelectionModel().addListSelectionListener(e -> {
            if (!e.getValueIsAdjusting()) {
                fireSelection();
            }
        });
        JTableHeader header = table.getTableHeader();
        header.setReorderingAllowed(false);
        header.setPreferredSize(new Dimension(100, 38));
        header.setDefaultRenderer(new HeaderRenderer());
        table.addMouseListener(new MouseAdapter() {
            @Override
            public void mouseClicked(MouseEvent e) {
                // double-click behaves like pressing the first action button
                if (e.getClickCount() == 2 && doubleClick != null && table.getSelectedRow() >= 0) {
                    doubleClick.run();
                }
            }
        });
        table.setCursor(Cursor.getPredefinedCursor(Cursor.DEFAULT_CURSOR));
    }

    private Runnable doubleClick;

    // ----- configuration -----

    /** Adds a button (or any component) to the toolbar. */
    public void addAction(JComponent component) {
        toolbar.add(component);
    }

    /** Adds "label [drop-down]". With column >= 0 the table filters itself on that column. */
    public JComboBox<String> addFilter(String label, int column, String... options) {
        JComboBox<String> box = new JComboBox<>(options);
        box.setFont(Theme.font(Font.PLAIN, 12.5f));
        box.setPreferredSize(new Dimension(Math.max(120, box.getPreferredSize().width), 34));
        box.addActionListener(e -> queryChanged());
        JLabel text = Theme.label(label, Font.PLAIN, 12f, Theme.MUTED);
        int at = 0;                       // the filters go right after the search box
        for (int i = 0; i < toolbar.getComponentCount(); i++) {
            if (toolbar.getComponent(i) == search) {
                at = i;
            }
        }
        at += 1 + filterBoxes.size() * 2;
        toolbar.add(text, at);
        toolbar.add(box, at + 1);
        filterBoxes.add(box);
        filterColumns.add(column);
        return box;
    }

    /** Puts a title (and an optional link-style button) above the toolbar. */
    public void setHeading(String text, String linkText, Runnable linkAction) {
        JPanel head = new JPanel(new BorderLayout());
        head.setOpaque(false);
        head.setBorder(BorderFactory.createEmptyBorder(0, 2, 6, 0));
        head.add(Card.title(text), BorderLayout.WEST);
        if (linkText != null) {
            ModernButton link = new ModernButton(linkText, ModernButton.Kind.GHOST);
            link.setPreferredSize(new Dimension(link.getPreferredSize().width, 30));
            link.addActionListener(e -> linkAction.run());
            head.add(link, BorderLayout.EAST);
        }
        north.add(head, BorderLayout.NORTH);
    }

    public void hideSearch() {
        search.setVisible(false);
    }

    /** Hides the whole toolbar (used by the small tables on the dashboards). */
    public void hideToolbar() {
        toolbar.setVisible(false);
    }

    /** When false the table does not filter itself; onQueryChange is the only reaction. */
    public void setLocalSearch(boolean local) {
        this.localSearch = local;
    }

    public void onQueryChange(Runnable action) {
        this.onQueryChange = action;
    }

    public String query() {
        return search.getText().trim();
    }

    public void setEmptyText(String text) {
        this.emptyText = text;
    }

    public void widths(int... widths) {
        for (int i = 0; i < widths.length && i < table.getColumnCount(); i++) {
            TableColumn column = table.getColumnModel().getColumn(i);
            column.setPreferredWidth(widths[i]);
            column.setMinWidth(Math.min(widths[i], (int) (widths[i] * 0.8)));
        }
    }

    public void setMultiSelect(boolean multi) {
        table.setSelectionMode(multi ? ListSelectionModel.MULTIPLE_INTERVAL_SELECTION
                : ListSelectionModel.SINGLE_SELECTION);
    }

    /** Shrinks the table so it shows about this many rows (dashboard panels). */
    public void compact(int visibleRows) {
        table.setPreferredScrollableViewportSize(
                new Dimension(300, ROW_HEIGHT * visibleRows));
    }

    public void onSelectionChanged(Runnable listener) {
        selectionListeners.add(listener);
    }

    public void onDoubleClick(Runnable action) {
        this.doubleClick = action;
    }

    public JTable table() {
        return table;
    }

    // ----- data -----

    /** Replaces the rows and tries to keep the same row selected (matched on column 0). */
    public void setRows(List<Object[]> newRows) {
        Set<String> selectedKeys = new HashSet<>();
        for (Object[] row : selectedRows()) {
            selectedKeys.add(String.valueOf(row[0]));
        }
        rows.clear();
        rows.addAll(newRows);
        model.fireTableDataChanged();
        if (!selectedKeys.isEmpty()) {
            for (int viewRow = 0; viewRow < table.getRowCount(); viewRow++) {
                Object[] row = rows.get(table.convertRowIndexToModel(viewRow));
                if (selectedKeys.contains(String.valueOf(row[0]))) {
                    table.addRowSelectionInterval(viewRow, viewRow);
                }
            }
        }
        applyFilters();
        fireSelection();
    }

    public List<Object[]> selectedRows() {
        List<Object[]> result = new ArrayList<>();
        for (int viewRow : table.getSelectedRows()) {
            int modelRow = table.convertRowIndexToModel(viewRow);
            if (modelRow >= 0 && modelRow < rows.size()) {
                result.add(rows.get(modelRow));
            }
        }
        return result;
    }

    /** The first selected row, or null. */
    public Object[] selected() {
        List<Object[]> chosen = selectedRows();
        return chosen.isEmpty() ? null : chosen.get(0);
    }

    public List<Object[]> allRows() {
        return new ArrayList<>(rows);
    }

    /** Number of rows currently visible after filtering. */
    public int visibleCount() {
        return table.getRowCount();
    }

    /** The visible rows as CSV text, in the order shown on screen. */
    public List<String> csvLines() {
        List<String> lines = new ArrayList<>();
        lines.add(csv(columns));
        for (int viewRow = 0; viewRow < table.getRowCount(); viewRow++) {
            Object[] row = rows.get(table.convertRowIndexToModel(viewRow));
            String[] cells = new String[columns.length];
            for (int c = 0; c < columns.length; c++) {
                cells[c] = String.valueOf(row[c]);
            }
            lines.add(csv(cells));
        }
        return lines;
    }

    private static String csv(String[] cells) {
        StringBuilder line = new StringBuilder();
        for (int i = 0; i < cells.length; i++) {
            if (i > 0) {
                line.append(',');
            }
            line.append('"').append(cells[i].replace("\"", "\"\"")).append('"');
        }
        return line.toString();
    }

    // ----- filtering -----

    private void queryChanged() {
        applyFilters();
        if (onQueryChange != null) {
            onQueryChange.run();
        }
    }

    private void applyFilters() {
        List<RowFilter<RowModel, Integer>> parts = new ArrayList<>();
        String text = search.getText().trim().toLowerCase();
        if (localSearch && !text.isEmpty()) {
            parts.add(new RowFilter<RowModel, Integer>() {
                @Override
                public boolean include(Entry<? extends RowModel, ? extends Integer> entry) {
                    for (int i = 0; i < entry.getValueCount(); i++) {
                        if (entry.getStringValue(i).toLowerCase().contains(text)) {
                            return true;
                        }
                    }
                    return false;
                }
            });
        }
        for (int i = 0; i < filterBoxes.size(); i++) {
            int column = filterColumns.get(i);
            JComboBox<String> box = filterBoxes.get(i);
            if (column >= 0 && box.getSelectedIndex() > 0) {
                String wanted = String.valueOf(box.getSelectedItem());
                parts.add(new RowFilter<RowModel, Integer>() {
                    @Override
                    public boolean include(Entry<? extends RowModel, ? extends Integer> entry) {
                        return entry.getStringValue(column).equalsIgnoreCase(wanted);
                    }
                });
            }
        }
        sorter.setRowFilter(parts.isEmpty() ? null : RowFilter.andFilter(parts));
        table.repaint();
    }

    private void fireSelection() {
        for (Runnable listener : selectionListeners) {
            listener.run();
        }
    }

    // ----- model and renderers -----

    private final class RowModel extends AbstractTableModel {
        private static final long serialVersionUID = 1L;

        @Override
        public int getRowCount() {
            return rows.size();
        }

        @Override
        public int getColumnCount() {
            return columns.length;
        }

        @Override
        public String getColumnName(int column) {
            return columns[column];
        }

        @Override
        public Object getValueAt(int row, int column) {
            return rows.get(row)[column];
        }

        /** The column's class lets the sorter compare numbers, dates and seats properly. */
        @Override
        public Class<?> getColumnClass(int column) {
            for (Object[] row : rows) {
                if (row[column] != null) {
                    return row[column].getClass();
                }
            }
            return String.class;
        }
    }

    private boolean isBadgeColumn(int modelColumn) {
        String name = columns[modelColumn];
        return name.equals("Status") || name.equals("You") || name.equals("Membership");
    }

    private final class CellRenderer extends DefaultTableCellRenderer {
        private static final long serialVersionUID = 1L;
        private final Badge badge = new Badge();
        private final SeatBar bar = new SeatBar();

        @Override
        public Component getTableCellRendererComponent(JTable t, Object value, boolean selected,
                                                       boolean focus, int row, int column) {
            int modelColumn = t.convertColumnIndexToModel(column);
            Color background = selected ? Theme.PRIMARY_SOFT
                    : row % 2 == 0 ? Color.WHITE : new Color(0xFAFBFE);
            if (value instanceof Fmt.Seats) {
                bar.set((Fmt.Seats) value, background);
                return bar;
            }
            if (isBadgeColumn(modelColumn)) {
                badge.set(String.valueOf(value), background);
                return badge;
            }
            super.getTableCellRendererComponent(t, value, selected, false, row, column);
            setBackground(background);
            setForeground(Theme.TEXT);
            setBorder(BorderFactory.createEmptyBorder(0, 10, 0, 10));
            setHorizontalAlignment(SwingConstants.LEFT);
            setToolTipText(value == null ? null : String.valueOf(value));
            return this;
        }
    }

    /** Coloured pill for status words. */
    private static final class Badge extends JPanel {
        private static final long serialVersionUID = 1L;
        private String text = "";

        Badge() {
            setOpaque(true);
        }

        void set(String text, Color background) {
            this.text = text;
            setBackground(background);
        }

        @Override
        protected void paintComponent(Graphics graphics) {
            super.paintComponent(graphics);
            Graphics2D g = (Graphics2D) graphics.create();
            g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
            g.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING,
                    RenderingHints.VALUE_TEXT_ANTIALIAS_ON);
            Color color = Theme.statusColor(text);
            g.setFont(Theme.font(Font.BOLD, 11.5f));
            FontMetrics fm = g.getFontMetrics();
            String shown = color == null ? text : text.substring(0, 1).toUpperCase()
                    + text.substring(1).toLowerCase();
            if (color == null) {
                g.setColor(Theme.MUTED);
                g.drawString(shown, 12, (getHeight() - fm.getHeight()) / 2 + fm.getAscent());
            } else {
                int w = fm.stringWidth(shown) + 20;
                int h = 24;
                int y = (getHeight() - h) / 2;
                g.setColor(new Color(color.getRed(), color.getGreen(), color.getBlue(), 32));
                g.fillRoundRect(10, y, w, h, h, h);
                g.setColor(color);
                g.drawString(shown, 20, y + (h - fm.getHeight()) / 2 + fm.getAscent());
            }
            g.dispose();
        }
    }

    /** A thin progress bar with the "taken / capacity" text beside it. */
    private static final class SeatBar extends JPanel {
        private static final long serialVersionUID = 1L;
        private Fmt.Seats seats = new Fmt.Seats(0, 1);

        SeatBar() {
            setOpaque(true);
        }

        void set(Fmt.Seats seats, Color background) {
            this.seats = seats;
            setBackground(background);
        }

        @Override
        protected void paintComponent(Graphics graphics) {
            super.paintComponent(graphics);
            Graphics2D g = (Graphics2D) graphics.create();
            g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
            g.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING,
                    RenderingHints.VALUE_TEXT_ANTIALIAS_ON);
            int barWidth = Math.max(40, getWidth() - 90);
            int y = getHeight() / 2 - 4;
            g.setColor(new Color(0xE5E9F2));
            g.fillRoundRect(12, y, barWidth, 8, 8, 8);
            double ratio = Math.min(1.0, seats.ratio());
            Color fill = ratio >= 1.0 ? Theme.DANGER : ratio >= 0.75 ? Theme.WARNING : Theme.PRIMARY;
            g.setColor(fill);
            g.fillRoundRect(12, y, Math.max(ratio > 0 ? 8 : 0, (int) (barWidth * ratio)), 8, 8, 8);
            g.setFont(Theme.font(Font.PLAIN, 12f));
            g.setColor(Theme.TEXT);
            FontMetrics fm = g.getFontMetrics();
            g.drawString(seats.toString(), 12 + barWidth + 8,
                    (getHeight() - fm.getHeight()) / 2 + fm.getAscent());
            g.dispose();
        }
    }

    private static final class HeaderRenderer implements TableCellRenderer {
        private final JLabel label = new JLabel();

        HeaderRenderer() {
            label.setOpaque(true);
            label.setBackground(new Color(0xF6F7FB));
            label.setForeground(Theme.MUTED);
            label.setFont(Theme.font(Font.BOLD, 12f));
            label.setBorder(BorderFactory.createCompoundBorder(
                    BorderFactory.createMatteBorder(0, 0, 1, 0, Theme.LINE),
                    BorderFactory.createEmptyBorder(0, 12, 0, 12)));
        }

        @Override
        public Component getTableCellRendererComponent(JTable t, Object value, boolean selected,
                                                       boolean focus, int row, int column) {
            String arrow = "";
            if (t.getRowSorter() != null) {
                for (javax.swing.RowSorter.SortKey key : t.getRowSorter().getSortKeys()) {
                    if (key.getColumn() == t.convertColumnIndexToModel(column)) {
                        arrow = key.getSortOrder() == javax.swing.SortOrder.ASCENDING
                                ? "  ▲" : key.getSortOrder() == javax.swing.SortOrder.DESCENDING
                                ? "  ▼" : "";
                    }
                }
            }
            label.setText(String.valueOf(value) + arrow);
            return label;
        }
    }
}
