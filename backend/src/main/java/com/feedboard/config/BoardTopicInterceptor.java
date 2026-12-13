package com.feedboard.config;

import java.util.regex.Pattern;

import org.springframework.messaging.Message;
import org.springframework.messaging.MessageChannel;
import org.springframework.messaging.MessageDeliveryException;
import org.springframework.messaging.simp.stomp.StompCommand;
import org.springframework.messaging.simp.stomp.StompHeaderAccessor;
import org.springframework.messaging.support.ChannelInterceptor;

public class BoardTopicInterceptor implements ChannelInterceptor {
    private static final Pattern BOARD_TOPIC =
            Pattern.compile("^/topic/boards/[A-Za-z0-9_-]{16}$");

    @Override
    public Message<?> preSend(Message<?> message, MessageChannel channel) {
        StompHeaderAccessor accessor = StompHeaderAccessor.wrap(message);
        StompCommand command = accessor.getCommand();

        if (StompCommand.SUBSCRIBE.equals(command)) {
            String destination = accessor.getDestination();
            if (destination == null || !BOARD_TOPIC.matcher(destination).matches()) {
                throw new MessageDeliveryException("Subscription not allowed");
            }
        } else if (StompCommand.SEND.equals(command)) {
            throw new MessageDeliveryException("Clients may not send messages");
        }
        return message;
    }
}