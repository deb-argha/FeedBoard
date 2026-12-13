import { useEffect, useRef } from "react";
import { Client } from "@stomp/stompjs";
import { websocketUrl } from "../api/client.js";
import { parseBoardEvent } from "../feedState.js";

export default function useBoardSocket({ shareCode, onEvent, onConnection, onReconnect }) {
  const callbacks = useRef({ onEvent, onConnection, onReconnect });
  callbacks.current = { onEvent, onConnection, onReconnect };

  useEffect(() => {
    const client = new Client({
      brokerURL: websocketUrl(),
      reconnectDelay: 3000,
      debug: () => {},
      onConnect: () => {
        callbacks.current.onConnection("live");
        client.subscribe(`/topic/boards/${shareCode}`, (message) => {
          const event = parseBoardEvent(message.body);
          if (event) callbacks.current.onEvent(event);
        });
        callbacks.current.onReconnect();
      },
      onWebSocketClose: () => callbacks.current.onConnection("disconnected"),
      onWebSocketError: () => callbacks.current.onConnection("reconnecting"),
      onStompError: () => callbacks.current.onConnection("reconnecting"),
    });
    client.activate();
    return () => client.deactivate();
  }, [shareCode]);
}
