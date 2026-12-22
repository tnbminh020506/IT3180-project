package vn.edu.hust.projectmanagement.core.uc02formation;

import static vn.edu.hust.projectmanagement.core.shared.Rules.*;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.regex.Pattern;
import java.util.stream.Collectors;
import org.springframework.context.annotation.Profile;
import org.springframework.http.MediaType;
import org.springframework.stereotype.Component;
import vn.edu.hust.projectmanagement.core.shared.ExternalApi;

@Profile("!demo")
@Component
public class LLMAdapter implements IFitAnalyzer {
  static final String DEFAULT_GEMINI_MODEL = "gemini-2.5-flash";
  private static final Pattern FIELD_PATTERN = Pattern.compile("(\\w+)=([^|]+)");

  record Candidate(
      String alias,
      String role,
      Double score,
      String skills,
      String topic,
      String group,
      String note) {}

  @Override
  public List<String> reviews(List<String> input) {
    if (input == null || input.isEmpty()) return List.of();
    String customUrl = env("TEAMMATCH_FIT_URL");
    if (customUrl != null) {
      List<String> external = callExternalUrl(customUrl, input);
      if (!external.isEmpty()) return external;
    }
    String apiKey = env("GEMINI_API_KEY");
    if (apiKey != null) {
      String model = env("GEMINI_MODEL");
      if (model == null) model = DEFAULT_GEMINI_MODEL;
      List<String> gemini = callGemini(apiKey, model, input);
      if (!gemini.isEmpty()) return gemini;
    }
    return fallback(input);
  }

  private String env(String name) {
    String value = System.getenv(name);
    return value == null || value.isBlank() ? null : value.strip();
  }

  private List<String> callExternalUrl(String url, List<String> input) {
    try {
      List<String> out =
          ExternalApi.client()
              .post()
              .uri(url)
              .body(input)
              .retrieve()
              .body(new org.springframework.core.ParameterizedTypeReference<List<String>>() {});
      return cleanList(out);
    } catch (org.springframework.web.client.RestClientException e) {
      return List.of();
    }
  }

  private List<String> callGemini(String apiKey, String model, List<String> input) {
    String endpoint =
        "https://generativelanguage.googleapis.com/v1beta/models/" + model + ":generateContent";
    String prompt = buildPrompt(input);
    Map<String, Object> body =
        Map.of(
            "contents",
            List.of(Map.of("parts", List.of(Map.of("text", prompt)))),
            "generationConfig",
            Map.of(
                "temperature",
                0.2,
                "responseMimeType",
                "application/json",
                "responseSchema",
                Map.of("type", "ARRAY", "items", Map.of("type", "STRING"))));
    try {
      String raw =
          ExternalApi.client()
              .post()
              .uri(endpoint)
              .header("x-goog-api-key", apiKey)
              .contentType(MediaType.APPLICATION_JSON)
              .body(body)
              .retrieve()
              .body(String.class);
      return parseGeminiResponse(raw);
    } catch (RuntimeException e) {
      return List.of();
    }
  }

  static String buildPrompt(List<String> input) {
    return """
        Bạn là trợ lý phân nhóm đồ án đại học cho quản lý học phần.
        Dưới đây là dữ liệu đã ẩn danh của các sinh viên đăng ký trong đợt phân nhóm:
        %s

        Hãy phân tích và đưa ra 3 đến 5 gợi ý ngắn gọn, cụ thể bằng tiếng Việt để giúp quản lý ghép nhóm hiệu quả:
        - Cân bằng vai trò (Backend, Frontend, QA/Tester, BA, v.v.) và kỹ năng trong từng nhóm.
        - Cân bằng điểm năng lực giữa các nhóm.
        - Ưu tiên giữ nguyên các nhóm đã nộp đơn chung (group khác CA_NHAN) và đề xuất sinh viên cá nhân phù hợp để bổ sung vào nhóm còn thiếu người.
        - Cảnh báo nếu thiếu vai trò chủ chốt hoặc dư sinh viên chờ ghép theo quy mô nhóm.
        - Khi nhắc đến sinh viên, BẮT BUỘC giữ nguyên mã ẩn danh chính xác như trong dữ liệu (ví dụ SV1, SV2), không đổi tên.
        Trả về duy nhất một mảng JSON gồm các chuỗi tiếng Việt.
        """
        .formatted(String.join("\n", input));
  }

