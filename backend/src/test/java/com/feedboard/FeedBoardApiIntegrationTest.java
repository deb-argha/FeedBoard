package com.feedboard;

import tools.jackson.databind.JsonNode;
import tools.jackson.databind.ObjectMapper;
import com.feedboard.post.PostService;
import com.feedboard.post.CreatePostRequest;
import com.feedboard.post.PostCategory;
import com.feedboard.post.PostRepository;
import com.feedboard.common.security.VoterKeyService;
import com.feedboard.vote.PostVote;
import com.feedboard.vote.PostVoteRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.messaging.simp.SimpMessagingTemplate;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.transaction.PlatformTransactionManager;
import org.springframework.transaction.support.TransactionTemplate;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.clearInvocations;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.MOCK, properties = {
        "spring.datasource.url=jdbc:h2:mem:feedboardtest;MODE=PostgreSQL;DB_CLOSE_DELAY=-1",
        "spring.datasource.driver-class-name=org.h2.Driver",
        "spring.datasource.username=sa",
        "spring.datasource.password=",
        "spring.jpa.hibernate.ddl-auto=create-drop",
        "spring.flyway.enabled=false"
})
@AutoConfigureMockMvc
class FeedBoardApiIntegrationTest {
    private static final String VOTER_KEY = "integration-voter-key-012345";
    private static final String OTHER_VOTER_KEY = "another-voter-key-0123456";
    private static final String INCORRECT_OWNER_TOKEN = "A".repeat(43);

    @Autowired
    private MockMvc mvc;
    @Autowired
    private ObjectMapper objectMapper;
    @Autowired
    private PostService posts;
    @Autowired
    private PostRepository postRepository;
    @Autowired
    private PostVoteRepository postVotes;
    @Autowired
    private VoterKeyService voterKeys;
    @Autowired
    private JdbcTemplate jdbc;
    @Autowired
    private PlatformTransactionManager transactionManager;
    @MockitoBean
    private SimpMessagingTemplate messaging;

    @BeforeEach
    void clearEventInvocations() {
        clearInvocations(messaging);
    }

