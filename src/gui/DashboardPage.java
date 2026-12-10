package gui;

import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.Dimension;
import java.awt.GridBagConstraints;
import java.awt.GridBagLayout;
import java.awt.GridLayout;
import java.awt.Insets;
import java.util.ArrayList;
import java.util.List;

import javax.swing.BoxLayout;
import javax.swing.JLabel;
import javax.swing.JPanel;

import models.Announcement;
import models.Club;
import models.Event;
import services.CampusService;

/**
 * Template for the three dashboards. This class draws the stat cards, the two tables and the
 * announcement list; each role overrides load() to say what goes in them. Which version of
 * load() runs is decided at run time (dynamic method dispatch), like Dashboard.run() in the
 * console version.
 */
public abstract class DashboardPage extends Page {
    private static final long serialVersionUID = 1L;

    /** One stat card. */
    protected static final class Tile {
        final String label;
        final String value;
        final String hint;
        final Color accent;

        Tile(String label, String value, String hint, Color accent) {
            this.label = label;
            this.value = value;
            this.hint = hint;
            this.accent = accent;
        }
    }

    /** One table panel. */
    protected static final class Block {
        final String title;
        final String navKey;
        final String[] columns;
        final List<Object[]> rows;
        final int[] widths;
        final int weight;

        Block(String title, String navKey, String[] columns, List<Object[]> rows, int[] widths,
              int weight) {
            this.title = title;
            this.navKey = navKey;
            this.columns = columns;
            this.rows = rows;
            this.widths = widths;
            this.weight = weight;
        }
    }

    /** Everything a dashboard shows, gathered on the background thread. */
    protected static final class Data {
        final List<Tile> tiles = new ArrayList<>();
        final List<Block> blocks = new ArrayList<>();
        final List<FeedPanel.Item> feed = new ArrayList<>();
        String feedTitle = "Latest announcements";

        void tile(String label, int value, String hint, Color accent) {
            tiles.add(new Tile(label, String.valueOf(value), hint, accent));
        }
    }

    private final JPanel tilesRow = new JPanel();
    private final JPanel blocksRow = new JPanel(new GridBagLayout());
    private final JLabel feedTitle = Card.title("Latest announcements");
    private final FeedPanel feed = new FeedPanel("No announcements yet");

    protected DashboardPage(AppContext ctx, AppShell shell) {
        super(ctx, shell);
        tilesRow.setOpaque(false);
        blocksRow.setOpaque(false);

        Card feedCard = new Card(new BorderLayout(0, 8));
        feedCard.add(feedTitle, BorderLayout.NORTH);
        feedCard.add(feed, BorderLayout.CENTER);
        feedCard.setPreferredSize(new Dimension(100, 210));

        JPanel stack = new JPanel();
        stack.setOpaque(false);
        stack.setLayout(new BoxLayout(stack, BoxLayout.Y_AXIS));
        stack.add(tilesRow);
        stack.add(javax.swing.Box.createVerticalStrut(16));
        stack.add(blocksRow);
        stack.add(javax.swing.Box.createVerticalStrut(16));
        stack.add(feedCard);
        add(ScrollBody.wrap(stack), BorderLayout.CENTER);
    }

    /** Fills the data object. Runs on a background thread, with the backend lock held. */
    protected abstract void load(Data data) throws Exception;

    @Override
    public final void refresh() {
        read(() -> {
            Data data = new Data();
            load(data);
            return data;
        }, this::render);
    }

    private void render(Data data) {
        tilesRow.removeAll();
        tilesRow.setLayout(new GridLayout(1, Math.max(1, data.tiles.size()), 16, 0));
        for (Tile tile : data.tiles) {
            StatCard card = new StatCard(tile.label, tile.accent);
            card.set(tile.label, tile.value, tile.hint);
            tilesRow.add(card);
        }
        tilesRow.setPreferredSize(new Dimension(100, 104));
        tilesRow.setMaximumSize(new Dimension(Integer.MAX_VALUE, 104));

        blocksRow.removeAll();
        GridBagConstraints c = new GridBagConstraints();
        c.fill = GridBagConstraints.BOTH;
        c.weighty = 1;
        for (int i = 0; i < data.blocks.size(); i++) {
            Block block = data.blocks.get(i);
            DataTable table = new DataTable(block.columns);
            table.setHeading(block.title, "View all", () -> shell.show(block.navKey));
            table.hideToolbar();
            table.compact(5);
            table.setEmptyText("Nothing here yet");
            table.widths(block.widths);
            table.setRows(block.rows);
            c.gridx = i;
            c.weightx = block.weight;
            c.insets = new Insets(0, i == 0 ? 0 : 8, 0, i == data.blocks.size() - 1 ? 0 : 8);
            blocksRow.add(table, c);
        }
        blocksRow.setPreferredSize(new Dimension(100, 310));
        blocksRow.setMaximumSize(new Dimension(Integer.MAX_VALUE, 310));

        feedTitle.setText(data.feedTitle);
        feed.setItems(data.feed);
        revalidate();
        repaint();
    }

    // ----- helpers for the subclasses -----

    /** The newest few announcements as feed items. */
    protected static List<FeedPanel.Item> latest(CampusService service,
                                                 java.util.function.Predicate<Announcement> keep,
                                                 int count) {
        List<Announcement> all = service.announcements();
        java.util.Map<String, String> clubs = Fmt.clubNames(service);
        List<FeedPanel.Item> items = new ArrayList<>();
        for (int i = all.size() - 1; i >= 0 && items.size() < count; i--) {
            Announcement a = all.get(i);
            if (keep.test(a)) {
                String source = clubs.getOrDefault(a.getClubId(), "College-wide");
                items.add(new FeedPanel.Item(source, a.getDate().toString(), a.getMessage()));
            }
        }
        return items;
    }

    protected static int membersOf(Club club) {
        return club.getSortedMemberIds().size();
    }

    protected static boolean upcoming(Event event) {
        return !event.isPast();
    }
}
