package com.flaviohenso.validation.ai.support;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.Test;

class ModelJsonExtractorTest {

    private final ObjectMapper mapper = new ObjectMapper();

    @Test
    void parsesSingleObject() throws Exception {
        String raw =
                """
                {"suggestedCode":"R1","executorKey":"required","params":{"field":"x"},\
                "message":"m","needsClarification":false,"clarificationNotes":null}\
                """;
        var drafts = ModelJsonExtractor.parseDrafts(mapper, raw);
        assertThat(drafts).hasSize(1);
        assertThat(drafts.getFirst().executorKey()).isEqualTo("required");
    }

    @Test
    void parsesArray() throws Exception {
        String raw =
                """
                [{"suggestedCode":"A","executorKey":"required","params":{"field":"fee1"},\
                "message":"m1","needsClarification":false,"clarificationNotes":null},\
                {"suggestedCode":"B","executorKey":"required","params":{"field":"fee2"},\
                "message":"m2","needsClarification":false,"clarificationNotes":null}]\
                """;
        var drafts = ModelJsonExtractor.parseDrafts(mapper, raw);
        assertThat(drafts).hasSize(2);
        assertThat(drafts.getFirst().suggestedCode()).isEqualTo("A");
        assertThat(drafts.get(1).suggestedCode()).isEqualTo("B");
    }

    @Test
    void rejectsEmptyArray() {
        assertThatThrownBy(() -> ModelJsonExtractor.parseDrafts(mapper, "[]"))
                .hasMessageContaining("vazio");
    }
}
