import javax.swing.BorderFactory;
import javax.swing.DefaultListModel;
import javax.swing.JComponent;
import javax.swing.JFrame;
import javax.swing.JLabel;
import javax.swing.JList;
import javax.swing.JPanel;
import javax.swing.JPopupMenu;
import javax.swing.JScrollPane;
import javax.swing.JTextField;
import javax.swing.JTextPane;
import javax.swing.ListCellRenderer;
import javax.swing.ListSelectionModel;
import javax.swing.SwingConstants;
import javax.swing.SwingUtilities;
import javax.swing.SwingWorker;
import javax.swing.event.DocumentEvent;
import javax.swing.event.DocumentListener;
import javax.swing.text.BadLocationException;
import javax.swing.text.SimpleAttributeSet;
import javax.swing.text.StyleConstants;
import javax.swing.text.StyledDocument;
import java.awt.BorderLayout;
import java.awt.CardLayout;
import java.awt.Color;
import java.awt.Component;
import java.awt.Cursor;
import java.awt.Dimension;
import java.awt.FlowLayout;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.GraphicsEnvironment;
import java.awt.GridBagConstraints;
import java.awt.GridBagLayout;
import java.awt.Insets;
import java.awt.Point;
import java.awt.RenderingHints;
import java.awt.event.KeyAdapter;
import java.awt.event.KeyEvent;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;
import java.awt.event.WindowAdapter;
import java.awt.event.WindowEvent;
import java.util.ArrayDeque;
import java.util.Collection;
import java.util.Deque;
import java.util.List;
import java.util.Locale;

/**
 * Retro terminal Swing GUI for the Mini Search Engine.
 * Integrates SearchEngine, DocumentStore, QueryQueue, SearchHistory, and Trie
 * through small adapter methods at the bottom of this class.
 */
public class SearchGUI extends JFrame {
    private static final String CARD_LIST = "LIST";
    private static final String CARD_EMPTY = "EMPTY";

    private final DocumentStore documentStore;
    private final SearchEngine searchEngine;
    private final QueryQueue queryQueue;
    private final SearchHistory searchHistory;
    private final Trie autocompleteTrie;
    private final String historyFilePath;

    // Top search and navigation controls
    private final JTextField searchField = new JTextField();
    private final Theme.RetroButton searchButton = new Theme.RetroButton("SEARCH");
    private final Theme.RetroButton backButton = new Theme.RetroButton("BACK");
    private final Theme.RetroButton forwardButton = new Theme.RetroButton("FORWARD");
    private final Theme.RetroButton undoButton = new Theme.RetroButton("UNDO");

    // Autocomplete popup under the search field
    private final JPopupMenu suggestionPopup = new JPopupMenu();
    private final DefaultListModel<String> suggestionModel = new DefaultListModel<>();
    private final JList<String> suggestionList = new JList<>(suggestionModel);

    // Left ranked results list and empty-state card
    private final DefaultListModel<ResultRow> resultsModel = new DefaultListModel<>();
    private final JList<ResultRow> resultsList = new JList<>(resultsModel);
    private final CardLayout resultsCards = new CardLayout();
    private final JPanel resultsCardPanel = new JPanel(resultsCards);
    private final JLabel emptyResultsLabel = new JLabel("Enter a query above to search.", SwingConstants.CENTER);

    // Right document viewer
    private final JLabel viewerTitleLabel = new JLabel("DOCUMENT VIEWER");
    private final JLabel matchCountLabel = new JLabel("0 matches");
    private final JTextPane viewerPane = new JTextPane();

    // Bottom status bar
    private final JLabel docsCountLabel = new JLabel();
    private final JLabel resultsCountLabel = new JLabel("RESULTS: 0");
    private final JLabel statusActionLabel = new JLabel("ACTION: Ready");

    // Sequential search queue state (accessed only on the Swing EDT)
    private final Deque<SearchTaskMeta> pendingTaskMeta = new ArrayDeque<>();
    private boolean workerRunning = false;
    private boolean suppressAutocomplete = false;
    private String activeQuery = "";

