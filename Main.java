// Eyad, Ahmed, Mohamad
import javax.swing.SwingUtilities;
import java.io.File;

public class Main {
    public static void main(String[] args) {
        String docsPath = new File("docs").isDirectory() ? "docs"
                : (new File("MiniSearchEngine", "docs").isDirectory() ? "MiniSearchEngine/docs" : "docs");
        String historyPath = docsPath.startsWith("MiniSearchEngine")
                ? "MiniSearchEngine/history.txt"
                : "history.txt";

        DocumentStore store = new DocumentStore();
        store.loadFolder(docsPath);

        InvertedIndex index = new InvertedIndex();
        index.build(store.getAll());
        SearchEngine engine = new SearchEngine(index);

        QueryQueue queue = new QueryQueue();
        SearchHistory history = new SearchHistory();
        history.loadFromFile(historyPath);

        Trie trie = new Trie();
        for (String word : index.words()) {
            trie.insert(word);
        }

        SwingUtilities.invokeLater(() -> {
            SearchGUI gui = new SearchGUI(store, engine, queue, history, trie, historyPath);
            gui.setVisible(true);
        });
    }
}
