package com.interviewassistant.service;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.node.ArrayNode;
import com.fasterxml.jackson.databind.node.ObjectNode;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpEntity;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.stereotype.Service;
import org.springframework.web.client.RestTemplate;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

@Service
public class GeminiService {

    @Value("${gemini.api.key}")
    private String apiKey;

    @Value("${gemini.api.url}")
    private String apiUrl;

    private final RestTemplate restTemplate = new RestTemplate();
    private final ObjectMapper objectMapper = new ObjectMapper();

    private boolean isApiKeyPlaceholder() {
        return apiKey == null || apiKey.trim().isEmpty() || apiKey.startsWith("YOUR_");
    }

    /**
     * Generates a list of interview questions for a given job role.
     */
    public List<String> generateQuestions(String jobRole) {
        if (isApiKeyPlaceholder()) {
            return getMockQuestions(jobRole);
        }

        try {
            String prompt = String.format(
                    "Generate exactly 5 technical/job-specific interview questions for a candidate applying for the role: %s. " +
                    "The questions should test core concepts, problem-solving, and practical scenarios. " +
                    "You MUST output the result in JSON format with a single key \"questions\" mapping to an array of strings. " +
                    "Do not include any other explanation, markdown formatting, or HTML tags outside of the JSON block.",
                    jobRole
            );

            String requestJson = buildGeminiRequestBody(prompt);
            String fullUrl = apiUrl + "?key=" + apiKey;

            HttpHeaders headers = new HttpHeaders();
            headers.setContentType(MediaType.APPLICATION_JSON);
            HttpEntity<String> entity = new HttpEntity<>(requestJson, headers);

            ResponseEntity<String> response = restTemplate.postForEntity(fullUrl, entity, String.class);
            return parseQuestionsFromResponse(response.getBody());

        } catch (Exception e) {
            System.err.println("Error calling Gemini API for question generation: " + e.getMessage());
            // Fall back to mock questions on API error so the user has a functioning app
            return getMockQuestions(jobRole);
        }
    }

    /**
     * Evaluates the answers submitted by the user.
     */
    public String evaluateAnswers(String jobRole, List<Map<String, String>> qnaList) {
        if (isApiKeyPlaceholder()) {
            return getMockEvaluation(jobRole, qnaList);
        }

        try {
            StringBuilder qnaBuilder = new StringBuilder();
            for (int i = 0; i < qnaList.size(); i++) {
                Map<String, String> item = qnaList.get(i);
                qnaBuilder.append(String.format("Q%d: %s\nA%d: %s\n\n", i + 1, item.get("question"), i + 1, item.get("answer")));
            }

            String prompt = String.format(
                    "You are an expert technical interviewer evaluating answers for the role of '%s'.\n" +
                    "Here are the questions and candidate's answers:\n\n%s\n" +
                    "Provide a structured evaluation in JSON format containing the following fields:\n" +
                    "- technicalScore: (integer, 0 to 100 representing technical accuracy)\n" +
                    "- communicationScore: (integer, 0 to 100 representing clarity and tone)\n" +
                    "- strengths: (array of strings)\n" +
                    "- weaknesses: (array of strings)\n" +
                    "- improvementSuggestions: (array of strings)\n" +
                    "- questionFeedbacks: (array of objects, where each object contains:\n" +
                    "    - question: (string)\n" +
                    "    - candidateAnswer: (string)\n" +
                    "    - correctnessScore: (integer, 0 to 10)\n" +
                    "    - feedback: (string)\n" +
                    "  )\n" +
                    "Return ONLY a JSON object matching this schema. Do not include markdown formatting like ```json or anything else. It must be directly parseable.",
                    jobRole, qnaBuilder.toString()
            );

            String requestJson = buildGeminiRequestBody(prompt);
            String fullUrl = apiUrl + "?key=" + apiKey;

            HttpHeaders headers = new HttpHeaders();
            headers.setContentType(MediaType.APPLICATION_JSON);
            HttpEntity<String> entity = new HttpEntity<>(requestJson, headers);

            ResponseEntity<String> response = restTemplate.postForEntity(fullUrl, entity, String.class);
            return extractTextFromResponse(response.getBody());

        } catch (Exception e) {
            System.err.println("Error calling Gemini API for answer evaluation: " + e.getMessage());
            return getMockEvaluation(jobRole, qnaList);
        }
    }

    private String buildGeminiRequestBody(String prompt) throws Exception {
        // Construct the payload structure using Jackson Node
        ObjectNode root = objectMapper.createObjectNode();
        ArrayNode contents = root.putArray("contents");
        ObjectNode content = contents.addObject();
        ArrayNode parts = content.putArray("parts");
        ObjectNode part = parts.addObject();
        part.put("text", prompt);

        // Enforce JSON format using generationConfig
        ObjectNode generationConfig = root.putObject("generationConfig");
        generationConfig.put("responseMimeType", "application/json");

        return objectMapper.writeValueAsString(root);
    }

    private List<String> parseQuestionsFromResponse(String responseBody) {
        List<String> questions = new ArrayList<>();
        try {
            String text = extractTextFromResponse(responseBody);
            JsonNode jsonNode = objectMapper.readTree(text);
            JsonNode questionsNode = jsonNode.path("questions");
            if (questionsNode.isArray()) {
                for (JsonNode q : questionsNode) {
                    questions.add(q.asText());
                }
            }
        } catch (Exception e) {
            System.err.println("Failed to parse questions JSON: " + e.getMessage());
        }
        return questions;
    }

