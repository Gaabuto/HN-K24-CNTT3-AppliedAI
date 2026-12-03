package vn.rikkei.jobmatch.ai;

import java.util.List;

public record AiMatchResponse(String model, List<String> skills, String level, List<MatchResponse> matches) {

    public record MatchResponse(Long jobId, String title, String company, int score, String reason) {
    }
}
