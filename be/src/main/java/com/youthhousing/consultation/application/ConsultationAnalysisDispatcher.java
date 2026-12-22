package com.youthhousing.consultation.application;

import com.youthhousing.consultation.domain.FailureCode;
import java.util.concurrent.Executor;
import java.util.concurrent.RejectedExecutionException;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.DisposableBean;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.scheduling.concurrent.ThreadPoolTaskExecutor;
import org.springframework.stereotype.Component;
import org.springframework.transaction.event.TransactionPhase;
import org.springframework.transaction.event.TransactionalEventListener;

/**
 * 커밋된 분석 요청을 전용 스레드 풀에 넘긴다.
 * <ul>
 *   <li>AFTER_COMMIT: ANALYZING 저장이 커밋된 뒤에만 시작한다. 롤백되면 분석도 없다</li>
 *   <li>전용 풀: 모델 호출이 느려도 HTTP 요청 스레드는 바로 202·201을 돌려준다. 동시 실행 수와 대기열을 제한한다</li>
 *   <li>대기열이 차면 바로 FAILED(AI_UNAVAILABLE). 사용자는 재분석으로 다시 시도한다</li>
 * </ul>
 * 풀을 Spring 빈으로 등록하지 않는 이유: Executor 빈이 생기면 Boot 기본 applicationTaskExecutor 자동 설정이 빠진다.
 */
@Component
public class ConsultationAnalysisDispatcher implements DisposableBean {

    private static final Logger log = LoggerFactory.getLogger(ConsultationAnalysisDispatcher.class);

    private final Executor executor;
    private final ConsultationAnalysisRunner runner;
    private final ThreadPoolTaskExecutor ownedPool;

    @Autowired
    public ConsultationAnalysisDispatcher(ConsultationAnalysisRunner runner, ConsultationProperties properties) {
        ThreadPoolTaskExecutor pool = new ThreadPoolTaskExecutor();
        pool.setCorePoolSize(properties.analysis().concurrency());
        pool.setMaxPoolSize(properties.analysis().concurrency());
        pool.setQueueCapacity(properties.analysis().queueCapacity());
        pool.setThreadNamePrefix("consult-ai-");
        pool.initialize();
        this.ownedPool = pool;
        this.executor = pool;
        this.runner = runner;
    }

    /** 테스트용: 호출한 스레드에서 바로 실행하는 Executor 등을 넣는다 */
    ConsultationAnalysisDispatcher(ConsultationAnalysisRunner runner, Executor executor) {
        this.ownedPool = null;
        this.executor = executor;
        this.runner = runner;
    }

    @TransactionalEventListener(phase = TransactionPhase.AFTER_COMMIT)
    public void onAnalysisRequested(AnalysisRequested request) {
        try {
            executor.execute(() -> runner.run(request));
        } catch (RejectedExecutionException e) {  // Spring TaskRejectedException도 이 하위 타입
            log.warn("analysis queue is full, case {} marked as failed", request.caseId());
            runner.fail(request, FailureCode.AI_UNAVAILABLE);
        }
    }

    @Override
    public void destroy() {
        if (ownedPool != null) {
            ownedPool.shutdown();
        }
    }
}
