# Payments docs assistant

Ask a question in plain English and get an answer from a set of documents, with the sections
it came from. If the documents don't cover the question, it says so instead of guessing.

Built with Java 21, Spring Boot 4, Spring AI, PostgreSQL with pgvector, and Claude.
The sample documents describe a made-up payments API.

## How it works

```mermaid
flowchart LR
    subgraph Ingest
        D[Markdown file] --> S[Split by heading] --> E1[Embed each section] --> V[(pgvector)]
    end
    subgraph Ask
        Q[Question] --> E2[Embed question] --> T[Top 4 sections above the minimum score]
        V --> T
        T -->|some found| C[Claude answers from those sections]
        T -->|none found| N[Say it is not in the documents]
    end
```

Embeddings are made on your machine with the all-MiniLM-L6-v2 model, so only the question and
the matching sections are sent to Claude.

## Run it

You need Java 21, Docker and a [Claude API key](https://platform.claude.com/).

```bash
docker compose up -d
export ANTHROPIC_API_KEY=your-key
./mvnw spring-boot:run
```

The first start downloads the embedding model (about 90 MB) and its native library.

```bash
curl localhost:8080/api/ask \
  -H 'Content-Type: application/json' \
  -d '{"question": "Can I give a customer back only part of their money?"}'
```

The response has an `answer` with markers like `[1]`, and a `sources` list with the document,
section and similarity score for each number.

Add or replace a document:

```bash
curl -X PUT localhost:8080/api/documents/fraud.md \
  -H 'Content-Type: text/markdown' --data-binary @fraud.md
```

Set `CLAUDE_MODEL` to use a different Claude model. The default is `claude-opus-5-6`.

## Design choices

- **Split by heading, not by length.** Each section covers one topic, so a match is a complete
  answer and the source can be named. A very long section would need a second split.
- **Minimum score.** Sections scoring under 0.35 are dropped. If none are left, Claude is not
  called, which saves money and removes the chance of a made-up answer.
- **Replace on ingest.** Loading a document again deletes its old sections in the same
  transaction, so edits never leave stale text behind.
- **Passages are treated as data.** The system prompt tells Claude not to follow instructions
  found inside a document.

## Tests

```bash
./mvnw verify
```

The tests start PostgreSQL in Docker and use the real embedding model. Ten sample questions check
that search finds the right section. Claude is mocked, so no API key is needed.

## Limits

- There is no login, so run it locally only.
- The ten search questions are a small sanity check, not a full evaluation.
- Only Markdown files are supported.
