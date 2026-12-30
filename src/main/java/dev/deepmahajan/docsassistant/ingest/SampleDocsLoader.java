package dev.deepmahajan.docsassistant.ingest;

import java.io.IOException;
import java.nio.charset.StandardCharsets;

import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.core.io.Resource;
import org.springframework.core.io.support.ResourcePatternResolver;
import org.springframework.stereotype.Component;

/** Loads the sample documents in src/main/resources/docs at startup. */
@Component
class SampleDocsLoader implements ApplicationRunner {

    private final DocumentIngestor ingestor;
    private final ResourcePatternResolver resources;

    SampleDocsLoader(DocumentIngestor ingestor, ResourcePatternResolver resources) {
        this.ingestor = ingestor;
        this.resources = resources;
    }

    @Override
    public void run(ApplicationArguments args) throws IOException {
        for (Resource doc : resources.getResources("classpath:docs/*.md")) {
            ingestor.ingest(doc.getFilename(), doc.getContentAsString(StandardCharsets.UTF_8));
        }
    }
}
