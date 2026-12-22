// Ahmed
public class Document {
    public final int id;
    public final String title;
    public final String content;

    public Document(int id, String title, String content) {
        this.id = id;
        this.title = title;
        this.content = content;
    }

    public int getId() {
        return id;
    }

    public String getTitle() {
        return title;
    }

    public String getContent() {
        return content;
    }

    @Override
    public String toString() {
        return "Document{id=" + id + ", title='" + title + "', length=" + content.length() + "}";
    }
}
