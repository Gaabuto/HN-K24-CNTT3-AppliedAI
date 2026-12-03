package vn.rikkei.jobmatch.job;

import java.util.List;

public record JobStatsResponse(List<LevelStatsResponse> byLevel) {
}
