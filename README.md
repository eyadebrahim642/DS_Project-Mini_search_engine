<div align="center">

<table align="center">
<tr>
<td align="left">
<pre>
   _____                      __    ______            _
  / ___/___  ____ ___________/ /_  / ____/___  ____ _(_)___  ___
  \__ \/ _ \/ __ `/ ___/ ___/ __ \/ __/ / __ \/ __ `/ / __ \/ _ \
 ___/ /  __/ /_/ / /  / /__/ / / / /___/ / / / /_/ / / / / /  __/
/____/\___/\__,_/_/   \___/_/ /_/_____/_/ /_/\__, /_/_/ /_/\___/
                                            /____/
</pre>
</td>
</tr>
</table>

<p><strong>A retro terminal desktop search engine built from scratch in Java.</strong></p>

<!-- readme-gen:start:badges -->
![Java](https://img.shields.io/badge/Java-Swing_GUI-0d1117?style=flat-square&labelColor=161b22&logo=openjdk&logoColor=f7e376)
![Dependencies](https://img.shields.io/badge/Dependencies-Zero-0d1117?style=flat-square&labelColor=161b22)
![Docs](https://img.shields.io/badge/Sample_Docs-10_.txt_files-0d1117?style=flat-square&labelColor=161b22)
![Course](https://img.shields.io/badge/Course-Data_Structures_(Fall_2026)-0d1117?style=flat-square&labelColor=161b22)
<!-- readme-gen:end:badges -->

</div>

---

> Fast document search doesn't need external libraries or a database server. **MiniSearchEngine** pairs classic data structures — an inverted index, trie, min-heap, queue, and dual-stack history — with a custom retro-terminal Java Swing interface.

![App screenshot](screenshots/app.png)

<p align="center">
  <img src="screenshots/autocomplete.png" alt="Trie autocomplete popup" width="49%" />
  <img src="screenshots/home.png" alt="Initial ready state" width="49%" />
</p>

---

## Features

- **Inverted Index & Ranked Search** — Tokenizes UTF-8 `.txt` documents into a `HashMap<String, List<Posting>>` and sums term frequencies across query words to rank the **top 5** documents with a min-heap (`PriorityQueue`).
- **Live Prefix Autocomplete** — As you type, a `Trie` returns up to **5** lexicographically sorted suggestions for the current word token in a popup under the search bar.
- **FIFO Query Queue** — Search requests are enqueued in an `ArrayDeque`-backed `QueryQueue` and executed sequentially off the Swing EDT via `SwingWorker`.
- **Browser-Style History & Undo** — Dual `ArrayDeque` stacks power `BACK`, `FORWARD`, and `UNDO` navigation, automatically loaded from and saved to `history.txt` on exit.
- **Document Viewer with Highlighting** — Clicking a result opens the document with matched query terms highlighted and total match count displayed.
- **Custom Retro Terminal UI** — Undecorated dark-themed Swing window (`#14110A` / `#1D1910` / `#F7E376` / `#FF7A29` / `#28C840`) with draggable custom title bar, subtle scanline overlay, custom scrollbars, and optional `.ttf` font loading from `fonts/`.

---

## Architecture

<!-- readme-gen:start:architecture -->
```mermaid
flowchart LR
    Docs["📁 docs/*.txt"] --> Store["DocumentStore"]
    Store --> Tok["Tokenizer"]
    Tok --> Index["InvertedIndex"]
    Index --> Trie["Trie"]
    Index --> Engine["SearchEngine (Min-Heap)"]

    GUI["SearchGUI + Theme"] --> Queue["QueryQueue (FIFO)"]
    Queue --> Engine
    GUI --> Trie
    GUI --> History["SearchHistory (Stacks)"]
    History <--> HistFile["📄 history.txt"]
    GUI --> Store
```
<!-- readme-gen:end:architecture -->

### Data Structures Overview

| Class | Structure | Role | Key Detail |
|:------|:----------|:-----|:-----------|
| `InvertedIndex` + `Posting` | `HashMap<String, List<Posting>>` | Word → `(docId, frequency)` lookup | Built from `DocumentStore` on startup |
| `Trie` + `TrieNode` | Character-map prefix tree (`HashMap`) | Live autocomplete | Sorted DFS capped at 5 suggestions |
| `SearchEngine` + `Result` | `PriorityQueue<Result>` (min-heap) | Top-K ranking | Maintains heap size ≤ 5, reversed for display |
| `QueryQueue` | `ArrayDeque<String>` | Sequential query buffer | FIFO enqueue/dequeue with `SwingWorker` |
| `SearchHistory` | Two `ArrayDeque<String>` stacks | `BACK` / `FORWARD` / `UNDO` | Persists `backStack` + `current` to `history.txt` |
| `DocumentStore` + `Document` | `HashMap<Integer, Document>` | In-memory corpus store | Reads UTF-8 `.txt` files sorted by filename |
| `Tokenizer` | Static utility (`Locale.ROOT`) | Text normalization & splitting | Optional `removeStopWords` flag (defaults to `false`) |

---

## Project Structure

<!-- readme-gen:start:tree -->
```
📦 MiniSearchEngine
├── 📂 src/
│   ├── 📄 Main.java          # Entry point
│   ├── 📄 Document.java      # Document model
│   ├── 📄 DocumentStore.java # Corpus loader
│   ├── 📄 Tokenizer.java     # Text tokenizer
│   ├── 📄 Posting.java       # Index posting entry
│   ├── 📄 InvertedIndex.java # Inverted index
│   ├── 📄 Result.java        # Ranked result model
│   ├── 📄 SearchEngine.java  # Ranking engine
│   ├── 📄 QueryQueue.java    # Query FIFO queue
│   ├── 📄 SearchHistory.java # History & undo stacks
│   ├── 📄 TrieNode.java      # Trie node
│   ├── 📄 Trie.java          # Prefix autocomplete
│   ├── 📄 Theme.java         # Retro Swing theme
│   └── 📄 SearchGUI.java     # Main desktop GUI
├── 📂 docs/                  # 10 sample .txt docs
├── 📂 fonts/                 # Optional .ttf fonts
├── 📂 screenshots/           # App UI screenshots
└── 📄 .gitignore             # Ignores out/, *.class, history.txt
```
<!-- readme-gen:end:tree -->

---

## Quick Start

### Prerequisites
- **JDK 11+** (uses `Files.readString`, `Set.of`, `String.isBlank`, and diamond anonymous classes with `SwingWorker`)

### Compile & Run

From the repository root:

```bash
javac -d out src/*.java
java -cp out Main
```

> `src/Main.java` looks for `docs/` and `history.txt` in the current working directory (with a fallback to `MiniSearchEngine/docs` and `MiniSearchEngine/history.txt` if launched from the parent folder). `history.txt` is created/updated automatically when you close the app and is ignored by `.gitignore` along with `out/` and `*.class`.

### Optional Custom Fonts

`src/Theme.java` automatically loads any `.ttf` files placed in `fonts/`:
- Body font: `Share Tech Mono` (falls back to system `Monospaced`)
- Heading/title font: `Orbitron` (falls back to system `SansSerif`)

### Controls & Keyboard Shortcuts

| Input | Action |
|:------|:-------|
| `Enter` | Run search (or accept the highlighted autocomplete suggestion) |
| `↑` / `↓` | Navigate the Trie autocomplete popup |
| `Tab` | Insert the selected autocomplete suggestion |
| `Esc` | Dismiss the autocomplete popup |
| `BACK` / `FORWARD` | Traverse search history stacks |
| `UNDO` | Pop the previous query from history |
| Title bar drag / double-click | Move or maximize/restore the window |
| Red / Yellow / Green dots | Save history & exit / minimize / maximize |

---

## Authors 


- [@eyadebrahim642](https://github.com/eyadebrahim642) — `InvertedIndex`, `Posting`, `Result`, `SearchEngine`, `SearchGUI`, `Theme`, `Main`
- [@ahmedrabea98p-spec](https://github.com/ahmedrabea98p-spec) — `Document`, `DocumentStore`, `Tokenizer`, `Main`
- [@mohamed13007](https://github.com/mohamed13007) — `QueryQueue`, `SearchHistory`, `Trie`, `TrieNode`, `Main` 

---

## Notes & License

This is an academic **Fall 2026 Data Structures** course project. No `LICENSE` file is included in this repository — all rights default to the authors unless a license is added.
