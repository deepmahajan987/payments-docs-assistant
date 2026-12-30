package dev.deepmahajan.docsassistant.ask;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.util.List;

import dev.deepmahajan.docsassistant.ingest.DocumentIngestor;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.mockito.ArgumentCaptor;
import org.springframework.ai.chat.messages.AssistantMessage;
import org.springframework.ai.chat.model.ChatModel;
import org.springframework.ai.chat.model.ChatResponse;
import org.springframework.ai.chat.model.Generation;
import org.springframework.ai.chat.prompt.ChatOptions;
import org.springframework.ai.chat.prompt.Prompt;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.testcontainers.service.connection.ServiceConnection;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.http.MediaType;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.request.MockHttpServletRequestBuilder;
import org.testcontainers.junit.jupiter.Container;
import org.testcontainers.junit.jupiter.Testcontainers;
import org.testcontainers.postgresql.PostgreSQLContainer;
import org.testcontainers.utility.DockerImageName;

/** Real PostgreSQL with pgvector and the real embedding model. Only Claude is replaced by a mock. */
@SpringBootTest
@AutoConfigureMockMvc
@Testcontainers
class AskIntegrationTest {

    @Container
    @ServiceConnection
    static final PostgreSQLContainer postgres = new PostgreSQLContainer(
            DockerImageName.parse("pgvector/pgvector:pg17").asCompatibleSubstituteFor("postgres"));

    @Autowired
    MockMvc mvc;
    @Autowired
    AskService askService;
    @Autowired
    DocumentIngestor ingestor;
    @Autowired
    JdbcTemplate jdbc;
    @MockitoBean
    ChatModel chatModel;

    /** Checks search quality: the right section must be among the top 4 results. */
    @ParameterizedTest
    @CsvSource(delimiter = '|', textBlock = """
            Can I give a customer back only some of their money?   | refunds.md    | Partial refunds
            How long until the customer sees their refund?         | refunds.md    | How long a refund takes
            How many days do I have to fight a chargeback?         | disputes.md   | Deadline to respond
            What documents help me win a dispute?                  | disputes.md   | Evidence to send
            When will money arrive in my bank account?             | payouts.md    | Payout schedule
            Why did my payout fail?                                | payouts.md    | Failed payouts
            How do I check a webhook really came from you?         | webhooks.md   | Verifying signatures
            I received the same webhook twice, what should I do?   | webhooks.md   | Duplicate events
            How do I avoid charging someone twice after a timeout? | api-errors.md | Idempotency keys
            What does HTTP 429 mean?                               | api-errors.md | Rate limits
            """)
    void findsTheRightSection(String question, String document, String section) {
        assertThat(askService.search(question))
                .anySatisfy(match -> {
                    assertThat(match.getMetadata()).containsEntry("source", document);
                    assertThat(match.getMetadata()).containsEntry("section", section);
                });
    }

    @Test
    void answersFromTheDocumentsAndListsSources() throws Exception {
        claudeReplies("Within 180 days [1].");

        mvc.perform(ask("How long after a payment can I refund it?"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.answer").value("Within 180 days [1]."))
                .andExpect(jsonPath("$.sources[0].number").value(1))
                .andExpect(jsonPath("$.sources[0].document").value("refunds.md"));

        var prompt = ArgumentCaptor.forClass(Prompt.class);
        verify(chatModel).call(prompt.capture());
        assertThat(prompt.getValue().getContents()).contains("within 180 days of the original charge");
    }

    @Test
    void doesNotCallClaudeWhenNothingMatches() throws Exception {
        mvc.perform(ask("What is the best pizza topping?"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.answer").value(AskService.NOT_FOUND))
                .andExpect(jsonPath("$.sources").isEmpty());

        verify(chatModel, never()).call(any(Prompt.class));
    }

    @Test
    void listsNoSourcesWhenClaudeCannotAnswer() {
        claudeReplies(AskService.NOT_FOUND);

        assertThat(askService.ask("Can I refund a payment in bitcoin?").sources()).isEmpty();
    }

    @Test
    void ingestingADocumentAgainReplacesItsOldSections() {
        ingestor.ingest("test.md", "# T\n## One\nfirst\n## Two\nsecond");
        ingestor.ingest("test.md", "# T\n## One\nchanged {braces}");

        List<String> stored = jdbc.queryForList(
                "select content from vector_store where metadata->>'source' = 'test.md'", String.class);
        assertThat(stored).singleElement().asString().contains("changed {braces}");
        ingestor.ingest("test.md", "");
    }

    @Test
    void rejectsBadInput() throws Exception {
        mvc.perform(ask(" ")).andExpect(status().isBadRequest());
        mvc.perform(put("/api/documents/notes.exe").contentType("text/markdown").content("# x"))
                .andExpect(status().isBadRequest());
    }

    private void claudeReplies(String text) {
        when(chatModel.getOptions()).thenReturn(ChatOptions.builder().build());
        when(chatModel.call(any(Prompt.class)))
                .thenReturn(new ChatResponse(List.of(new Generation(new AssistantMessage(text)))));
    }

    private static MockHttpServletRequestBuilder ask(String question) {
        return post("/api/ask").contentType(MediaType.APPLICATION_JSON)
                .content("{\"question\": \"" + question + "\"}");
    }
}
