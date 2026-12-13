package com.feedboard.realtime;

import java.time.Instant;

public record RealtimeEnvelope(String type, Instant timestamp, Object data) {
}
