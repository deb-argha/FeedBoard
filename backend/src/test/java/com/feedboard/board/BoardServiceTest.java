package com.feedboard.board;

import com.feedboard.common.exception.ApiException;
import com.feedboard.common.security.CredentialService;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.springframework.test.util.ReflectionTestUtils;

import java.util.Optional;


import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertDoesNotThrow;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

class BoardServiceTest {
    private static final String SHARE_CODE = "share-code-12345";
    private final CredentialService credentials = new CredentialService();
    private final BoardRepository repository = mock(BoardRepository.class);
    private final BoardService boards = new BoardService(repository, credentials);

    @Test
    void createAndRetrieveResponsesIncludeDescriptionWithoutExposingTheOwnerHash() {
        when(repository.save(any(Board.class))).thenAnswer(invocation -> {
            Board board = invocation.getArgument(0);
            ReflectionTestUtils.setField(board, "id", 12L);
            return board;
        });

        BoardCreatedResponse created = boards.create(new CreateBoardRequest("Team ideas", "Shared space"));

        assertEquals(12L, created.id());
        assertEquals("Shared space", created.description());
        ArgumentCaptor<Board> savedBoard = ArgumentCaptor.forClass(Board.class);
        verify(repository).save(savedBoard.capture());
        assertEquals("Shared space", savedBoard.getValue().getDescription());
        assertEquals(credentials.hash(created.ownerToken()), savedBoard.getValue().getOwnerTokenHash());

        when(repository.findByShareCode(eq(created.shareCode()))).thenReturn(Optional.of(savedBoard.getValue()));
        BoardResponse retrieved = boards.get(created.shareCode());
        assertEquals("Shared space", retrieved.description());
    }

    @Test
    void acceptsOnlyTheMatchingOwnerToken() {
        String token = credentials.newOwnerToken();
        Board board = new Board("Team", null, SHARE_CODE, credentials.hash(token));

        assertDoesNotThrow(() -> boards.verifyOwner(board, token));

        ApiException invalidToken = assertThrows(
                ApiException.class,
                () -> boards.verifyOwner(board, "A".repeat(43))
        );
        assertEquals(403, invalidToken.getStatus().value());
    }

    @Test
    void requiresAnOwnerTokenForModeration() {
        Board board = new Board("Team", null, SHARE_CODE, credentials.hash(credentials.newOwnerToken()));

        ApiException exception = assertThrows(
                ApiException.class,
                () -> boards.verifyOwner(board, null)
        );

        assertEquals(401, exception.getStatus().value());
    }

    @Test
    void deletesBoardOnlyWithTheCorrectOwnerToken() {
        String ownerToken = credentials.newOwnerToken();
        Board board = new Board("Team", null, SHARE_CODE, credentials.hash(ownerToken));
        when(repository.findByShareCode(SHARE_CODE)).thenReturn(Optional.of(board));

        ApiException denied = assertThrows(
                ApiException.class,
                () -> boards.delete(SHARE_CODE, "A".repeat(43))
        );
        assertEquals(403, denied.getStatus().value());
        verify(repository, never()).delete(any(Board.class));

        boards.delete(SHARE_CODE, ownerToken);
        verify(repository).delete(board);
    }

    @Test
    void publicBoardResponseContainsNoOwnerCredentialFields() {
        Board board = new Board("Team", null, SHARE_CODE, credentials.hash("owner-token"));
        when(repository.findByShareCode(SHARE_CODE)).thenReturn(Optional.of(board));

        BoardResponse response = boards.get(SHARE_CODE);

        assertEquals("Team", response.title());
        assertEquals(
                false,
                java.util.Arrays.stream(BoardResponse.class.getRecordComponents())
                        .anyMatch(component -> component.getName().toLowerCase().contains("token"))
        );
    }

    @Test
    void rejectsMalformedShareCodesBeforeRepositoryAccess() {
        ApiException exception = assertThrows(ApiException.class, () -> boards.get("bad-code"));

        assertEquals(400, exception.getStatus().value());
        assertEquals("invalid_share_code", exception.getCode());
        verify(repository, never()).findByShareCode(any());
    }

    @Test
    void rejectsMalformedOwnerTokensAsBadRequests() {
        Board board = new Board("Team", null, SHARE_CODE, credentials.hash(credentials.newOwnerToken()));

        ApiException exception = assertThrows(ApiException.class, () -> boards.verifyOwner(board, "bad-token"));

        assertEquals(400, exception.getStatus().value());
        assertEquals("invalid_owner_token", exception.getCode());
    }
}
