package com.youthhousing.consultation.persistence;

import java.time.LocalDateTime;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@NoArgsConstructor
@AllArgsConstructor
public class ChatExchangeRow {
    private Long exchangeId;
    private Long userId;
    private Long caseId;
    private String contextVersion;
    private String requestKey;
    private String question;
    private String answer;
    private String citations;
    private String modelVersion;
    private String status;
    private LocalDateTime createdAt;
}
