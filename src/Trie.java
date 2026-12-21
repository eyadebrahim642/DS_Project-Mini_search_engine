// Mohamad
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

public class Trie {
    private TrieNode root = new TrieNode();

    public void insert(String word) {
        TrieNode node = root;

        for (int i = 0; i < word.length(); i++) {
            char c = word.charAt(i);

            if (!node.children.containsKey(c)) {
                node.children.put(c, new TrieNode());
            }
            node = node.children.get(c);
        }

        node.isWord = true;
    }

    public List<String> startsWith(String prefix) {
        List<String> results = new ArrayList<>();
        TrieNode node = root;

        for (int i = 0; i < prefix.length(); i++) {
            char c = prefix.charAt(i);

            if (!node.children.containsKey(c)) {
                return results;
            }
            node = node.children.get(c);
        }
        collect(node, prefix, results);
        return results;
    }

    private void collect(TrieNode node, String path, List<String> results) {
        if (results.size() >= 5) return;
        if (node.isWord) {
            results.add(path);
        }
        List<Character> keys = new ArrayList<>(node.children.keySet());
        Collections.sort(keys);
        for (char c : keys) {
            collect(node.children.get(c), path + c, results);
        }
    }
}
