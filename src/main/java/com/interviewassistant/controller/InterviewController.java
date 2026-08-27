package com.interviewassistant.controller;

import com.interviewassistant.dto.StartInterviewRequest;
import com.interviewassistant.dto.SubmitAnswersRequest;
import com.interviewassistant.entity.Interview;
import com.interviewassistant.entity.User;
import com.interviewassistant.service.InterviewService;
import jakarta.servlet.http.HttpSession;
import jakarta.validation.Valid;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.HashMap;
import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api/interviews")
public class InterviewController {

    private final InterviewService interviewService;

    @Autowired
    public InterviewController(InterviewService interviewService) {
        this.interviewService = interviewService;
    }

    private User getAuthenticatedUser(HttpSession session) {
        return (User) session.getAttribute("currentUser");
    }

    @PostMapping("/start")
    public ResponseEntity<?> startInterview(@Valid @RequestBody StartInterviewRequest request, HttpSession session) {
        User user = getAuthenticatedUser(session);
        if (user == null) {
            Map<String, String> err = new HashMap<>();
            err.put("error", "Unauthorized. Please log in first.");
            return ResponseEntity.status(HttpStatus.UNAUTHORIZED).body(err);
        }

        try {
            Interview interview = interviewService.startInterview(user, request.getJobRole());
            return ResponseEntity.status(HttpStatus.CREATED).body(interview);
        } catch (Exception e) {
            Map<String, String> err = new HashMap<>();
            err.put("error", e.getMessage());
            return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR).body(err);
        }
    }

    @PostMapping("/submit")
    public ResponseEntity<?> submitAnswers(@Valid @RequestBody SubmitAnswersRequest request, HttpSession session) {
        User user = getAuthenticatedUser(session);
        if (user == null) {
            Map<String, String> err = new HashMap<>();
            err.put("error", "Unauthorized. Please log in first.");
            return ResponseEntity.status(HttpStatus.UNAUTHORIZED).body(err);
        }

        try {
            Interview evaluated = interviewService.submitAnswers(request.getInterviewId(), request.getAnswers());
            return ResponseEntity.ok(evaluated);
        } catch (IllegalArgumentException | IllegalStateException e) {
            Map<String, String> err = new HashMap<>();
            err.put("error", e.getMessage());
            return ResponseEntity.badRequest().body(err);
        } catch (Exception e) {
            Map<String, String> err = new HashMap<>();
            err.put("error", "An error occurred during evaluation submission: " + e.getMessage());
            return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR).body(err);
        }
    }

    @GetMapping("/history")
    public ResponseEntity<?> getHistory(HttpSession session) {
        User user = getAuthenticatedUser(session);
        if (user == null) {
            Map<String, String> err = new HashMap<>();
            err.put("error", "Unauthorized. Please log in first.");
            return ResponseEntity.status(HttpStatus.UNAUTHORIZED).body(err);
        }

        try {
            List<Interview> history = interviewService.getHistory(user);
            return ResponseEntity.ok(history);
        } catch (Exception e) {
            Map<String, String> err = new HashMap<>();
            err.put("error", "Could not retrieve interview history.");
            return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR).body(err);
        }
    }

    @GetMapping("/{id}")
    public ResponseEntity<?> getInterviewDetails(@PathVariable Long id, HttpSession session) {
        User user = getAuthenticatedUser(session);
        if (user == null) {
            Map<String, String> err = new HashMap<>();
            err.put("error", "Unauthorized. Please log in first.");
            return ResponseEntity.status(HttpStatus.UNAUTHORIZED).body(err);
        }

        try {
            Interview details = interviewService.getDetails(id, user);
            return ResponseEntity.ok(details);
        } catch (IllegalArgumentException e) {
            Map<String, String> err = new HashMap<>();
            err.put("error", e.getMessage());
            return ResponseEntity.status(HttpStatus.NOT_FOUND).body(err);
        } catch (SecurityException e) {
            Map<String, String> err = new HashMap<>();
            err.put("error", e.getMessage());
            return ResponseEntity.status(HttpStatus.FORBIDDEN).body(err);
        } catch (Exception e) {
            Map<String, String> err = new HashMap<>();
            err.put("error", "An error occurred retrieving details.");
            return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR).body(err);
        }
    }
}
