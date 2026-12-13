package com.feedboard.board;

import com.feedboard.common.exception.ApiException;
import com.feedboard.common.security.CredentialService;
import com.feedboard.common.security.IdentifierValidator;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class BoardService {
    private final BoardRepository boards;
    private final CredentialService credentials;

    public BoardService(BoardRepository boards, CredentialService credentials) {
        this.boards = boards;
        this.credentials = credentials;
    }

    @Transactional
    public BoardCreatedResponse create(CreateBoardRequest request) {
        String ownerToken = credentials.newOwnerToken();
        Board board = new Board(
                requiredText(request.title(), "title"),
                optionalText(request.description()),
                credentials.newShareCode(),
                credentials.hash(ownerToken)
        );
        Board saved = boards.save(board);
        return new BoardCreatedResponse(
                saved.getId(),
                saved.getTitle(),
                saved.getDescription(),
                saved.getShareCode(),
                ownerToken,
                saved.getCreatedAt()
        );
    }

    @Transactional(readOnly = true)
    public BoardResponse get(String shareCode) {
        Board board = findByShareCode(shareCode);
        return toResponse(board);
    }

    @Transactional
    public void delete(String shareCode, String ownerToken) {
        Board board = findByShareCode(shareCode);
        verifyOwner(board, ownerToken);
        boards.delete(board);
    }

    Board findByShareCode(String shareCode) {
        IdentifierValidator.requireShareCode(shareCode);
        return boards.findByShareCode(shareCode)
                .orElseThrow(() -> new ApiException(
                        HttpStatus.NOT_FOUND,
                        "board_not_found",
                        "Board not found."
                ));
    }

    public void verifyOwner(Board board, String ownerToken) {
        if (ownerToken == null || ownerToken.isBlank()) {
            throw new ApiException(
                    HttpStatus.UNAUTHORIZED,
                    "owner_token_required",
                    "An owner token is required for this action."
            );
        }
        if (!credentials.isValidOwnerToken(ownerToken)) {
            throw new ApiException(
                    HttpStatus.BAD_REQUEST,
                    "invalid_owner_token",
                    "X-Owner-Token must be a 43-character URL-safe token."
            );
        }
        if (!credentials.matches(ownerToken, board.getOwnerTokenHash())) {
            throw new ApiException(
                    HttpStatus.FORBIDDEN,
                    "owner_token_invalid",
                    "The owner token is invalid."
            );
        }
    }

    private BoardResponse toResponse(Board board) {
        return new BoardResponse(
                board.getId(),
                board.getTitle(),
                board.getDescription(),
                board.getShareCode(),
                board.getCreatedAt()
        );
    }

    private String requiredText(String value, String field) {
        String normalized = optionalText(value);
        if (normalized == null) {
            throw new ApiException(HttpStatus.BAD_REQUEST, "validation_failed", field + " must not be blank.");
        }
        return normalized;
    }

    private String optionalText(String value) {
        if (value == null) {
            return null;
        }
        String normalized = value.strip();
        return normalized.isBlank() ? null : normalized;
    }
}
