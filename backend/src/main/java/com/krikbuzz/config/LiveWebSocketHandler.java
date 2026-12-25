
package com.krikbuzz.config;
import tools.jackson.databind.ObjectMapper;
import com.krikbuzz.entity.Ball;
import com.krikbuzz.repository.BallRepository;

import org.springframework.stereotype.Component;
import org.springframework.web.socket.CloseStatus;
import org.springframework.web.socket.TextMessage;
import org.springframework.web.socket.WebSocketSession;
import org.springframework.web.socket.handler.TextWebSocketHandler;

import java.net.URLDecoder;
import java.nio.charset.StandardCharsets;
import java.util.List;
import java.util.Map;
import java.util.concurrent.CopyOnWriteArrayList;

@Component
public class LiveWebSocketHandler extends TextWebSocketHandler {

    private final BallRepository ballRepository;
    private final ObjectMapper objectMapper;

    private final List<WebSocketSession> sessions =
            new CopyOnWriteArrayList<>();

    public LiveWebSocketHandler(
            BallRepository ballRepository,
            ObjectMapper objectMapper) {
        this.ballRepository = ballRepository;
        this.objectMapper = objectMapper;
    }

    @Override
    public void afterConnectionEstablished(WebSocketSession session)
            throws Exception {

        String query = session.getUri().getQuery();

        Long matchId = getParameter(query, "matchId", 1L);
        Long since = getParameter(query, "since", 0L);

        List<Ball> missedBalls =
                ballRepository
                .findByMatchIdAndSeqGreaterThanOrderBySeqAsc(
                        matchId, since);

        for (Ball ball : missedBalls) {
            sendBall(session, ball);
        }

        sessions.add(session);
    }

    public void broadcast(Ball ball) {
        for (WebSocketSession session : sessions) {
            if (session.isOpen()) {
                try {
                    sendBall(session, ball);
                } catch (Exception exception) {
                    try {
                        session.close();
                    } catch (Exception ignored) {
                    }
                    sessions.remove(session);
                }
            }
        }
    }

    private void sendBall(WebSocketSession session, Ball ball)
            throws Exception {

        String message = objectMapper.writeValueAsString(
                Map.of("type", "ball", "seq", ball.getSeq(),
                       "ball", ball)
        );

        synchronized (session) {
            session.sendMessage(new TextMessage(message));
        }
    }

    private Long getParameter(String query, String name, Long defaultValue) {
        if (query == null) return defaultValue;

        for (String part : query.split("&")) {
            String[] pair = part.split("=", 2);

            if (pair.length == 2 &&
                    URLDecoder.decode(pair[0], StandardCharsets.UTF_8)
                            .equals(name)) {
                return Long.parseLong(
                        URLDecoder.decode(pair[1], StandardCharsets.UTF_8));
            }
        }

        return defaultValue;
    }

    @Override
    public void afterConnectionClosed(
            WebSocketSession session, CloseStatus status) {
        sessions.remove(session);
    }
}
