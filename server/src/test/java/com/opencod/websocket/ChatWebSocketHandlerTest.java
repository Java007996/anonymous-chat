package com.opencod.websocket;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.opencod.service.ChatService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.springframework.data.redis.core.RedisTemplate;
import org.springframework.data.redis.core.ValueOperations;
import org.springframework.test.util.ReflectionTestUtils;
import org.springframework.web.socket.TextMessage;
import org.springframework.web.socket.WebSocketSession;

import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

class ChatWebSocketHandlerTest {

    private static final Long SENDER_ID = 1L;
    private static final Long PARTNER_ID = 2L;
    private static final Long SESSION_ID = 55L;

    private final ObjectMapper objectMapper = new ObjectMapper();

    private TestableChatWebSocketHandler handler;
    private ChatService chatService;
    private WebSocketSession senderSession;
    private WebSocketSession partnerSession;
    private ValueOperations<String, Object> valueOperations;

    @BeforeEach
    void setUp() {
        handler = new TestableChatWebSocketHandler();
        chatService = mock(ChatService.class);
        RedisTemplate<String, Object> redisTemplate = mock(RedisTemplate.class);
        valueOperations = mock(ValueOperations.class);
        senderSession = mock(WebSocketSession.class);
        partnerSession = mock(WebSocketSession.class);

        when(senderSession.getId()).thenReturn("sender-session");
        when(partnerSession.isOpen()).thenReturn(true);
        when(chatService.getSessionIdForUser(SENDER_ID)).thenReturn(SESSION_ID.toString());
        when(chatService.getPartnerId(SESSION_ID, SENDER_ID)).thenReturn(PARTNER_ID);
        when(redisTemplate.opsForValue()).thenReturn(valueOperations);
        when(valueOperations.increment("user:msg_rate:" + SENDER_ID)).thenReturn(1L);

        ReflectionTestUtils.setField(handler, "chatService", chatService);
        ReflectionTestUtils.setField(handler, "redisTemplate", redisTemplate);

        @SuppressWarnings("unchecked")
        Map<String, Long> sessionUsers = (Map<String, Long>) ReflectionTestUtils.getField(handler, "sessionUsers");
        sessionUsers.put("sender-session", SENDER_ID);

        @SuppressWarnings("unchecked")
        Map<Long, WebSocketSession> userSessions =
            (Map<Long, WebSocketSession>) ReflectionTestUtils.getField(handler, "userSessions");
        userSessions.put(PARTNER_ID, partnerSession);
    }

    @Test
    void forwardsE2EEPublicKeyToActivePartner() throws Exception {
        String payload = """
            {
              "type": "E2EE_PUBLIC_KEY",
              "sessionId": 55,
              "publicKey": "public-key-base64",
              "protocolVersion": 1
            }
            """;

        handler.receive(senderSession, payload);

        JsonNode forwarded = captureForwardedJson();
        assertEquals("E2EE_PUBLIC_KEY", forwarded.get("type").asText());
        assertEquals(55L, forwarded.get("sessionId").asLong());
        assertEquals("public-key-base64", forwarded.get("publicKey").asText());
        assertEquals(1, forwarded.get("protocolVersion").asInt());
    }

    @Test
    void forwardsEncryptedTextEnvelopeUnchangedToActivePartner() throws Exception {
        String payload = """
            {
              "type": "TEXT_ENCRYPTED",
              "sessionId": 55,
              "encrypted": true,
              "iv": "iv-base64",
              "ciphertext": "ciphertext-base64",
              "messageId": "message-1",
              "timestamp": 1710000000000,
              "protocolVersion": 1
            }
            """;

        handler.receive(senderSession, payload);

        JsonNode forwarded = captureForwardedJson();
        assertEquals("TEXT_ENCRYPTED", forwarded.get("type").asText());
        assertEquals(55L, forwarded.get("sessionId").asLong());
        assertEquals(true, forwarded.get("encrypted").asBoolean());
        assertEquals("iv-base64", forwarded.get("iv").asText());
        assertEquals("ciphertext-base64", forwarded.get("ciphertext").asText());
        assertEquals("message-1", forwarded.get("messageId").asText());
        assertEquals(1710000000000L, forwarded.get("timestamp").asLong());
        verify(valueOperations).increment("user:msg_rate:" + SENDER_ID);
    }

    @Test
    void ignoresEncryptedEnvelopeForDifferentSession() throws Exception {
        String payload = """
            {
              "type": "TEXT_ENCRYPTED",
              "sessionId": 99,
              "encrypted": true,
              "iv": "iv-base64",
              "ciphertext": "ciphertext-base64",
              "messageId": "message-1",
              "timestamp": 1710000000000,
              "protocolVersion": 1
            }
            """;

        handler.receive(senderSession, payload);

        verifyNoInteractions(partnerSession);
    }

    private JsonNode captureForwardedJson() throws Exception {
        ArgumentCaptor<TextMessage> messageCaptor = ArgumentCaptor.forClass(TextMessage.class);
        verify(partnerSession).sendMessage(messageCaptor.capture());
        return objectMapper.readTree(messageCaptor.getValue().getPayload());
    }

    private static class TestableChatWebSocketHandler extends ChatWebSocketHandler {
        void receive(WebSocketSession session, String payload) throws Exception {
            handleTextMessage(session, new TextMessage(payload));
        }
    }
}
