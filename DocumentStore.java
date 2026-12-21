// Ahmed
import java.io.File;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

public class DocumentStore {
    private final Map<Integer, Document> documents = new HashMap<>();

    public void loadFolder(String path) {
        documents.clear();

        if (path == null || path.isBlank()) {
            return;
        }

        File folder = new File(path);
        File[] files = folder.listFiles((dir, name) -> name.toLowerCase().endsWith(".txt"));

        if (files == null || files.length == 0) {
            return;
        }

        Arrays.sort(files, Comparator.comparing(File::getName));

        int id = 0;
        for (File file : files) {
            try {
                String text = Files.readString(file.toPath(), StandardCharsets.UTF_8);
                String title = stripTxtExtension(file.getName());
                documents.put(id, new Document(id, title, text));
                id++;
            } catch (IOException e) {
                System.err.println("Failed to read file: " + file.getName() + " (" + e.getMessage() + ")");
            }
        }
    }

    public Document getById(int id) {
        return documents.get(id);
    }

    public List<Document> getAll() {
        return new ArrayList<>(documents.values());
    }

    public int size() {
        return documents.size();
    }

    private String stripTxtExtension(String filename) {
        if (filename.toLowerCase().endsWith(".txt")) {
            return filename.substring(0, filename.length() - 4);
        }
        return filename;
    }
}
