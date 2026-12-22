package vn.edu.hust.projectmanagement.core.uc02formation;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.List;
import java.util.Map;
import org.junit.jupiter.api.Test;

class LLMAdapterTest {

  @Test
  void parsesGeminiJsonArrayResponse() {
    String geminiPayload =
        """
        {
          "candidates": [
            {
              "content": {
                "parts": [
                  {
                    "text": "[\\"Nên ghép SV1 với SV2 để cân bằng Backend và Frontend.\\", \\"Còn dư 1 sinh viên chờ ghép.\\"]"
                  }
                ]
              }
            }
          ]
        }
        """;
    List<String> parsed = LLMAdapter.parseGeminiResponse(geminiPayload);
    assertEquals(2, parsed.size());
    assertTrue(parsed.getFirst().contains("SV1"));
  }

  @Test
  void parsesFencedJsonAndHandlesInvalidPayload() {
    String fenced =
        """
        {
          "candidates": [
            {
              "content": {
                "parts": [
                  {
                    "text": "```json\\n[\\"Gợi ý cho SV1\\"]\\n```"
                  }
                ]
              }
            }
          ]
        }
        """;
    assertEquals(List.of("Gợi ý cho SV1"), LLMAdapter.parseGeminiResponse(fenced));
    assertTrue(LLMAdapter.parseGeminiResponse("{invalid").isEmpty());
    assertTrue(LLMAdapter.parseGeminiResponse("").isEmpty());
  }

  @Test
  void ruleBasedFallbackProducesActionableSuggestions() {
    List<String> input =
        List.of(
            "ROUND_SIZE=2",
            "SV1 | role=Backend | score=9.2 | skills=[\"Java\"] | topic=Web | group=NHOM_DON_1",
            "SV2 | role=Frontend | score=6.5 | skills=[\"React\"] | topic=Web | group=CA_NHAN",
            "SV3 | role=QA | score=7.8 | skills=[\"Testing\"] | topic=AI | group=CA_NHAN");

    List<String> out = LLMAdapter.fallback(input);
    assertFalse(out.isEmpty());
    assertTrue(out.stream().anyMatch(s -> s.contains("danh sách chờ")));
    assertTrue(out.stream().anyMatch(s -> s.contains("SV1") && s.contains("SV2")));
    assertTrue(out.stream().anyMatch(s -> s.contains("chênh lệch")));
  }

  @Test
  void replaceAliasesRespectsWordBoundaries() {
    Map<String, String> aliases =
        Map.of(
            "SV1", "Nguyễn Văn An",
            "SV10", "Phạm Quốc Huy");
    List<String> out =
        TeamPlanningService.replaceAliases(
            List.of("Ghép SV1 cùng SV10 để hỗ trợ Backend."), aliases);
    assertEquals(List.of("Ghép Nguyễn Văn An cùng Phạm Quốc Huy để hỗ trợ Backend."), out);
  }
}
