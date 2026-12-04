package com.tictactoe.tttsystem;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.ArrayList;
import java.util.List;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.messaging.Message;
import org.springframework.messaging.simp.SimpMessageHeaderAccessor;
import org.springframework.messaging.simp.SimpMessagingTemplate;
import org.springframework.messaging.simp.user.DefaultUserDestinationResolver;
import org.springframework.messaging.simp.user.SimpUserRegistry;
import org.springframework.messaging.simp.user.UserDestinationResult;
import org.springframework.messaging.support.AbstractMessageChannel;
import org.springframework.transaction.annotation.Transactional;

import com.tictactoe.tttsystem.controller.MultiplayerController;
import com.tictactoe.tttsystem.core.GameState;
import com.tictactoe.tttsystem.core.PlayerTurn;
import com.tictactoe.tttsystem.playwithhuman.PlayerMoveRequest;
import com.tictactoe.tttsystem.playwithhuman.RoomCreateRequest;
import com.tictactoe.tttsystem.playwithhuman.ServerMultiplayerMessage;
import com.tictactoe.tttsystem.service.TicTacToeMultiplayerService;

@SpringBootTest
@Transactional
class MultiplayerControllerTest {

    @Autowired
    private TicTacToeMultiplayerService multiplayerService;

    @Autowired
    private SimpUserRegistry simpUserRegistry;

    private static final class RecordingChannel extends AbstractMessageChannel {
        final List<Message<?>> messages = new ArrayList<>();

        @Override
        protected boolean sendInternal(Message<?> message, long timeout) {
            messages.add(message);
            return true;
        }
    }

    @Test
    void validMovesBroadcastToRoomTopicAndErrorsGoOnlyToSender() {
        RecordingChannel outboundChannel = new RecordingChannel();
        SimpMessagingTemplate messagingTemplate = new SimpMessagingTemplate(outboundChannel);
        MultiplayerController controller = new MultiplayerController(multiplayerService, messagingTemplate);

        ServerMultiplayerMessage created = multiplayerService.createRoom(new RoomCreateRequest(PlayerTurn.PLAYER1, "3x3"));
        String gameId = created.id();
        multiplayerService.addPlayerToGame(gameId);

        // Player 1 makes a valid move to cell 1
        controller.processMove(
            gameId,
            new PlayerMoveRequest(gameId, "0 0 0 0 0 0 0 0 0", 1, PlayerTurn.PLAYER1),
            "session-p1"
        );

        assertEquals(1, outboundChannel.messages.size());
        Message<?> validMsg = outboundChannel.messages.get(0);
        assertEquals(
            "/topic/game-state/" + gameId,
            SimpMessageHeaderAccessor.getDestination(validMsg.getHeaders())
        );
        ServerMultiplayerMessage validPayload = (ServerMultiplayerMessage) validMsg.getPayload();
        assertEquals(GameState.CONT, validPayload.state());
        assertEquals(PlayerTurn.PLAYER2, validPayload.whoTurn());

        outboundChannel.messages.clear();

        // Player 2 clicks the occupied cell 1 -> sent ONLY to session-p2 on /user/queue/errors
        controller.processMove(
            gameId,
            new PlayerMoveRequest(gameId, validPayload.boardMess(), 1, PlayerTurn.PLAYER2),
            "session-p2"
        );

        assertEquals(1, outboundChannel.messages.size());
        Message<?> occupiedMsg = outboundChannel.messages.get(0);
        assertEquals(
            "/user/session-p2/queue/errors",
            SimpMessageHeaderAccessor.getDestination(occupiedMsg.getHeaders())
        );
        assertEquals(
            "session-p2",
            SimpMessageHeaderAccessor.getSessionId(occupiedMsg.getHeaders())
        );
        ServerMultiplayerMessage occupiedPayload = (ServerMultiplayerMessage) occupiedMsg.getPayload();
        assertEquals(GameState.OCCUPIED, occupiedPayload.state());

        // Verify Spring's UserDestinationResolver resolves this session-targeted message even for anonymous sessions
        DefaultUserDestinationResolver resolver = new DefaultUserDestinationResolver(simpUserRegistry);
        UserDestinationResult resolved = resolver.resolveDestination(occupiedMsg);
        assertNotNull(resolved);
        assertTrue(resolved.getTargetDestinations().contains("/queue/errors-usersession-p2"));

        outboundChannel.messages.clear();

        // Player 1 sends an out-of-turn move -> INVALID sent ONLY to session-p1
        controller.processMove(
            gameId,
            new PlayerMoveRequest(gameId, validPayload.boardMess(), 2, PlayerTurn.PLAYER1),
            "session-p1"
        );

        assertEquals(1, outboundChannel.messages.size());
        Message<?> invalidMsg = outboundChannel.messages.get(0);
        assertEquals(
            "/user/session-p1/queue/errors",
            SimpMessageHeaderAccessor.getDestination(invalidMsg.getHeaders())
        );
        ServerMultiplayerMessage invalidPayload = (ServerMultiplayerMessage) invalidMsg.getPayload();
        assertEquals(GameState.INVALID, invalidPayload.state());
        assertEquals(PlayerTurn.PLAYER2, invalidPayload.whoTurn());

        outboundChannel.messages.clear();

        // Game is still CONT: Player 2 makes a valid move to cell 2 and it broadcasts to the room topic
        controller.processMove(
            gameId,
            new PlayerMoveRequest(gameId, validPayload.boardMess(), 2, PlayerTurn.PLAYER2),
            "session-p2"
        );

        assertEquals(1, outboundChannel.messages.size());
        Message<?> nextValidMsg = outboundChannel.messages.get(0);
        assertEquals(
            "/topic/game-state/" + gameId,
            SimpMessageHeaderAccessor.getDestination(nextValidMsg.getHeaders())
        );
        ServerMultiplayerMessage nextValidPayload = (ServerMultiplayerMessage) nextValidMsg.getPayload();
        assertEquals(GameState.CONT, nextValidPayload.state());
        assertEquals(PlayerTurn.PLAYER1, nextValidPayload.whoTurn());
    }

