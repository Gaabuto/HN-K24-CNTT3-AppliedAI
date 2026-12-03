package vn.rikkei.jobmatch.ai;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Comparator;
import java.util.HashMap;
import java.util.Set;
import java.util.function.Function;
import java.util.stream.Collectors;
import org.springframework.stereotype.Service;
import vn.rikkei.jobmatch.job.Job;
import vn.rikkei.jobmatch.job.JobRepository;

@Service
public class AiMatchService {

    private final LlmClient llmClient;
    private final JobRepository jobRepository;
    private final ObjectMapper objectMapper;
    private final LlmProperties properties;

    public AiMatchService(LlmClient llmClient, JobRepository jobRepository, ObjectMapper objectMapper,
                          LlmProperties properties) {
        this.llmClient = llmClient;
        this.jobRepository = jobRepository;
        this.objectMapper = objectMapper;
        this.properties = properties;
    }

    public AiMatchResponse match(AiMatchRequest request) {
        List<Job> openJobs = jobRepository.findByStatusOrderByIdAsc("OPEN");
        StringBuilder jobs = new StringBuilder();
        jobs.append("Danh sách tin tuyển dụng OPEN:\n");
        for (Job job : openJobs) {
            jobs.append(job.getId()).append("|").append(job.getTitle()).append("|")
                    .append(job.getCompany()).append("|").append(job.getLevel()).append("|")
                    .append(job.getSkills()).append("\n");
        }

        String system = "Bạn là trợ lý ghép CV với tin tuyển dụng. "
                + "Chỉ xét các tin OPEN trong danh sách được cung cấp và không xét tin CLOSED. "
                + "Trả về đúng JSON object theo format: "
                + "{\"skills\":[],\"level\":\"\",\"matches\":[{\"jobId\":0,\"score\":0,\"reason\":\"\"}]}. "
                + "skills là kỹ năng rút ra từ CV, level là cấp độ phù hợp, "
                + "matches chứa tối đa các tin khớp nhất và reason giải thích ngắn gọn.";
        String user = "CV:\n" + request.cv().trim() + "\n\n"
                + jobs + "\nSố kết quả tối đa: " + request.effectiveLimit();
        JsonNode content;
        try {
            content = parseObject(llmClient.complete(system, user));
        } catch (AiBadOutputException ex) {
            try {
                content = parseObject(llmClient.complete(system, user));
            } catch (AiBadOutputException retryEx) {
                throw new AiBadOutputException("LLM không trả về JSON hợp lệ");
            }
        }

        List<String> skills = sanitizeSkills(content.path("skills"));
        String level = sanitizeLevel(content.path("level"));
        Map<Long, Job> openById = openJobs.stream()
                .collect(Collectors.toMap(Job::getId, Function.identity()));
        Set<Long> seen = new LinkedHashSet<>();
        List<AiMatchResponse.MatchResponse> matches = new ArrayList<>();
        if (content.path("matches").isArray()) {
            for (JsonNode match : content.path("matches")) {
                JsonNode jobIdNode = match.path("jobId");
                if (!jobIdNode.canConvertToLong()) {
                    continue;
                }
                Long jobId = jobIdNode.longValue();
                Job job = openById.get(jobId);
                if (job == null || !seen.add(jobId)) {
                    continue;
                }
                int score = clampScore(match.path("score"));
                String reason = match.path("reason").isTextual() ? match.path("reason").asText().trim() : "";
                matches.add(new AiMatchResponse.MatchResponse(jobId, job.getTitle(), job.getCompany(), score, reason));
            }
        }
        matches.sort(Comparator.comparingInt(AiMatchResponse.MatchResponse::score).reversed()
                .thenComparing(AiMatchResponse.MatchResponse::jobId));
        if (matches.size() > request.effectiveLimit()) {
            matches = new ArrayList<>(matches.subList(0, request.effectiveLimit()));
        }
        return new AiMatchResponse(properties.getModel(), skills, level, matches);
    }

    private JsonNode parseObject(String content) {
        if (content == null) {
            throw new AiBadOutputException("LLM trả về dữ liệu rỗng");
        }
        String extracted = extractJsonObject(content);
        if (extracted == null) {
            throw new AiBadOutputException("LLM không trả về JSON object");
        }
        try {
            JsonNode node = objectMapper.readTree(extracted);
            if (!node.isObject()) {
                throw new AiBadOutputException("LLM không trả về JSON object");
            }
            return node;
        } catch (JsonProcessingException ex) {
            throw new AiBadOutputException("LLM không trả về JSON hợp lệ");
        }
    }

    private String extractJsonObject(String content) {
        int start = content.indexOf('{');
        if (start < 0) {
            return null;
        }
        int depth = 0;
        boolean inString = false;
        boolean escaped = false;
        for (int i = start; i < content.length(); i++) {
            char c = content.charAt(i);
            if (inString) {
                if (escaped) {
                    escaped = false;
                } else if (c == '\\') {
                    escaped = true;
                } else if (c == '"') {
                    inString = false;
                }
            } else if (c == '"') {
                inString = true;
            } else if (c == '{') {
                depth++;
            } else if (c == '}') {
                depth--;
                if (depth == 0) {
                    return content.substring(start, i + 1);
                }
            }
        }
        return null;
    }

    private List<String> sanitizeSkills(JsonNode node) {
        if (!node.isArray()) {
            return List.of();
        }
        List<String> result = new ArrayList<>();
        Map<String, Boolean> seen = new HashMap<>();
        for (JsonNode skill : node) {
            if (!skill.isTextual()) {
                continue;
            }
            String value = skill.asText().trim();
            if (value.isEmpty()) {
                continue;
            }
            String key = value.toLowerCase(Locale.ROOT);
            if (seen.putIfAbsent(key, Boolean.TRUE) == null) {
                result.add(value);
                if (result.size() == 20) {
                    break;
                }
            }
        }
        return result;
    }

    private String sanitizeLevel(JsonNode node) {
        if (!node.isTextual()) {
            return null;
        }
        String level = node.asText().trim().toUpperCase(Locale.ROOT);
        return Set.of("INTERN", "FRESHER", "JUNIOR", "MIDDLE").contains(level) ? level : null;
    }

    private int clampScore(JsonNode node) {
        if (!node.isNumber()) {
            return 0;
        }
        long rounded = Math.round(node.doubleValue());
        return (int) Math.max(0, Math.min(100, rounded));
    }
}
