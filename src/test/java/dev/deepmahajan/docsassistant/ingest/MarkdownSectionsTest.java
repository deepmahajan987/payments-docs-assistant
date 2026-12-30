package dev.deepmahajan.docsassistant.ingest;

import static org.assertj.core.api.Assertions.assertThat;

import org.junit.jupiter.api.Test;

class MarkdownSectionsTest {

    @Test
    void splitsAtSecondLevelHeadingsAndKeepsTheTitle() {
        var sections = MarkdownSections.split("""
                # Refunds
                Intro text.

                ## Window
                180 days.

                ## Empty

                ## Fees
                None.
                """);

        assertThat(sections).containsExactly(
                new MarkdownSections.Section("Refunds", "Overview", "Intro text.", 0),
                new MarkdownSections.Section("Refunds", "Window", "180 days.", 1),
                new MarkdownSections.Section("Refunds", "Fees", "None.", 2));
    }

    @Test
    void blankDocumentHasNoSections() {
        assertThat(MarkdownSections.split("  \n")).isEmpty();
    }
}