    public SearchGUI(
            DocumentStore documentStore,
            SearchEngine searchEngine,
            QueryQueue queryQueue,
            SearchHistory searchHistory,
            Trie autocompleteTrie,
            String historyFilePath
    ) {
        this.documentStore = documentStore;
        this.searchEngine = searchEngine;
        this.queryQueue = queryQueue;
        this.searchHistory = searchHistory;
        this.autocompleteTrie = autocompleteTrie;
        this.historyFilePath = historyFilePath;

        configureWindow();
        buildLayout();
        setupAutocomplete();
        wireEvents();
        refreshHistoryButtons();
        updateStatusBar(0, "Ready");
    }

    private void configureWindow() {
        setTitle("SEARCH ENGINE");
        setUndecorated(true);
        setSize(1280, 800);
        setMinimumSize(new Dimension(920, 600));
        setLocationRelativeTo(null);
        setDefaultCloseOperation(JFrame.DO_NOTHING_ON_CLOSE);
        setMaximizedBounds(GraphicsEnvironment.getLocalGraphicsEnvironment().getMaximumWindowBounds());
        getContentPane().setBackground(Theme.BG);

        addWindowListener(new WindowAdapter() {
            @Override
            public void windowClosing(WindowEvent e) {
                exitApplication();
            }
        });

        // Optional subtle non-interactive scanline overlay
        JComponent scanlineOverlay = new JComponent() {
            @Override
            public boolean contains(int x, int y) {
                return false;
            }

            @Override
            protected void paintComponent(Graphics g) {
                g.setColor(new Color(0, 0, 0, 14));
                for (int y = 0; y < getHeight(); y += 4) {
                    g.drawLine(0, y, getWidth(), y);
                }
            }
        };
        setGlassPane(scanlineOverlay);
        scanlineOverlay.setVisible(true);
    }

    private void buildLayout() {
        JPanel root = new JPanel(new BorderLayout(0, 0));
        root.setBackground(Theme.BG);
        root.setBorder(Theme.windowBorder());

        JPanel content = new JPanel(new BorderLayout(10, 10));
        content.setBackground(Theme.BG);
        content.setBorder(BorderFactory.createEmptyBorder(10, 10, 10, 10));

        content.add(buildTopBar(), BorderLayout.NORTH);
        content.add(buildCenterSplit(), BorderLayout.CENTER);
        content.add(buildStatusBar(), BorderLayout.SOUTH);

        root.add(buildTitleBar(), BorderLayout.NORTH);
        root.add(content, BorderLayout.CENTER);
        setContentPane(root);
    }

