package com.feedboard.realtime;

import org.springframework.messaging.simp.SimpMessagingTemplate;
import org.springframework.stereotype.Component;
import org.springframework.transaction.event.TransactionPhase;
import org.springframework.transaction.event.TransactionalEventListener;

@Component
public class BoardEventListener {
    private final SimpMessagingTemplate messaging;

    public BoardEventListener(SimpMessagingTemplate messaging) {
        this.messaging = messaging;
    }

    @TransactionalEventListener(phase = TransactionPhase.AFTER_COMMIT)
    public void onBoardEvent(BoardEvent event) {
        messaging.convertAndSend("/topic/boards/" + event.shareCode(), event.envelope());
    }
}
