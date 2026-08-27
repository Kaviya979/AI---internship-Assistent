package com.interviewassistant.service;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.interviewassistant.dto.SubmitAnswersRequest;
import com.interviewassistant.entity.Interview;
import com.interviewassistant.entity.InterviewQnA;
import com.interviewassistant.entity.User;
import com.interviewassistant.repository.InterviewQnARepository;
import com.interviewassistant.repository.InterviewRepository;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

@Service
public class InterviewService {

    private final InterviewRepository interviewRepository;
    private final InterviewQnARepository interviewQnARepository;
    private final GeminiService geminiService;
    private final ObjectMapper objectMapper = new ObjectMapper();

    @Autowired
    public InterviewService(InterviewRepository interviewRepository,
                            InterviewQnARepository interviewQnARepository,
                            GeminiService geminiService) {
        this.interviewRepository = interviewRepository;
        this.interviewQnARepository = interviewQnARepository;
        this.geminiService = geminiService;
    }

    /**
     * Starts a new interview session by generating questions and saving the session.
     */
    @Transactional
    public Interview startInterview(User user, String jobRole) {
        // 1. Generate questions using Gemini
        List<String> questions = geminiService.generateQuestions(jobRole);
        if (questions == null || questions.isEmpty()) {
            throw new RuntimeException("Could not generate interview questions. Please try again.");
        }

        // 2. Create and save Interview metadata
        Interview interview = new Interview(user, jobRole);
        
        // 3. Create question entities
        for (String qText : questions) {
            InterviewQnA qna = new InterviewQnA(qText);
            interview.addQnA(qna);
        }

        return interviewRepository.save(interview);
    }

    /**
     * Submits candidate answers, invokes Gemini evaluation, parses results, and updates the database.
     */
    @Transactional
    public Interview submitAnswers(Long interviewId, List<SubmitAnswersRequest.AnswerDto> answersDto) {
        // 1. Retrieve the interview
        Interview interview = interviewRepository.findById(interviewId)
                .orElseThrow(() -> new IllegalArgumentException("Interview not found with ID: " + interviewId));

        if (interview.getTechnicalScore() != null) {
            throw new IllegalStateException("This interview has already been submitted and evaluated.");
        }

        // 2. Map qnaId to the corresponding entity and save answers
        Map<Long, String> answerMap = new HashMap<>();
        for (SubmitAnswersRequest.AnswerDto dto : answersDto) {
            answerMap.put(dto.getQnaId(), dto.getAnswer());
        }

        List<Map<String, String>> apiInputList = new ArrayList<>();

        for (InterviewQnA qna : interview.getQuestionsAndAnswers()) {
            String answer = answerMap.getOrDefault(qna.getId(), "");
            qna.setAnswer(answer);
            
            // Build input map for the Gemini API call
            Map<String, String> qnaMap = new HashMap<>();
            qnaMap.put("question", qna.getQuestion());
            qnaMap.put("answer", answer);
            apiInputList.add(qnaMap);
        }

        // 3. Call Gemini to evaluate
        String evaluationJson = geminiService.evaluateAnswers(interview.getJobRole(), apiInputList);

        // 4. Parse evaluation and update interview entities
        try {
            JsonNode rootNode = objectMapper.readTree(evaluationJson);

            interview.setTechnicalScore(rootNode.path("technicalScore").asInt(0));
            interview.setCommunicationScore(rootNode.path("communicationScore").asInt(0));

            // Serialize arrays of strings to database TEXT format
            interview.setStrengths(objectMapper.writeValueAsString(rootNode.path("strengths")));
            interview.setWeaknesses(objectMapper.writeValueAsString(rootNode.path("weaknesses")));
            interview.setImprovementSuggestions(objectMapper.writeValueAsString(rootNode.path("improvementSuggestions")));

            // Parse and set specific question feedbacks
            JsonNode feedbackArray = rootNode.path("questionFeedbacks");
            for (int i = 0; i < interview.getQuestionsAndAnswers().size(); i++) {
                InterviewQnA qna = interview.getQuestionsAndAnswers().get(i);
                
                JsonNode feedbackItem = null;
                if (feedbackArray.isArray() && i < feedbackArray.size()) {
                    feedbackItem = feedbackArray.get(i);
                }

                if (feedbackItem != null) {
                    qna.setCorrectnessScore(feedbackItem.path("correctnessScore").asInt(0));
                    qna.setFeedback(feedbackItem.path("feedback").asText("No feedback provided."));
                } else {
                    qna.setCorrectnessScore(0);
                    qna.setFeedback("No feedback provided.");
                }
            }

        } catch (Exception e) {
            System.err.println("Error parsing Gemini evaluation response: " + e.getMessage());
            // Safe fallback values
            interview.setTechnicalScore(60);
            interview.setCommunicationScore(60);
            interview.setStrengths("[\"Answer submitted.\"]");
            interview.setWeaknesses("[\"Failed to perform automated detailed AI analysis.\"]");
            interview.setImprovementSuggestions("[\"Please review the questions manually.\"]");

            for (InterviewQnA qna : interview.getQuestionsAndAnswers()) {
                qna.setCorrectnessScore(5);
                qna.setFeedback("Answer captured. Detailed AI evaluation was unavailable due to parsing error.");
            }
        }

        return interviewRepository.save(interview);
    }

    public List<Interview> getHistory(User user) {
        return interviewRepository.findByUserOrderByCreatedAtDesc(user);
    }

    public Interview getDetails(Long interviewId, User user) {
        Interview interview = interviewRepository.findById(interviewId)
                .orElseThrow(() -> new IllegalArgumentException("Interview not found"));
        
        // Ensure user can only view their own interviews
        if (!interview.getUser().getId().equals(user.getId())) {
            throw new SecurityException("Unauthorized to access this interview history");
        }
        return interview;
    }
}
