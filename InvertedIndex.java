// Eyad
import java.util.ArrayList;
import java.util.Collections;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;

public class InvertedIndex {
    private final Map<String, List<Posting>> index = new HashMap<>();

    public void build(List<Document> docs) {
        index.clear();
        for (Document d : docs) {
            Map<String, Integer> counts = new HashMap<>();
            for (String w : Tokenizer.tokenize(d.getContent())) {
                counts.merge(w, 1, Integer::sum);
            }

            for (Map.Entry<String, Integer> e : counts.entrySet()) {
                index.computeIfAbsent(e.getKey(), k -> new ArrayList<>())
                     .add(new Posting(d.getId(), e.getValue()));
            }
        }
    }

    public List<Posting> get(String word) {
        return index.getOrDefault(word, Collections.emptyList());
    }

    public Set<String> words() {
        return Collections.unmodifiableSet(index.keySet());
    }
}
