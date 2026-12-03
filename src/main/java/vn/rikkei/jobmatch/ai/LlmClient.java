package vn.rikkei.jobmatch.ai;

public interface LlmClient {
    String complete(String system, String user);
}
