package com.coderisk.rag;

import com.coderisk.persistence.RepositoryJdbcStore;
import com.coderisk.rag.springai.SpringAiRagRetriever;
import com.coderisk.repository.RepositoryRecord;
import com.coderisk.vcs.VcsChangedFile;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;

import java.util.List;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;

@SpringBootTest
class SpringAiRagRetrieverTest {

    @DynamicPropertySource
    static void isolateDatabase(DynamicPropertyRegistry registry) {
        registry.add("spring.datasource.url", () -> "jdbc:h2:mem:spring-ai-rag-test;MODE=PostgreSQL;DATABASE_TO_LOWER=TRUE;DB_CLOSE_DELAY=-1");
    }

    @Autowired
    private SpringAiRagRetriever springAiRagRetriever;

    @Autowired
    private RepositoryJdbcStore repositoryJdbcStore;

    private UUID repositoryId;

    @BeforeEach
    void setUp() {
        repositoryId = UUID.randomUUID();
        repositoryJdbcStore.save(new RepositoryRecord(
                repositoryId,
                "github",
                "coderisk",
                "coderisk-demo-shop",
                "https://github.com/coderisk/coderisk-demo-shop",
                "main",
                "active"
        ));
    }

    @Test
    void retrievesRefundEvidenceFromSpringAiVectorStore() {
        var pullRequest = new com.coderisk.pullrequest.PullRequestRecord(
                UUID.randomUUID(),
                repositoryId,
                42,
                "Change refund state transition",
                "Adjust refund state machine",
                "demo-user",
                "main",
                "feature/refund-state",
                "mock-base-payment",
                "mock-head-payment",
                false,
                List.of(
                        new VcsChangedFile(
                                "src/payment/RefundService.java",
                                "modified",
                                120,
                                30,
                                "@@ refund state transition @@"
                        ),
                        new VcsChangedFile(
                                "src/test/java/shop/payment/RefundServiceTest.java",
                                "deleted",
                                0,
                                80,
                                "@@ deleted refund tests @@"
                        )
                )
        );

        List<EvidenceCard> evidence = springAiRagRetriever.retrieveFor(pullRequest);

        assertThat(evidence).isNotEmpty();
        assertThat(evidence)
                .extracting(EvidenceCard::filePath)
                .anyMatch(path -> path.contains("payment-refund.md"))
                .anyMatch(path -> path.contains("RefundService.java"))
                .anyMatch(path -> path.contains("RefundServiceTest.java"));
    }
}
