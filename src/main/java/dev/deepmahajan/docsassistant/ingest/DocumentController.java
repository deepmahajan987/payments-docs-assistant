package dev.deepmahajan.docsassistant.ingest;

import jakarta.validation.constraints.Pattern;

import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RestController;

@RestController
class DocumentController {

    record IngestResult(String source, int chunks) {
    }

    private final DocumentIngestor ingestor;

    DocumentController(DocumentIngestor ingestor) {
        this.ingestor = ingestor;
    }

    @PutMapping(path = "/api/documents/{name}", consumes = "text/markdown")
    IngestResult put(@PathVariable @Pattern(regexp = "[A-Za-z0-9_-]+\\.md") String name,
            @RequestBody String markdown) {
        return new IngestResult(name, ingestor.ingest(name, markdown));
    }
}
