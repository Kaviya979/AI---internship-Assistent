package com.interviewassistant.dto;

import java.util.List;

public class SubmitAnswersRequest {

    private Long interviewId;
    private List<AnswerDto> answers;

    public Long getInterviewId() {
        return interviewId;
    }

    public void setInterviewId(Long interviewId) {
        this.interviewId = interviewId;
    }

    public List<AnswerDto> getAnswers() {
        return answers;
    }

    public void setAnswers(List<AnswerDto> answers) {
        this.answers = answers;
    }

    public static class AnswerDto {
        private Long qnaId;
        private String answer;

        public Long getQnaId() {
            return qnaId;
        }

        public void setQnaId(Long qnaId) {
            this.qnaId = qnaId;
        }

        public String getAnswer() {
            return answer;
        }

        public void setAnswer(String answer) {
            this.answer = answer;
        }
    }
}