    private String extractTextFromResponse(String responseBody) throws Exception {
        JsonNode rootNode = objectMapper.readTree(responseBody);
        JsonNode candidate = rootNode.path("candidates").get(0);
        JsonNode content = candidate.path("content");
        JsonNode parts = content.path("parts");
        JsonNode part = parts.get(0);
        return part.path("text").asText();
    }

    // ==========================================
    // MOCK DATA FOR DEMO MODE
    // ==========================================

    private List<String> getMockQuestions(String jobRole) {
        List<String> questions = new ArrayList<>();
        switch (jobRole.toLowerCase()) {
            case "python developer":
                questions.add("What are Python list comprehensions and generator expressions, and how do they differ in terms of memory?");
                questions.add("Explain the difference between deep copy and shallow copy in Python with examples.");
                questions.add("How does memory management work in Python? Mention garbage collection and reference counting.");
                questions.add("What are decorators in Python? Write a simple decorator that logs function execution time.");
                questions.add("Explain the concept of GIL (Global Interpreter Lock) in Python and its impact on multi-threading.");
                break;
            case "ai engineer":
                questions.add("What is the difference between supervised, unsupervised, and reinforcement learning?");
                questions.add("Explain how Backpropagation works in neural networks.");
                questions.add("What is overfitting, and what regularization techniques can you use to prevent it?");
                questions.add("Explain the difference between L1 and L2 regularization.");
                questions.add("Describe the architecture of the Transformer model and why self-attention is important.");
                break;
            case "data analyst":
                questions.add("What is the difference between structured and unstructured data?");
                questions.add("Explain the difference between inner join, left join, and outer join in SQL.");
                questions.add("What are the common methods to handle missing values in a dataset during preprocessing?");
                questions.add("Explain the Central Limit Theorem and why it is important in statistics.");
                questions.add("What is the difference between correlation and causation? Provide an example.");
                break;
            case "hr":
                questions.add("Tell me about a time when you faced a conflict in a team and how you resolved it.");
                questions.add("Why do you want to join our organization, and where do you see yourself in five years?");
                questions.add("How do you handle tight deadlines and high-pressure situations?");
                questions.add("Describe a situation where you had to work with someone who had a very different working style.");
                questions.add("What is your greatest professional achievement and what did you learn from it?");
                break;
            case "java developer":
            default:
                questions.add("What are the key differences between ArrayList and LinkedList in Java, and when would you use each?");
                questions.add("Explain the Java Memory Model and the difference between Heap and Stack memory.");
                questions.add("What is the difference between fail-fast and fail-safe iterators in Java? Provide examples.");
                questions.add("Explain the concepts of Method Overloading and Method Overriding with rules.");
                questions.add("How does Spring Boot's dependency injection work, and what is the difference between constructor and setter injection?");
                break;
        }
        return questions;
    }

    private String getMockEvaluation(String jobRole, List<Map<String, String>> qnaList) {
        try {
            ObjectNode root = objectMapper.createObjectNode();
            
            // Calculate a dummy score based on answer lengths just to make it dynamic
            int scoreBase = 70;
            for (Map<String, String> item : qnaList) {
                String ans = item.getOrDefault("answer", "");
                if (ans.length() > 100) scoreBase += 4;
                else if (ans.length() > 30) scoreBase += 2;
                else scoreBase -= 3;
            }
            scoreBase = Math.max(40, Math.min(95, scoreBase));

            root.put("technicalScore", scoreBase);
            root.put("communicationScore", scoreBase + 3);

            ArrayNode strengths = root.putArray("strengths");
            strengths.add("Demonstrated a clear grasp of basic architectural definitions.");
            strengths.add("Communicated concepts in a structured and easy-to-follow format.");
            strengths.add("Used standard developer terminology appropriately.");

            ArrayNode weaknesses = root.putArray("weaknesses");
            weaknesses.add("Lacked depth in describing complex concurrency issues or performance tradeoffs.");
            weaknesses.add("Could have provided concrete code snippets or code structure descriptions in the explanations.");

            ArrayNode suggestions = root.putArray("improvementSuggestions");
            suggestions.add("Review implementation details of critical framework classes (e.g., Spring proxies, garbage collectors).");
            suggestions.add("Practice framing explanations using the STAR method (Situation, Task, Action, Result) for behavioral questions, and DDL/DML code structure for technical ones.");

            ArrayNode feedbacks = root.putArray("questionFeedbacks");
            for (int i = 0; i < qnaList.size(); i++) {
                Map<String, String> qna = qnaList.get(i);
                ObjectNode node = feedbacks.addObject();
                node.put("question", qna.get("question"));
                node.put("candidateAnswer", qna.get("answer"));
                
                int len = qna.getOrDefault("answer", "").length();
                int qScore = len > 100 ? 9 : (len > 40 ? 7 : (len > 10 ? 5 : 2));
                node.put("correctnessScore", qScore);
                
                if (qScore >= 8) {
                    node.put("feedback", "Excellent answer! You covered the core concepts and gave concrete examples.");
                } else if (qScore >= 5) {
                    node.put("feedback", "Good explanation, but you missed some technical nuances. Elaborate on internal implementations.");
                } else {
                    node.put("feedback", "The answer is too brief. Try to explain what, why, and how with examples.");
                }
            }

            return objectMapper.writeValueAsString(root);
        } catch (Exception e) {
            return "{}";
        }
    }
}