    private JPanel buildTitleBar() {
        JPanel titleBar = new JPanel(new BorderLayout(12, 0));
        titleBar.setBackground(Theme.PANEL_BG);
        titleBar.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createMatteBorder(0, 0, 2, 0, Theme.YELLOW),
                BorderFactory.createEmptyBorder(8, 12, 8, 12)
        ));

        JPanel dotsPanel = new JPanel(new FlowLayout(FlowLayout.LEFT, 8, 2));
        dotsPanel.setOpaque(false);
        dotsPanel.add(createWindowDot(Theme.DOT_RED, "Close", this::exitApplication));
        dotsPanel.add(createWindowDot(Theme.DOT_YELLOW, "Minimize", () -> setState(JFrame.ICONIFIED)));
        dotsPanel.add(createWindowDot(Theme.DOT_GREEN, "Maximize / Restore", this::toggleMaximize));

        JLabel titleLabel = new JLabel("SEARCH ENGINE", SwingConstants.CENTER);
        titleLabel.setFont(Theme.TITLE_FONT);
        titleLabel.setForeground(Theme.ACCENT);

        // Spacer balances the 3 left dots so the title sits visually centered
        JPanel rightSpacer = new JPanel();
        rightSpacer.setOpaque(false);
        rightSpacer.setPreferredSize(dotsPanel.getPreferredSize());

        titleBar.add(dotsPanel, BorderLayout.WEST);
        titleBar.add(titleLabel, BorderLayout.CENTER);
        titleBar.add(rightSpacer, BorderLayout.EAST);

        // Make the custom title bar draggable and double-click maximizable
        MouseAdapter dragHandler = new MouseAdapter() {
            private Point pressOffset;

            @Override
            public void mousePressed(MouseEvent e) {
                if (e.getClickCount() == 2 && SwingUtilities.isLeftMouseButton(e)) {
                    toggleMaximize();
                    return;
                }
                pressOffset = e.getPoint();
            }

            @Override
            public void mouseDragged(MouseEvent e) {
                if (pressOffset == null || (getExtendedState() & JFrame.MAXIMIZED_BOTH) != 0) {
                    return;
                }
                Point screen = e.getLocationOnScreen();
                setLocation(screen.x - pressOffset.x, screen.y - pressOffset.y);
            }
        };
        titleBar.addMouseListener(dragHandler);
        titleBar.addMouseMotionListener(dragHandler);

        return titleBar;
    }

    private JComponent createWindowDot(Color color, String tooltip, Runnable action) {
        JComponent dot = new JComponent() {
            private boolean hovered = false;

            {
                setPreferredSize(new Dimension(14, 14));
                setToolTipText(tooltip);
                setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
                addMouseListener(new MouseAdapter() {
                    @Override
                    public void mouseEntered(MouseEvent e) {
                        hovered = true;
                        repaint();
                    }

                    @Override
                    public void mouseExited(MouseEvent e) {
                        hovered = false;
                        repaint();
                    }

                    @Override
                    public void mouseClicked(MouseEvent e) {
                        if (SwingUtilities.isLeftMouseButton(e)) {
                            action.run();
                        }
                    }
                });
            }

            @Override
            protected void paintComponent(Graphics g) {
                Graphics2D g2 = (Graphics2D) g.create();
                g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
                g2.setColor(color);
                g2.fillOval(1, 1, getWidth() - 2, getHeight() - 2);
                if (hovered) {
                    g2.setColor(Theme.YELLOW);
                    g2.drawOval(1, 1, getWidth() - 3, getHeight() - 3);
                }
                g2.dispose();
            }
        };
        return dot;
    }

    private JPanel buildTopBar() {
        JPanel topBar = new JPanel(new BorderLayout(10, 0));
        topBar.setBackground(Theme.PANEL_BG);
        topBar.setBorder(Theme.panelBorder(false, 12, 10));

        Theme.styleTextField(searchField);
        searchField.setPreferredSize(new Dimension(400, 44));

        JPanel buttonsPanel = new JPanel(new FlowLayout(FlowLayout.RIGHT, 8, 0));
        buttonsPanel.setOpaque(false);
        buttonsPanel.add(searchButton);
        buttonsPanel.add(backButton);
        buttonsPanel.add(forwardButton);
        buttonsPanel.add(undoButton);

        topBar.add(searchField, BorderLayout.CENTER);
        topBar.add(buttonsPanel, BorderLayout.EAST);
        return topBar;
    }

    private JPanel buildCenterSplit() {
        JPanel split = new JPanel(new GridBagLayout());
        split.setBackground(Theme.BG);

        GridBagConstraints gbc = new GridBagConstraints();
        gbc.gridy = 0;
        gbc.fill = GridBagConstraints.BOTH;
        gbc.weighty = 1.0;

        gbc.gridx = 0;
        gbc.weightx = 0.36;
        gbc.insets = new Insets(0, 0, 0, 5);
        split.add(buildResultsPanel(), gbc);

        gbc.gridx = 1;
        gbc.weightx = 0.64;
        gbc.insets = new Insets(0, 5, 0, 0);
        split.add(buildViewerPanel(), gbc);

        return split;
    }

    private JPanel buildResultsPanel() {
        JPanel panel = new JPanel(new BorderLayout(0, 8));
        panel.setBackground(Theme.PANEL_BG);
        Theme.bindFocusBorder(resultsList, panel, 10, 10);

        JLabel header = new JLabel("RANKED RESULTS (TOP 5)");
        header.setFont(Theme.HEADING_FONT);
        header.setForeground(Theme.ACCENT);
        header.setBorder(BorderFactory.createMatteBorder(0, 0, 1, 0, Theme.DIM));

        resultsList.setBackground(Theme.PANEL_BG);
        resultsList.setForeground(Theme.YELLOW);
        resultsList.setSelectionMode(ListSelectionModel.SINGLE_SELECTION);
        resultsList.setCellRenderer(new ResultCellRenderer());

        JScrollPane listScroll = new JScrollPane(resultsList);
        Theme.styleScrollPane(listScroll, null);
        listScroll.setBorder(BorderFactory.createEmptyBorder());

        emptyResultsLabel.setFont(Theme.BODY_FONT);
        emptyResultsLabel.setForeground(Theme.DIM);
        emptyResultsLabel.setBackground(Theme.PANEL_BG);
        emptyResultsLabel.setOpaque(true);

        resultsCardPanel.setBackground(Theme.PANEL_BG);
        resultsCardPanel.add(listScroll, CARD_LIST);
        resultsCardPanel.add(emptyResultsLabel, CARD_EMPTY);
        resultsCards.show(resultsCardPanel, CARD_EMPTY);

        panel.add(header, BorderLayout.NORTH);
        panel.add(resultsCardPanel, BorderLayout.CENTER);
        return panel;
    }

    private JPanel buildViewerPanel() {
        JPanel panel = new JPanel(new BorderLayout(0, 8));
        panel.setBackground(Theme.PANEL_BG);
        Theme.bindFocusBorder(viewerPane, panel, 10, 10);

        JPanel header = new JPanel(new BorderLayout(8, 0));
        header.setOpaque(false);
        header.setBorder(BorderFactory.createMatteBorder(0, 0, 1, 0, Theme.DIM));

        viewerTitleLabel.setFont(Theme.HEADING_FONT);
        viewerTitleLabel.setForeground(Theme.ACCENT);

        matchCountLabel.setFont(Theme.SMALL_FONT);
        matchCountLabel.setForeground(Theme.GREEN);

        header.add(viewerTitleLabel, BorderLayout.WEST);
        header.add(matchCountLabel, BorderLayout.EAST);

        viewerPane.setEditable(false);
        viewerPane.setBackground(Theme.PANEL_BG);
        viewerPane.setForeground(Theme.YELLOW);
        viewerPane.setCaretColor(Theme.ACCENT);
        viewerPane.setSelectionColor(Theme.ACCENT);
        viewerPane.setSelectedTextColor(Theme.BG);
        viewerPane.setFont(Theme.BODY_FONT);
        viewerPane.setBorder(BorderFactory.createEmptyBorder(6, 6, 6, 6));

        JScrollPane viewerScroll = new JScrollPane(viewerPane);
        Theme.styleScrollPane(viewerScroll, null);
        viewerScroll.setBorder(BorderFactory.createEmptyBorder());

        panel.add(header, BorderLayout.NORTH);
        panel.add(viewerScroll, BorderLayout.CENTER);
        return panel;
    }

    private JPanel buildStatusBar() {
        JPanel statusBar = new JPanel(new BorderLayout(16, 0));
        statusBar.setBackground(Theme.PANEL_BG);
        statusBar.setBorder(Theme.panelBorder(false, 12, 8));

        docsCountLabel.setFont(Theme.SMALL_FONT);
        docsCountLabel.setForeground(Theme.GREEN);
        docsCountLabel.setText("DOCS LOADED: " + getAllDocuments().size());

        resultsCountLabel.setFont(Theme.SMALL_FONT);
        resultsCountLabel.setForeground(Theme.YELLOW);

        statusActionLabel.setFont(Theme.SMALL_FONT);
        statusActionLabel.setForeground(Theme.ACCENT);

        JPanel leftGroup = new JPanel(new FlowLayout(FlowLayout.LEFT, 18, 0));
        leftGroup.setOpaque(false);
        leftGroup.add(docsCountLabel);
        leftGroup.add(resultsCountLabel);

        statusBar.add(leftGroup, BorderLayout.WEST);
        statusBar.add(statusActionLabel, BorderLayout.EAST);
        return statusBar;
    }

    private void setupAutocomplete() {
        suggestionPopup.setLayout(new BorderLayout());
        suggestionPopup.setFocusable(false);
        suggestionPopup.setBackground(Theme.PANEL_BG);
        suggestionPopup.setBorder(Theme.panelBorder(true, 0, 0));
        suggestionPopup.setOpaque(true);

        suggestionList.setFocusable(false);
        suggestionList.setBackground(Theme.PANEL_BG);
        suggestionList.setForeground(Theme.YELLOW);
        suggestionList.setFont(Theme.BODY_FONT);
        suggestionList.setSelectionMode(ListSelectionModel.SINGLE_SELECTION);
        suggestionList.setCellRenderer(new SuggestionCellRenderer());

        suggestionPopup.add(suggestionList, BorderLayout.CENTER);

        searchField.getDocument().addDocumentListener(new DocumentListener() {
            @Override
            public void insertUpdate(DocumentEvent e) {
                updateAutocomplete();
            }

            @Override
            public void removeUpdate(DocumentEvent e) {
                updateAutocomplete();
            }

            @Override
            public void changedUpdate(DocumentEvent e) {
                updateAutocomplete();
            }
        });

        suggestionList.addMouseMotionListener(new MouseAdapter() {
            @Override
            public void mouseMoved(MouseEvent e) {
                int idx = suggestionList.locationToIndex(e.getPoint());
                if (idx >= 0) {
                    suggestionList.setSelectedIndex(idx);
                }
            }
        });

        suggestionList.addMouseListener(new MouseAdapter() {
            @Override
            public void mousePressed(MouseEvent e) {
                int idx = suggestionList.locationToIndex(e.getPoint());
                if (idx >= 0) {
                    applySuggestion(suggestionModel.getElementAt(idx));
                }
            }
        });

        searchField.addKeyListener(new KeyAdapter() {
            @Override
            public void keyPressed(KeyEvent e) {
                if (e.getKeyCode() == KeyEvent.VK_ESCAPE) {
                    suggestionPopup.setVisible(false);
                    return;
                }
                if (!suggestionPopup.isVisible() || suggestionModel.isEmpty()) {
                    return;
                }
                if (e.getKeyCode() == KeyEvent.VK_DOWN) {
                    int next = Math.min(suggestionList.getSelectedIndex() + 1, suggestionModel.size() - 1);
                    suggestionList.setSelectedIndex(Math.max(0, next));
                    e.consume();
                } else if (e.getKeyCode() == KeyEvent.VK_UP) {
                    int prev = suggestionList.getSelectedIndex() - 1;
                    if (prev < 0) {
                        suggestionList.clearSelection();
                    } else {
                        suggestionList.setSelectedIndex(prev);
                    }
                    e.consume();
                } else if (e.getKeyCode() == KeyEvent.VK_TAB && suggestionList.getSelectedIndex() >= 0) {
                    applySuggestion(suggestionList.getSelectedValue());
                    e.consume();
                }
            }
        });
    }

    private void updateAutocomplete() {
        if (suppressAutocomplete) {
            return;
        }
        String text = searchField.getText();
        String prefix = extractCurrentToken(text);
        if (prefix.isEmpty()) {
            suggestionPopup.setVisible(false);
            return;
        }

        List<String> matches = getSuggestions(prefix);
        if (matches.isEmpty()) {
            suggestionPopup.setVisible(false);
            return;
        }

        suggestionModel.clear();
        for (int i = 0; i < matches.size() && i < 5; i++) {
            suggestionModel.addElement(matches.get(i));
        }
        suggestionList.clearSelection();

        int popupWidth = Math.max(200, searchField.getWidth());
        int rowHeight = 30;
        int popupHeight = suggestionModel.size() * rowHeight + 4;
        suggestionList.setFixedCellWidth(popupWidth - 4);
        suggestionList.setFixedCellHeight(rowHeight);
        suggestionPopup.setPopupSize(popupWidth, popupHeight);
        suggestionPopup.show(searchField, 0, searchField.getHeight());
    }

    private void applySuggestion(String word) {
        if (word == null) {
            return;
        }
        suppressAutocomplete = true;
        try {
            String raw = searchField.getText();
            int lastSpace = raw.lastIndexOf(' ');
            String updated = (lastSpace >= 0) ? raw.substring(0, lastSpace + 1) + word : word;
            searchField.setText(updated);
            searchField.setCaretPosition(updated.length());
        } finally {
            suppressAutocomplete = false;
        }
        suggestionPopup.setVisible(false);
        searchField.requestFocusInWindow();
    }

    private String extractCurrentToken(String text) {
        if (text == null || text.isEmpty() || Character.isWhitespace(text.charAt(text.length() - 1))) {
            return "";
        }
        int lastSpace = text.lastIndexOf(' ');
        String token = (lastSpace >= 0) ? text.substring(lastSpace + 1) : text;
        return token.trim().toLowerCase(Locale.ROOT);
    }

    private void wireEvents() {
        searchField.addActionListener(e -> {
            if (suggestionPopup.isVisible() && suggestionList.getSelectedIndex() >= 0) {
                applySuggestion(suggestionList.getSelectedValue());
                return;
            }
            triggerSearchFromInput();
        });
        searchButton.addActionListener(e -> triggerSearchFromInput());

        backButton.addActionListener(e -> {
            suggestionPopup.setVisible(false);
            String query = historyBack();
            if (query != null) {
                setSearchFieldText(query);
                enqueueSearch(query, false, "Back -> ");
            }
            refreshHistoryButtons();
        });

        forwardButton.addActionListener(e -> {
            suggestionPopup.setVisible(false);
            String query = historyForward();
            if (query != null) {
                setSearchFieldText(query);
                enqueueSearch(query, false, "Forward -> ");
            }
            refreshHistoryButtons();
        });

        undoButton.addActionListener(e -> {
            suggestionPopup.setVisible(false);
            String restored = historyUndo();
            if (restored != null) {
                setSearchFieldText(restored);
                enqueueSearch(restored, false, "Undo -> ");
            } else {
                setSearchFieldText("");
                activeQuery = "";
                resultsModel.clear();
                emptyResultsLabel.setText("Search undone. History is empty.");
                resultsCards.show(resultsCardPanel, CARD_EMPTY);
                clearViewer();
                updateStatusBar(0, "Undo (history cleared)");
            }
            refreshHistoryButtons();
        });

        resultsList.addListSelectionListener(e -> {
            if (e.getValueIsAdjusting()) {
                return;
            }
            ResultRow selected = resultsList.getSelectedValue();
            if (selected != null) {
                Document doc = getDocumentById(selected.docId);
                showDocumentInViewer(doc, activeQuery);
            }
        });
    }

    private void triggerSearchFromInput() {
        suggestionPopup.setVisible(false);
        String query = searchField.getText().trim();
        if (query.isEmpty()) {
            updateStatusBar(resultsModel.size(), "Enter a query first");
            return;
        }
        enqueueSearch(query, true, "Searched ");
    }

    private void setSearchFieldText(String text) {
        suppressAutocomplete = true;
        try {
            searchField.setText(text);
            searchField.setCaretPosition(text.length());
        } finally {
            suppressAutocomplete = false;
        }
    }

    private void enqueueSearch(String query, boolean pushToHistory, String actionPrefix) {
        enqueueQuery(query);
        pendingTaskMeta.addLast(new SearchTaskMeta(pushToHistory, actionPrefix));
        processNextQuery();
    }

    private void processNextQuery() {
        if (workerRunning || isQueueEmpty()) {
            return;
        }
        final String query = dequeueQuery();
        final SearchTaskMeta meta = pendingTaskMeta.pollFirst();
        if (query == null || meta == null) {
            return;
        }

        workerRunning = true;
        updateStatusBar(resultsModel.size(), "Searching \"" + query + "\"...");

        SwingWorker<List<Result>, Void> worker = new SwingWorker<>() {
            @Override
            protected List<Result> doInBackground() {
                return runEngineSearch(query);
            }

            @Override
            protected void done() {
                try {
                    List<Result> results = get();
                    if (meta.pushToHistory) {
                        historyPush(query);
                    }
                    displaySearchResults(query, results, meta.actionPrefix + "\"" + query + "\"");
                } catch (Exception ex) {
                    updateStatusBar(0, "Search error: " + ex.getMessage());
                } finally {
                    workerRunning = false;
                    refreshHistoryButtons();
                    processNextQuery();
                }
            }
        };
        worker.execute();
    }

    private void displaySearchResults(String query, List<Result> results, String actionText) {
        activeQuery = query;
        resultsModel.clear();

        if (results == null || results.isEmpty()) {
            emptyResultsLabel.setText("No results found for \"" + query + "\".");
            resultsCards.show(resultsCardPanel, CARD_EMPTY);
            clearViewer();
            updateStatusBar(0, actionText);
            return;
        }

        for (int i = 0; i < results.size(); i++) {
            Result r = results.get(i);
            Document doc = getDocumentById(r.getDocId());
            String title = (doc != null) ? getDocTitle(doc) : ("Document #" + r.getDocId());
            resultsModel.addElement(new ResultRow(i + 1, r.getDocId(), title, r.getScore()));
        }

        resultsCards.show(resultsCardPanel, CARD_LIST);
        resultsList.setSelectedIndex(0);
        updateStatusBar(results.size(), actionText);
    }

    private void showDocumentInViewer(Document doc, String query) {
        if (doc == null) {
            clearViewer();
            return;
        }
        String title = getDocTitle(doc);
        String content = getDocContent(doc);

        viewerTitleLabel.setText("DOCUMENT [" + getDocId(doc) + "] " + title);
        viewerPane.setText(content);

        StyledDocument styledDoc = viewerPane.getStyledDocument();
        SimpleAttributeSet normal = new SimpleAttributeSet();
        StyleConstants.setForeground(normal, Theme.YELLOW);
        StyleConstants.setBackground(normal, Theme.PANEL_BG);
        StyleConstants.setFontFamily(normal, Theme.BODY_FONT.getFamily());
        StyleConstants.setFontSize(normal, Theme.BODY_FONT.getSize());
        styledDoc.setCharacterAttributes(0, styledDoc.getLength(), normal, true);

        SimpleAttributeSet highlight = new SimpleAttributeSet();
        StyleConstants.setForeground(highlight, Theme.BG);
        StyleConstants.setBackground(highlight, Theme.ACCENT);
        StyleConstants.setBold(highlight, true);

        int matchCount = 0;
        int firstMatchOffset = -1;

        String renderedText;
        try {
            renderedText = styledDoc.getText(0, styledDoc.getLength());
        } catch (BadLocationException e) {
            renderedText = "";
        }

        if (!renderedText.isEmpty() && query != null && !query.isBlank()) {
            // Scan the StyledDocument text directly so Windows \r\n line endings never shift highlight offsets.
            String lowerContent = renderedText.toLowerCase(Locale.ROOT);
            String[] words = query.trim().toLowerCase(Locale.ROOT).split("\\s+");

            for (String word : words) {
                if (word.isEmpty()) {
                    continue;
                }
                int from = 0;
                while ((from = lowerContent.indexOf(word, from)) >= 0) {
                    styledDoc.setCharacterAttributes(from, word.length(), highlight, false);
                    if (firstMatchOffset < 0 || from < firstMatchOffset) {
                        firstMatchOffset = from;
                    }
                    matchCount++;
                    from += word.length();
                }
            }
        }

        matchCountLabel.setText(matchCount + (matchCount == 1 ? " match" : " matches"));
        matchCountLabel.setForeground(matchCount > 0 ? Theme.GREEN : Theme.DIM);

        try {
            viewerPane.setCaretPosition(firstMatchOffset >= 0 ? Math.min(firstMatchOffset, styledDoc.getLength()) : 0);
        } catch (IllegalArgumentException ignored) {
            viewerPane.setCaretPosition(0);
        }
    }

    private void clearViewer() {
        viewerTitleLabel.setText("DOCUMENT VIEWER");
        matchCountLabel.setText("0 matches");
        matchCountLabel.setForeground(Theme.DIM);
        viewerPane.setText("");
    }

    private void refreshHistoryButtons() {
        backButton.setEnabled(canGoBack());
        forwardButton.setEnabled(canGoForward());
        undoButton.setEnabled(canUndo());
    }

    private void updateStatusBar(int resultCount, String action) {
        docsCountLabel.setText("DOCS LOADED: " + getAllDocuments().size());
        resultsCountLabel.setText("RESULTS: " + resultCount);
        statusActionLabel.setText("ACTION: " + action);
    }

    private void toggleMaximize() {
        int state = getExtendedState();
        if ((state & JFrame.MAXIMIZED_BOTH) != 0) {
            setExtendedState(state & ~JFrame.MAXIMIZED_BOTH);
        } else {
            setExtendedState(state | JFrame.MAXIMIZED_BOTH);
        }
    }

    private void exitApplication() {
        searchHistory.saveToFile(historyFilePath);
        dispose();
        System.exit(0);
    }

    // -------------------------------------------------------------------------
    // Integration Adapters (rename backend method calls in this single section)
    // -------------------------------------------------------------------------

    private List<Result> runEngineSearch(String query) {
        return searchEngine.search(query);
    }

    private Document getDocumentById(int docId) {
        return documentStore.getById(docId);
    }

    private Collection<Document> getAllDocuments() {
        return documentStore.getAll();
    }

    private int getDocId(Document doc) {
        return doc.getId();
    }

    private String getDocTitle(Document doc) {
        return doc.getTitle();
    }

    private String getDocContent(Document doc) {
        return doc.getContent();
    }

    private void enqueueQuery(String query) {
        queryQueue.enqueue(query);
    }

    private String dequeueQuery() {
        return queryQueue.dequeue();
    }

    private boolean isQueueEmpty() {
        return queryQueue.isEmpty();
    }

    private void historyPush(String query) {
        searchHistory.push(query);
    }

    private String historyBack() {
        return searchHistory.back();
    }

    private String historyForward() {
        return searchHistory.forward();
    }

    private String historyUndo() {
        return searchHistory.undo();
    }

    private boolean canGoBack() {
        return searchHistory.canBack();
    }

    private boolean canGoForward() {
        return searchHistory.canForward();
    }

    private boolean canUndo() {
        return searchHistory.canUndo();
    }

    private List<String> getSuggestions(String prefix) {
        return autocompleteTrie.startsWith(prefix);
    }

    // -------------------------------------------------------------------------
    // Supporting value classes & custom renderers
    // -------------------------------------------------------------------------

    private static final class SearchTaskMeta {
        final boolean pushToHistory;
        final String actionPrefix;

        SearchTaskMeta(boolean pushToHistory, String actionPrefix) {
            this.pushToHistory = pushToHistory;
            this.actionPrefix = actionPrefix;
        }
    }

    private static final class ResultRow {
        final int rank;
        final int docId;
        final String title;
        final double score;

        ResultRow(int rank, int docId, String title, double score) {
            this.rank = rank;
            this.docId = docId;
            this.title = title;
            this.score = score;
        }
    }

    private static final class ResultCellRenderer extends JPanel implements ListCellRenderer<ResultRow> {
        private final JLabel titleLabel = new JLabel();
        private final JLabel scoreLabel = new JLabel();

        ResultCellRenderer() {
            setLayout(new BorderLayout(8, 2));
            setOpaque(true);
            titleLabel.setFont(Theme.BODY_BOLD_FONT);
            scoreLabel.setFont(Theme.SMALL_FONT);
            add(titleLabel, BorderLayout.CENTER);
            add(scoreLabel, BorderLayout.EAST);
        }

        @Override
        public Component getListCellRendererComponent(
                JList<? extends ResultRow> list,
                ResultRow value,
                int index,
                boolean isSelected,
                boolean cellHasFocus
        ) {
            titleLabel.setText("#" + value.rank + "  " + value.title);
            String matchText = (value.score == Math.floor(value.score))
                    ? String.valueOf((long) value.score)
                    : String.format(Locale.ROOT, "%.2f", value.score);
            scoreLabel.setText("MATCHES: " + matchText);

            if (isSelected) {
                setBackground(Theme.ACCENT);
                titleLabel.setForeground(Theme.BG);
                scoreLabel.setForeground(Theme.BG);
            } else {
                setBackground(Theme.PANEL_BG);
                titleLabel.setForeground(Theme.YELLOW);
                scoreLabel.setForeground(Theme.GREEN);
            }

            setBorder(BorderFactory.createCompoundBorder(
                    BorderFactory.createMatteBorder(0, 0, 1, 0, cellHasFocus ? Theme.ACCENT : Theme.BG),
                    BorderFactory.createEmptyBorder(9, 10, 9, 10)
            ));
            return this;
        }
    }

    private static final class SuggestionCellRenderer extends JLabel implements ListCellRenderer<String> {
        SuggestionCellRenderer() {
            setOpaque(true);
            setHorizontalAlignment(SwingConstants.LEFT);
            setFont(Theme.BODY_FONT);
            setBorder(BorderFactory.createEmptyBorder(5, 10, 5, 10));
        }

        @Override
        public Component getListCellRendererComponent(
                JList<? extends String> list,
                String value,
                int index,
                boolean isSelected,
                boolean cellHasFocus
        ) {
            setText(value);
            if (isSelected) {
                setBackground(Theme.ACCENT);
                setForeground(Theme.BG);
                setFont(Theme.BODY_BOLD_FONT);
            } else {
                setBackground(Theme.PANEL_BG);
                setForeground(Theme.YELLOW);
                setFont(Theme.BODY_FONT);
            }
            return this;
        }
    }
}
