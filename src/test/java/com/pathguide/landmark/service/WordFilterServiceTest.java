package com.pathguide.landmark.service;

import static org.assertj.core.api.Assertions.assertThat;

import java.util.Set;
import org.junit.jupiter.api.Test;

class WordFilterServiceTest {

    @Test
    void rejectsReservedAndExactWords() {
        WordFilterService service = new WordFilterService(new WordFilterSettings(
            true,
            Set.of("spawn"),
            Set.of("bad"),
            Set.of("admin"),
            false
        ));

        assertThat(service.evaluate("spawn").status()).isEqualTo(NameFilterStatus.EXACT_BLOCKED);
        assertThat(service.evaluate("admin").status()).isEqualTo(NameFilterStatus.RESERVED);
    }

    @Test
    void rejectsContainedBlockedWords() {
        WordFilterService service = new WordFilterService(new WordFilterSettings(
            true,
            Set.of(),
            Set.of("bad"),
            Set.of(),
            false
        ));

        assertThat(service.evaluate("very bad place").status()).isEqualTo(NameFilterStatus.CONTAINS_BLOCKED);
    }

    @Test
    void canStripSymbolsDuringComparison() {
        WordFilterService service = new WordFilterService(new WordFilterSettings(
            true,
            Set.of("spawn"),
            Set.of(),
            Set.of(),
            true
        ));

        assertThat(service.evaluate("s-p_a.wn").status()).isEqualTo(NameFilterStatus.EXACT_BLOCKED);
    }
}
