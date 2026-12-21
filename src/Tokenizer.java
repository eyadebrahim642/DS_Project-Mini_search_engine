// Ahmed
import java.util.ArrayList;
import java.util.Collections;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Set;

public class Tokenizer {
    private static final Set<String> STOP_WORDS = new HashSet<>(
            Set.of("the", "is", "and", "of", "a", "an", "in", "to")
    );

    public static List<String> tokenize(String text) {
        return tokenize(text, false);
    }

    public static List<String> tokenize(String text, boolean removeStopWords) {
        if (text == null || text.isBlank()) {
            return Collections.emptyList();
        }

        String cleaned = text
                .toLowerCase(Locale.ROOT)
                .replaceAll("[^\\p{L}\\p{N}\\s]", " ")
                .trim();

        if (cleaned.isEmpty()) {
            return Collections.emptyList();
        }

        String[] parts = cleaned.split("\\s+");
        List<String> tokens = new ArrayList<>(parts.length);
        for (String part : parts) {
            if (part.isEmpty()) {
                continue;
            }
            if (removeStopWords && STOP_WORDS.contains(part)) {
                continue;
            }
            tokens.add(part);
        }
        return tokens;
    }
}