  static List<String> parseGeminiResponse(String rawJson) {
    if (rawJson == null || rawJson.isBlank()) return List.of();
    try {
      var root = JSON.readTree(rawJson);
      var textNode = root.path("candidates").path(0).path("content").path("parts").path(0).path("text");
      if (!textNode.isString()) return List.of();
      String text = stripCodeFence(textNode.asString());
      var parsed = JSON.readTree(text);
      if (!parsed.isArray()) return List.of();
      var out = new ArrayList<String>();
      parsed.valueStream().forEach(node -> {
        if (node.isString() && !node.asString().isBlank()) out.add(node.asString().strip());
      });
      return out;
    } catch (RuntimeException e) {
      return List.of();
    }
  }

  private static String stripCodeFence(String text) {
    String trimmed = text.strip();
    if (trimmed.startsWith("```")) {
      int newline = trimmed.indexOf('\n');
      if (newline >= 0) trimmed = trimmed.substring(newline + 1);
      if (trimmed.endsWith("```")) trimmed = trimmed.substring(0, trimmed.length() - 3);
    }
    return trimmed.strip();
  }

  private static List<String> cleanList(List<String> items) {
    if (items == null) return List.of();
    return items.stream().filter(s -> s != null && !s.isBlank()).map(String::strip).toList();
  }

