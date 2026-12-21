// Mohamad
import java.util.ArrayDeque;

public class QueryQueue {
    private ArrayDeque<String> queue = new ArrayDeque<>();

    public void enqueue(String q) {
        queue.addLast(q);
    }

    public String dequeue() {
        return queue.pollFirst();
    }

    public boolean isEmpty() {
        return queue.isEmpty();
    }
}
