package dev.deepmahajan.docsassistant.ask;

import java.util.List;

public record Answer(String answer, List<Source> sources) {

    /** The number matches the [1], [2] markers in the answer text. */
    public record Source(int number, String document, String section, double score) {
    }
}
