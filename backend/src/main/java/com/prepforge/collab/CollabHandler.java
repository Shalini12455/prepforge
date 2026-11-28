package com.prepforge.collab;

import java.io.IOException;
import java.nio.ByteBuffer;
import java.util.Arrays;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import java.util.regex.Pattern;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.security.oauth2.jwt.JwtDecoder;
import org.springframework.security.oauth2.jwt.JwtException;
import org.springframework.stereotype.Component;
import org.springframework.web.socket.BinaryMessage;
import org.springframework.web.socket.CloseStatus;
import org.springframework.web.socket.TextMessage;
import org.springframework.web.socket.WebSocketMessage;
import org.springframework.web.socket.WebSocketSession;
import org.springframework.web.socket.handler.AbstractWebSocketHandler;
import org.springframework.web.socket.handler.ConcurrentWebSocketSessionDecorator;

/**
 * Relay for collaborative editing.
 * Protocol: the first text message is the JWT. Binary messages start with a type
 * byte: 0 = document update, 1 = cursor/presence, 2 = snapshot.
 */
@Component
public class CollabHandler extends AbstractWebSocketHandler {
    private static final Logger log = LoggerFactory.getLogger(CollabHandler.class);
    private static final Pattern ROOM_ID = Pattern.compile("[a-zA-Z0-9-]{6,40}");
    private static final int MAX_ROOMS = 100;
    private static final int MAX_PEERS = 8;
    private static final byte UPDATE = 0;
    private static final byte AWARENESS = 1;
    private static final byte SNAPSHOT = 2;

    private static final class Room {
        final Map<String, WebSocketSession> peers = new LinkedHashMap<>();
        final RoomLog log = new RoomLog(200, 400_000);
    }

    private final Map<String, Room> rooms = new ConcurrentHashMap<>();
    /** Session id to room id, only for authenticated sessions. */
    private final Map<String, String> joined = new ConcurrentHashMap<>();
    private final JwtDecoder jwt;

    public CollabHandler(JwtDecoder jwt) {
        this.jwt = jwt;
    }

    @Override
    protected void handleTextMessage(WebSocketSession session, TextMessage message) throws IOException {
        if (joined.containsKey(session.getId())) return;
        try {
            jwt.decode(message.getPayload());
        } catch (JwtException e) {
            session.close(new CloseStatus(4001, "Please log in again"));
            return;
        }
        String path = session.getUri() == null ? "" : session.getUri().getPath();
        String roomId = path.substring(path.lastIndexOf('/') + 1);
        if (!ROOM_ID.matcher(roomId).matches()) {
            session.close(new CloseStatus(4002, "Invalid room code"));
            return;
        }
        // One lock for joining and leaving keeps room creation and removal consistent.
        synchronized (rooms) {
            Room room = rooms.get(roomId);
            if (room == null) {
                if (rooms.size() >= MAX_ROOMS) {
                    // Free memory by dropping rooms nobody is using.
                    rooms.values().removeIf(r -> {
                        synchronized (r) {
                            return r.peers.isEmpty();
                        }
                    });
                }
                if (rooms.size() >= MAX_ROOMS) {
                    session.close(new CloseStatus(4003, "Server is full"));
                    return;
                }
                room = new Room();
                rooms.put(roomId, room);
            }
            synchronized (room) {
                if (room.peers.size() >= MAX_PEERS) {
                    session.close(new CloseStatus(4003, "Room is full"));
                    return;
                }
                WebSocketSession safe = new ConcurrentWebSocketSessionDecorator(session, 10_000, 4 * 1024 * 1024);
                for (byte[] update : room.log.updates()) send(safe, binary(UPDATE, update));
                room.peers.values().forEach(peer -> send(peer, new TextMessage("peer-joined")));
                room.peers.put(session.getId(), safe);
                joined.put(session.getId(), roomId);
                send(safe, new TextMessage("ready"));
            }
        }
    }

    @Override
    protected void handleBinaryMessage(WebSocketSession session, BinaryMessage message) throws IOException {
        String roomId = joined.get(session.getId());
        Room room = roomId == null ? null : rooms.get(roomId);
        if (room == null) {
            session.close(new CloseStatus(4001, "Not authenticated"));
            return;
        }
        ByteBuffer buffer = message.getPayload().slice();
        if (!buffer.hasRemaining()) return;
        byte type = buffer.get();
        byte[] body = new byte[buffer.remaining()];
        buffer.get(body);

        synchronized (room) {
            if (type == SNAPSHOT) {
                room.log.applySnapshot(session.getId(), body);
                return;
            }
            if (type != UPDATE && type != AWARENESS) return;
            if (type == UPDATE && !room.log.append(Arrays.copyOf(body, body.length))) {
                session.close(new CloseStatus(4004, "Room document is too large"));
                return;
            }
            room.peers.forEach((id, peer) -> {
                if (!id.equals(session.getId())) send(peer, binary(type, body));
            });
            WebSocketSession self = room.peers.get(session.getId());
            if (type == UPDATE && self != null && room.log.requestSnapshot(session.getId())) {
                send(self, new TextMessage("snapshot?"));
            }
        }
    }

    @Override
    public void afterConnectionClosed(WebSocketSession session, CloseStatus status) {
        String roomId = joined.remove(session.getId());
        Room room = roomId == null ? null : rooms.get(roomId);
        if (room == null) return;
        synchronized (room) {
            room.peers.remove(session.getId());
            room.log.clientLeft(session.getId());
        }
    }

    private static BinaryMessage binary(byte type, byte[] body) {
        ByteBuffer out = ByteBuffer.allocate(body.length + 1);
        out.put(type).put(body).flip();
        return new BinaryMessage(out);
    }

    private void send(WebSocketSession session, WebSocketMessage<?> message) {
        try {
            if (session.isOpen()) session.sendMessage(message);
        } catch (IOException | RuntimeException e) {
            log.debug("Could not send to a collaborator: {}", e.getMessage());
        }
    }
}
