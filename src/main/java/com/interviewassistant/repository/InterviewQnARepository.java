package com.interviewassistant.repository;

import com.interviewassistant.entity.InterviewQnA;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

@Repository
public interface InterviewQnARepository extends JpaRepository<InterviewQnA, Long> {
}
