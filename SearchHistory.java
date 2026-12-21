// Mohamad
import java.io.BufferedReader;
import java.io.BufferedWriter;
import java.io.File;
import java.io.FileReader;
import java.io.FileWriter;
import java.io.IOException;
import java.util.ArrayDeque;
import java.util.Deque;
import java.util.Iterator;

public class SearchHistory {
    private Deque<String> backStack = new ArrayDeque<>();
    private Deque<String> forwardStack = new ArrayDeque<>();
    private String current = null;

    public void push(String q) {
        if (current != null) {
            backStack.push(current);
        }
        current = q;
        forwardStack.clear();
    }

    public String back() {
        if (backStack.isEmpty()) {
            return null;
        }
        forwardStack.push(current);
        current = backStack.pop();
        return current;
    }

    public String forward() {
        if (forwardStack.isEmpty()) {
            return null;
        }
        if (current != null) {
            backStack.push(current);
        }
        current = forwardStack.pop();
        return current;
    }

    public String undo() {
        if (backStack.isEmpty()) {
            current = null;
            return null;
        }
        current = backStack.pop();
        return current;
    }

    public boolean canBack() {
        return !backStack.isEmpty();
    }

    public boolean canForward() {
        return !forwardStack.isEmpty();
    }

    public boolean canUndo() {
        return current != null || !backStack.isEmpty();
    }

    public void saveToFile(String path) {
        try (BufferedWriter bw = new BufferedWriter(new FileWriter(path))) {
            Iterator<String> it = backStack.descendingIterator();
            while (it.hasNext()) {
                bw.write(it.next());
                bw.newLine();
            }
            if (current != null) {
                bw.write(current);
                bw.newLine();
            }
        } catch (IOException e) {
            System.out.println("Error: " + e.getMessage());
        }
    }

    public void loadFromFile(String path) {
        File file = new File(path);
        if (!file.exists()) return;

        try (BufferedReader br = new BufferedReader(new FileReader(path))) {
            String line;
            while ((line = br.readLine()) != null) {
                push(line);
            }
        } catch (IOException e) {
            System.out.println("Error: " + e.getMessage());
        }
    }
}
