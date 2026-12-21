// Eyad
public class Posting {
    private final int docId;
    private final int frequency;

    public Posting(int docId, int frequency) {
        this.docId = docId;
        this.frequency = frequency;
    }

    public int getDocId() {
        return docId;
    }

    public int getFrequency() {
        return frequency;
    }
}
