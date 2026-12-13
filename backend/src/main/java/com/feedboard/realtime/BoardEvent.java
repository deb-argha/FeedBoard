package com.feedboard.realtime;

public record BoardEvent(String shareCode, RealtimeEnvelope envelope) {
}
