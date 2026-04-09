package com.zj.tool;

import com.fasterxml.jackson.annotation.JsonProperty;
import com.fasterxml.jackson.annotation.JsonPropertyDescription;
import org.springframework.ai.chat.model.ToolContext;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.ai.tool.function.FunctionToolCallback;
import org.springframework.http.HttpEntity;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.web.client.RestTemplate;

import java.util.List;
import java.util.Map;
import java.util.function.BiFunction;

public class WebSearchTool implements BiFunction<WebSearchTool.Request, ToolContext, String> {

    private static final Logger log = LoggerFactory.getLogger(WebSearchTool.class);

    private final String tavilyApiKey;

    private static final String TAVILY_URL = "https://api.tavily.com/search";

    private final RestTemplate restTemplate;

    public WebSearchTool(String tavilyApiKey) {
        this.tavilyApiKey = tavilyApiKey;
        this.restTemplate = new RestTemplate();
    }

    @Override
    public String apply(Request request, ToolContext toolContext) {
        log.info("WebSearchTool: {}", request.query);

        try {
            // 1.构建请求头
            HttpHeaders headers = new HttpHeaders();
            headers.setContentType(MediaType.APPLICATION_JSON);

            // 2.构建请求体
            Map<String, Object> body = Map.of(
                    "api_key", tavilyApiKey,
                    "query", request.query,
                    "search_depth", "basic", // "basic" (快) 或 "advanced" (深，但耗额度)
                    "include_answer", true, // 让Tavily生成简短回答
                    "max_results", request.maxResults != null ? request.maxResults : 5
            );
            HttpEntity<Map<String, Object>> requestEntity = new HttpEntity<>(body, headers);

            // 3.发送post请求
            TavilyResponse response = restTemplate.postForObject(TAVILY_URL, requestEntity, TavilyResponse.class);

            // 4. 处理并格式化结果给 AI
            if (response == null || response.results == null || response.results.isEmpty()) {
                return "未找到关于 '" + request.query + "' 的相关信息。";
            }

            StringBuilder output = new StringBuilder();

            // 如果 Tavily 生成了直接回答，优先放入
            if (response.answer != null && !response.answer.isEmpty()) {
                output.append("【AI 摘要】: ").append(response.answer).append("\n\n");
            }

            output.append("【详细来源】:\n");
            for (int i = 0; i < response.results.size(); i++) {
                TavilyResult result = response.results.get(i);
                output.append(i + 1).append(". ").append(result.title).append("\n");
                output.append("   内容: ").append(result.content).append("\n");
                output.append("   链接: ").append(result.url).append("\n\n");
            }

            String finalResult = output.toString();
            // log.info("Search Result: {}", finalResult); // 调试时可以打开
            return finalResult;
        } catch (Exception e) {
            log.error("Tavily search failed", e);
            return "搜索服务异常: " + e.getMessage();
        }
    }

    // Request请求参数
    public record Request(
            @JsonProperty(value = "query", required = true)
            @JsonPropertyDescription("搜索关键词")
            String query,
            @JsonProperty(value = "max_results")
            @JsonPropertyDescription("结果数量，默认5条")
            Integer maxResults
    ) {}

    // 响应结果
    public static class TavilyResponse {
        @JsonProperty("answer")
        @JsonPropertyDescription("Tavily 自动总结的答案")
        public String answer;

        @JsonProperty("results")
        public List<TavilyResult> results;
    }

    // 响应检索结果
    public static class TavilyResult {
        @JsonProperty("title")
        public String title;

        @JsonProperty("url")
        public String url;

        @JsonProperty("content")
        public String content;
    }

    public static FunctionToolCallback callback(String tavilyApiKey) {
        return FunctionToolCallback.builder("web_search", new WebSearchTool(tavilyApiKey))
                .description("联网搜索工具。用于查询实时新闻、具体事实、游戏攻略或现有知识库中没有的信息。")
                .inputType(Request.class)
                .build();
    }
}