    @Test
    void movesAfterWinGoOnlyToSenderAndDoNotOverwriteRoomTopic() {
        RecordingChannel outboundChannel = new RecordingChannel();
        SimpMessagingTemplate messagingTemplate = new SimpMessagingTemplate(outboundChannel);
        MultiplayerController controller = new MultiplayerController(multiplayerService, messagingTemplate);

        ServerMultiplayerMessage created = multiplayerService.createRoom(new RoomCreateRequest(PlayerTurn.PLAYER1, "3x3"));
        String gameId = created.id();
        multiplayerService.addPlayerToGame(gameId);

        // P1: 1, P2: 4, P1: 2, P2: 5, P1: 3 (WIN)
        controller.processMove(gameId, new PlayerMoveRequest(gameId, "", 1, PlayerTurn.PLAYER1), "s1");
        controller.processMove(gameId, new PlayerMoveRequest(gameId, "", 4, PlayerTurn.PLAYER2), "s2");
        controller.processMove(gameId, new PlayerMoveRequest(gameId, "", 2, PlayerTurn.PLAYER1), "s1");
        controller.processMove(gameId, new PlayerMoveRequest(gameId, "", 5, PlayerTurn.PLAYER2), "s2");
        outboundChannel.messages.clear();

        controller.processMove(gameId, new PlayerMoveRequest(gameId, "", 3, PlayerTurn.PLAYER1), "s1");
        assertEquals(1, outboundChannel.messages.size());
        Message<?> winMsg = outboundChannel.messages.get(0);
        assertEquals("/topic/game-state/" + gameId, SimpMessageHeaderAccessor.getDestination(winMsg.getHeaders()));
        assertEquals(GameState.WIN, ((ServerMultiplayerMessage) winMsg.getPayload()).state());
        assertEquals(PlayerTurn.PLAYER1, ((ServerMultiplayerMessage) winMsg.getPayload()).whoTurn());

        outboundChannel.messages.clear();

        // Late move after WIN should NOT broadcast WIN with NA to /topic/game-state/{gameId}
        controller.processMove(gameId, new PlayerMoveRequest(gameId, "", 6, PlayerTurn.PLAYER2), "s2");
        assertEquals(1, outboundChannel.messages.size());
        Message<?> lateMsg = outboundChannel.messages.get(0);
        assertEquals("/user/s2/queue/errors", SimpMessageHeaderAccessor.getDestination(lateMsg.getHeaders()));
    }
}
