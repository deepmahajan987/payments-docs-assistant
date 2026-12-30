package dev.deepmahajan.docsassistant.ingest;

import java.util.ArrayList;
import java.util.List;

/** Splits Markdown at "## " headings, so each chunk covers one topic. */
final class MarkdownSections {

    record Section(String title, String heading, String body, int position) {
    }

    private MarkdownSections() {
    }

    static List<Section> split(String markdown) {
        List<Section> sections = new ArrayList<>();
        String title = "";
        String heading = "Overview";
        StringBuilder body = new StringBuilder();

        for (String line : markdown.lines().toList()) {
            if (line.startsWith("# ")) {
                title = line.substring(2).strip();
            } else if (line.startsWith("## ")) {
                addSection(sections, title, heading, body);
                heading = line.substring(3).strip();
                body.setLength(0);
            } else {
                body.append(line).append('\n');
            }
        }
        addSection(sections, title, heading, body);
        return sections;
    }

    private static void addSection(List<Section> sections, String title, String heading, StringBuilder body) {
        String text = body.toString().strip();
        if (!text.isEmpty()) {
            sections.add(new Section(title, heading, text, sections.size()));
        }
    }
}