  static List<String> fallback(List<String> input) {
    int size = 0;
    var candidates = new ArrayList<Candidate>();
    var rawRoles = new ArrayList<String>();

    for (String line : input) {
      if (line == null || line.isBlank()) continue;
      String trimmed = line.strip();
      if (trimmed.startsWith("ROUND_SIZE=")) {
        try {
          size = Integer.parseInt(trimmed.substring("ROUND_SIZE=".length()).strip());
        } catch (NumberFormatException ignored) {
        }
        continue;
      }
      if (trimmed.contains("|")) {
        candidates.add(parseCandidate(trimmed));
      } else {
        rawRoles.add(trimmed);
      }
    }

    var notes = new ArrayList<String>();
    if (candidates.isEmpty()) {
      if (rawRoles.isEmpty()) return List.of();
      var counts =
          rawRoles.stream()
              .collect(Collectors.groupingBy(r -> r, LinkedHashMap::new, Collectors.counting()));
      notes.add(
          "Phân bố vai trò hiện có: "
              + counts.entrySet().stream()
                  .map(e -> e.getKey() + " (" + e.getValue() + ")")
                  .collect(Collectors.joining(", "))
              + ".");
      if (counts.size() == 1) {
        notes.add(
            "Tất cả sinh viên đang chọn cùng một vai trò ("
                + rawRoles.getFirst()
                + "); nên cân nhắc điều chỉnh phân công trong từng nhóm.");
      }
      return notes;
    }

    int total = candidates.size();
    if (size >= 2) {
      if (total < size) {
        notes.add(
            "Hiện mới có "
                + total
                + " sinh viên đăng ký, chưa đủ quy mô tối thiểu "
                + size
                + " người/nhóm.");
      } else if (total % size != 0) {
        int waiting = total % size;
        notes.add(
            "Tổng "
                + total
                + " sinh viên với quy mô "
                + size
                + " người/nhóm sẽ còn dư "
                + waiting
                + " sinh viên ở danh sách chờ; có thể điều chỉnh quy mô hoặc chờ thêm đăng ký.");
      } else {
        notes.add(
            "Tổng "
                + total
                + " sinh viên chia vừa đủ "
                + (total / size)
                + " nhóm ("
                + size
                + " người/nhóm).");
      }
    }

    var roleCounts =
        candidates.stream()
            .filter(c -> c.role != null && !c.role.isBlank())
            .collect(Collectors.groupingBy(Candidate::role, LinkedHashMap::new, Collectors.counting()));
    if (!roleCounts.isEmpty()) {
      String summary =
          roleCounts.entrySet().stream()
              .map(e -> e.getKey() + ": " + e.getValue())
              .collect(Collectors.joining(", "));
      notes.add("Phân bố vai trò đăng ký — " + summary + ".");
      if (roleCounts.size() == 1 && total >= 2) {
        notes.add(
            "Các sinh viên đều đăng ký cùng vai trò "
                + roleCounts.keySet().iterator().next()
                + "; quản lý nên trao đổi để đa dạng hóa vai trò khi chốt nhóm.");
      }
    }

    var solo = candidates.stream().filter(c -> "CA_NHAN".equals(c.group)).toList();
    var partialGroups =
        candidates.stream()
            .filter(c -> c.group != null && !"CA_NHAN".equals(c.group))
            .collect(Collectors.groupingBy(Candidate::group, LinkedHashMap::new, Collectors.toList()));
    for (var entry : partialGroups.entrySet()) {
      var members = entry.getValue();
      if (size >= 2 && members.size() < size && !solo.isEmpty()) {
        var existingRoles = members.stream().map(Candidate::role).collect(Collectors.toSet());
        var targetTopic = members.getFirst().topic;
        var best =
            solo.stream()
                .sorted(
                    Comparator.comparingInt(
                            (Candidate c) ->
                                (targetTopic != null && targetTopic.equals(c.topic) ? 0 : 1)
                                    + (existingRoles.contains(c.role) ? 1 : 0))
                        .thenComparing(
                            c -> c.score == null ? 0.0 : -c.score))
                .findFirst();
        if (best.isPresent()) {
          String memberList = members.stream().map(Candidate::alias).collect(Collectors.joining(", "));
          notes.add(
              "Nhóm đã đăng ký ("
                  + memberList
                  + ") còn thiếu "
                  + (size - members.size())
                  + " người; đề xuất bổ sung "
                  + best.get().alias
                  + " ("
                  + best.get().role
                  + ") để bổ sung vai trò.");
        }
      }
    }

    var scored = candidates.stream().filter(c -> c.score != null).sorted(Comparator.comparingDouble(Candidate::score)).toList();
    if (scored.size() >= 2) {
      var lowest = scored.getFirst();
      var highest = scored.getLast();
      if (highest.score - lowest.score >= 1.5) {
        notes.add(
            "Điểm năng lực chênh lệch khá rõ ("
                + highest.alias
                + ": "
                + highest.score
                + " so với "
                + lowest.alias
                + ": "
                + lowest.score
                + "); nên ghép xen kẽ giữa nhóm mạnh và nhóm cần hỗ trợ.");
      }
    }

    if (notes.size() < 2 && solo.size() >= 2) {
      var first = solo.get(0);
      var partner =
          solo.stream()
              .skip(1)
              .filter(c -> !c.role.equals(first.role))
              .findFirst()
              .orElse(solo.get(1));
      notes.add(
          "Có thể ghép cặp "
              + first.alias
              + " ("
              + first.role
              + ") với "
              + partner.alias
              + " ("
              + partner.role
              + ") để bổ sung kỹ năng cho nhau.");
    }

    return notes;
  }

  private static Candidate parseCandidate(String line) {
    String[] parts = line.split("\\|", 2);
    String alias = parts[0].strip();
    String role = "";
    Double score = null;
    String skills = "";
    String topic = "";
    String group = "CA_NHAN";
    String note = "";
    if (parts.length > 1) {
      var matcher = FIELD_PATTERN.matcher(parts[1]);
      while (matcher.find()) {
        String key = matcher.group(1).strip();
        String val = matcher.group(2).strip();
        switch (key) {
          case "role" -> role = val;
          case "score" -> {
            try {
              score = Double.parseDouble(val);
            } catch (NumberFormatException ignored) {
            }
          }
          case "skills" -> skills = val;
          case "topic" -> topic = val;
          case "group" -> group = val;
          case "note" -> note = val;
          default -> {}
        }
      }
    }
    return new Candidate(alias, role, score, skills, topic, group, note);
  }
}
