package com.buildflow.estimate.domain.draft.service;

import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;

class PhotoReadParserTest {

    private final ObjectMapper mapper = new ObjectMapper();

    @Test
    void 설명과_코드블록이_섞여도_품목_객체를_찾는다() {
        String raw = """
                다음은 결과입니다 {참고}
                ```json
                {"title": "역삼동 사무실", "items": [
                  {"itemName": "경량 칸막이", "spec": "65형", "unit": "㎡", "quantity": "24.5", "unitPrice": "45,000원"},
                  {"itemName": "도장", "spec": null, "unit": "식", "quantity": 1, "unitPrice": null}
                ]}
                ```
                """;

        PhotoReadParser.Parsed parsed = PhotoReadParser.parse(raw, mapper).orElseThrow();

        assertThat(parsed.title()).isEqualTo("역삼동 사무실");
        assertThat(parsed.items()).hasSize(2);
        assertThat(parsed.items().get(0).quantity()).isEqualByComparingTo("24.5");
        assertThat(parsed.items().get(0).unitPrice()).isEqualByComparingTo("45000");
        assertThat(parsed.items().get(1).spec()).isNull();
        assertThat(parsed.items().get(1).unitPrice()).isNull();
    }

    @Test
    void 숫자로_읽을_수_없는_값과_문자열_null은_비운다() {
        String raw = "{\"title\": \"null\", \"items\": [{\"itemName\": \"철거\", \"unit\": \"\", \"quantity\": \"약간\"}]}";

        PhotoReadParser.Parsed parsed = PhotoReadParser.parse(raw, mapper).orElseThrow();

        assertThat(parsed.title()).isNull();
        assertThat(parsed.items().get(0).unit()).isNull();
        assertThat(parsed.items().get(0).quantity()).isNull();
    }

    @Test
    void 품목_배열이_없으면_실패() {
        assertThat(PhotoReadParser.parse("죄송합니다, 읽을 수 없습니다.", mapper)).isEmpty();
        assertThat(PhotoReadParser.parse("{\"title\": \"x\"}", mapper)).isEmpty();
        assertThat(PhotoReadParser.parse(null, mapper)).isEmpty();
    }
}
