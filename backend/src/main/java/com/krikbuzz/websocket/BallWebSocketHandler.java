
package com.krikbuzz.websocket;

import com.krikbuzz.dto.ball.BallResponse;
import com.krikbuzz.service.BallService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;
import org.springframework.web.socket.CloseStatus;
import org.springframework.web.socket.TextMessage;
import org.springframework.web.socket.WebSocketSession;
import org.springframework.web.socket.handler.TextWebSocketHandler;
import org.springframework.web.util.UriComponentsBuilder;
import tools.jackson.databind.ObjectMapper;
import tools.jackson.databind.node.ObjectNode;

import java.io.IOException;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;

@Component
@RequiredArgsConstructor
@Slf4j
public class BallWebSocketHandler extends TextWebSocketHandler {

    private final BallService ballService;
    private final ObjectMapper objectMapper;

    private final ConcurrentHashMap<String, Set<WebSocketSession>>
            sessionsByMatch = new ConcurrentHashMap<>();

    private final ConcurrentHashMap<String, Object>
            matchLocks = new ConcurrentHashMap<>();

    @Override
    public void afterConnectionEstablished(WebSocketSession session)
            throws Exception {

        String matchId;
        long since;

        try {
            var params = UriComponentsBuilder
                    .fromUri(session.getUri())
                    .build()
                    .getQueryParams();

            matchId = params.getFirst("matchId");

            String sinceValue = params.getFirst("since");
            since = sinceValue == null ? 0 : Long.parseLong(sinceValue);

            if (matchId == null || matchId.isBlank() || since < 0) {
                throw new IllegalArgumentException("Invalid WebSocket parameters");
            }

        } catch (Exception exception) {
            session.close(CloseStatus.BAD_DATA);
            return;
        }

        Object lock = matchLocks.computeIfAbsent(
                matchId, key -> new Object()
        );

        synchronized (lock) {

            try {
                // Validate match and register the connection.
                var sessions = sessionsByMatch.computeIfAbsent(
                        matchId,
                        key -> ConcurrentHashMap.newKeySet()
                );

                sessions.add(session);

                // Replay all missed balls in sequence order.
                var replay = ballService.getBalls(matchId, since);

                for (BallResponse ball : replay.balls()) {
                    sendBall(session, ball);
                }

                log.info(
                        "WebSocket connected: matchId={}, since={}",
                        matchId, since
                );

            } catch (Exception exception) {
                removeSession(matchId, session);

                if (session.isOpen()) {
                    session.close(CloseStatus.SERVER_ERROR);
                }

                log.error("WebSocket connection setup failed", exception);
            }
        }
    }

    // Called whenever the simulator generates and saves a new ball.
    public void broadcast(BallResponse ball) {

        String matchId = ball.matchId();

        Object lock = matchLocks.computeIfAbsent(
                matchId, key -> new Object()
        );

        synchronized (lock) {

            Set<WebSocketSession> sessions =
                    sessionsByMatch.get(matchId);

            if (sessions == null || sessions.isEmpty()) {
                return;
            }

            for (WebSocketSession session : sessions) {

                if (!session.isOpen()) {
                    removeSession(matchId, session);
                    continue;
                }

                try {
                    sendBall(session, ball);

                } catch (Exception exception) {
                    log.error(
                            "Failed to send ball to session: {}",
                            session.getId(),
                            exception
                    );

                    removeSession(matchId, session);

                    try {
                        if (session.isOpen()) {
                            session.close(CloseStatus.SERVER_ERROR);
                        }
                    } catch (IOException ignored) {
                        log.warn("Could not close WebSocket session");
                    }
                }
            }
        }
    }

    private void sendBall(
            WebSocketSession session,
            BallResponse ball
    ) throws IOException {

        // Convert BallResponse into JSON.
        ObjectNode message = objectMapper.valueToTree(ball);

        // Add the required message type.
        message.put("type", "ball");
        message.put("serverSentAt", System.currentTimeMillis());

        session.sendMessage(
                new TextMessage(
                        objectMapper.writeValueAsString(message)
                )
        );
    }

    @Override
    public void afterConnectionClosed(
            WebSocketSession session,
            CloseStatus status
    ) {

        sessionsByMatch.forEach((matchId, sessions) ->
                removeSession(matchId, session)
        );

        log.info(
                "WebSocket disconnected: sessionId={}",
                session.getId()
        );
    }

    @Override
    public void handleTransportError(
            WebSocketSession session,
            Throwable exception
    ) {

        log.error("WebSocket transport error", exception);

        sessionsByMatch.forEach((matchId, sessions) ->
                removeSession(matchId, session)
        );
    }

    private void removeSession(
            String matchId,
            WebSocketSession session
    ) {

        Set<WebSocketSession> sessions =
                sessionsByMatch.get(matchId);

        if (sessions != null) {
            sessions.remove(session);

            if (sessions.isEmpty()) {
                sessionsByMatch.remove(matchId, sessions);
            }
        }
    }
}
