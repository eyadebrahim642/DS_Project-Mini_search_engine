// Eyad
import java.util.*;

public class SearchEngine {
    private final InvertedIndex index;

    public SearchEngine(InvertedIndex index) {
        this.index = index;
    }

    public List<Result> search(String query) {
        Map<Integer, Double> scores = new HashMap<>();
        for (String w : Tokenizer.tokenize(query)) {
            for (Posting p : index.get(w)) {
                scores.merge(p.getDocId(), (double) p.getFrequency(), Double::sum);
            }
        }

        PriorityQueue<Result> heap = new PriorityQueue<>((a, b) -> {
            int c = Double.compare(a.getScore(), b.getScore());
            if (c != 0) return c;
            return Integer.compare(b.getDocId(), a.getDocId());
        });

        for (Map.Entry<Integer, Double> e : scores.entrySet()) {
            heap.offer(new Result(e.getKey(), e.getValue()));
            if (heap.size() > 5) heap.poll();
        }

        List<Result> out = new ArrayList<>();
        while (!heap.isEmpty()) out.add(heap.poll());
        Collections.reverse(out);
        return out;
    }
}