    @Test
    void boardAndPostApiPersistsFiltersVotesAndEnforcesOwnerAuthorization() throws Exception {
        JsonNode board = createBoard("Integration board");
        String shareCode = board.get("shareCode").asText();
        String ownerToken = board.get("ownerToken").asText();

        mvc.perform(get("/api/v1/boards/{shareCode}", shareCode))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.title").value("Integration board"));
        JsonNode publicBoard = objectMapper.readTree(mvc.perform(get("/api/v1/boards/{shareCode}", shareCode))
                .andReturn().getResponse().getContentAsString());
        assertFalse(publicBoard.has("ownerToken"));
        assertFalse(publicBoard.has("ownerTokenHash"));

        long ideaId = createPost(shareCode, "An idea", "IDEA").get("id").asLong();
        long questionId = createPost(shareCode, "A question", "QUESTION").get("id").asLong();
        mvc.perform(get("/api/v1/boards/{shareCode}/posts", shareCode)
                        .queryParam("category", "IDEA")
                        .header("X-Voter-Key", VOTER_KEY))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].voted").value(false));
        mvc.perform(get("/api/v1/boards/{shareCode}/posts", shareCode)
                        .queryParam("category", "QUESTION")
                        .header("X-Voter-Key", VOTER_KEY))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(1))
                .andExpect(jsonPath("$[0].id").value(questionId));
        mvc.perform(get("/api/v1/boards/{shareCode}/posts", shareCode)
                        .queryParam("sort", "popular")
                        .queryParam("category", "IDEA")
                        .header("X-Voter-Key", VOTER_KEY))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(1))
                .andExpect(jsonPath("$[0].id").value(ideaId));

        var savedPost = postRepository.findByIdAndBoard_ShareCode(ideaId, shareCode).orElseThrow();
        String voterHash = voterKeys.hash(VOTER_KEY);
        postVotes.saveAndFlush(new PostVote(savedPost, voterHash));
        assertEquals(1L, postVotes.countByPost_Id(ideaId));
        assertEquals(1, jdbc.queryForObject("""
                select count(*)
                from information_schema.table_constraints
                where table_schema = 'PUBLIC'
                  and table_name = 'POST_VOTES'
                  and constraint_name = 'UK_POST_VOTES_POST_VOTER'
                  and constraint_type = 'UNIQUE'
                """, Integer.class));
        mvc.perform(get("/api/v1/boards/{shareCode}/posts", shareCode)
                        .queryParam("category", "IDEA")
                        .header("X-Voter-Key", VOTER_KEY))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].voted").value(true));
        mvc.perform(get("/api/v1/boards/{shareCode}/posts", shareCode)
                        .queryParam("category", "IDEA")
                        .header("X-Voter-Key", OTHER_VOTER_KEY))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].voted").value(false));

        Integer removedVotes = new TransactionTemplate(transactionManager)
                .execute(status -> postVotes.deleteByPost_IdAndVoterKeyHash(ideaId, voterHash));
        assertEquals(1, removedVotes);
        assertEquals(0L, postVotes.countByPost_Id(ideaId));
        mvc.perform(get("/api/v1/boards/{shareCode}/posts", shareCode)
                        .queryParam("category", "IDEA")
                        .header("X-Voter-Key", VOTER_KEY))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].voted").value(false));

        mvc.perform(delete("/api/v1/boards/{shareCode}/posts/{postId}", shareCode, questionId))
                .andExpect(status().isUnauthorized());
        mvc.perform(delete("/api/v1/boards/{shareCode}/posts/{postId}", shareCode, questionId)
                        .header("X-Owner-Token", INCORRECT_OWNER_TOKEN))
                .andExpect(status().isForbidden());
        mvc.perform(delete("/api/v1/boards/{shareCode}/posts/{postId}", shareCode, questionId)
                        .header("X-Owner-Token", ownerToken))
                .andExpect(status().isNoContent());
        mvc.perform(get("/api/v1/boards/{shareCode}/posts", shareCode)
                        .header("X-Voter-Key", VOTER_KEY))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(1));
        mvc.perform(delete("/api/v1/boards/{shareCode}/posts/{postId}", shareCode, ideaId)
                        .header("X-Owner-Token", ownerToken))
                .andExpect(status().isNoContent());

        mvc.perform(delete("/api/v1/boards/{shareCode}", shareCode)
                        .header("X-Owner-Token", INCORRECT_OWNER_TOKEN))
                .andExpect(status().isForbidden());
        mvc.perform(delete("/api/v1/boards/{shareCode}", shareCode)
                        .header("X-Owner-Token", ownerToken))
                .andExpect(status().isNoContent());
    }

    @Test
    void invalidCategoryReturnsBadRequest() throws Exception {
        JsonNode board = createBoard("Invalid category test");
        mvc.perform(get("/api/v1/boards/{shareCode}/posts", board.get("shareCode").asText())
                        .queryParam("category", "STORY")
                        .header("X-Voter-Key", VOTER_KEY))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code").value("invalid_category"));
    }

    @Test
    void publishesOnlyAfterTransactionCommit() throws Exception {
        JsonNode board = createBoard("Event test");
        String shareCode = board.get("shareCode").asText();
        mvc.perform(post("/api/v1/boards/{shareCode}/posts", shareCode)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"content\":\"Committed post\",\"category\":\"IDEA\"}"))
                .andExpect(status().isCreated());
        verify(messaging).convertAndSend(
                org.mockito.ArgumentMatchers.eq("/topic/boards/" + shareCode),
                (Object) any()
        );

        clearInvocations(messaging);
        new TransactionTemplate(transactionManager).executeWithoutResult(transactionStatus -> {
            posts.create(shareCode, new CreatePostRequest("Rolled back post", PostCategory.IDEA, null));
            transactionStatus.setRollbackOnly();
        });
        verify(messaging, never()).convertAndSend(anyString(), (Object) any());
    }

    private JsonNode createBoard(String title) throws Exception {
        MvcResult result = mvc.perform(post("/api/v1/boards")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(java.util.Map.of("title", title))))
                .andExpect(status().isCreated())
                .andReturn();
        return objectMapper.readTree(result.getResponse().getContentAsString());
    }

    private JsonNode createPost(String shareCode, String content, String category) throws Exception {
        MvcResult result = mvc.perform(post("/api/v1/boards/{shareCode}/posts", shareCode)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"content\":\"" + content + "\",\"category\":\"" + category + "\"}"))
                .andExpect(status().isCreated())
                .andReturn();
        return objectMapper.readTree(result.getResponse().getContentAsString());
    }
}
