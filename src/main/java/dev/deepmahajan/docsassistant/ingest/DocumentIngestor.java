package dev.deepmahajan.docsassistant.ingest;

import java.nio.charset.StandardCharsets;
import java.util.List;
import java.util.Map;
import java.util.UUID;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.ai.document.Document;
import org.springframework.ai.vectorstore.VectorStore;
import org.springframework.ai.vectorstore.filter.FilterExpressionBuilder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/** Splits a Markdown document into sections and stores one embedding per section. */
@Service
public class DocumentIngestor {

    private static final Logger log = LoggerFactory.getLogger(DocumentIngestor.class);

    private final VectorStore vectorStore;

    public DocumentIngestor(VectorStore vectorStore) {
        this.vectorStore = vectorStore;
    }

    /**
     * Replaces everything stored for this source, so ingesting an edited document
     * never leaves old sections behind.
     */
    @Transactional
    public int ingest(String source, String markdown) {
        List<Document> chunks = MarkdownSections.split(markdown).stream()
                .map(section -> toDocument(source, section))
                .toList();

        vectorStore.delete(new FilterExpressionBuilder().eq("source", source).build());
        if (!chunks.isEmpty()) {
            vectorStore.add(chunks);
        }
        log.info("Ingested {} as {} chunks", source, chunks.size());
        return chunks.size();
    }

    private static Document toDocument(String source, MarkdownSections.Section section) {
        // The same source and position always give the same id.
        String id = UUID.nameUUIDFromBytes(
                (source + "#" + section.position()).getBytes(StandardCharsets.UTF_8)).toString();
        // The headings are part of the embedded text, because they often hold the key words.
        String text = section.title() + "\n" + section.heading() + "\n\n" + section.body();
        return new Document(id, text, Map.of("source", source, "section", section.heading()));
    }
}
