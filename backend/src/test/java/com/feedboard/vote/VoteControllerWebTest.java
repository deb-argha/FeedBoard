package com.feedboard.vote;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.context.annotation.ComponentScan;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.context.annotation.FilterType;
import com.feedboard.common.security.ApiAbuseControlFilter;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@WebMvcTest(
        controllers = VoteController.class,
        excludeFilters = @ComponentScan.Filter(
                type = FilterType.ASSIGNABLE_TYPE,
                classes = ApiAbuseControlFilter.class
        )
)
class VoteControllerWebTest {
    private static final String SHARE_CODE = "web-test-share-code";
    private static final long POST_ID = 47L;
    private static final String VOTER_KEY = "web-test-voter-key-012345";

    @Autowired
    private MockMvc mvc;
    @MockitoBean
    private VoteService votes;

    @Test
    void postVoteRouteUsesVoterHeaderAndReturnsVoteState() throws Exception {
        when(votes.add(SHARE_CODE, POST_ID, VOTER_KEY))
                .thenReturn(new VoteResponse(POST_ID, 1, true));

        mvc.perform(post("/api/v1/boards/{shareCode}/posts/{postId}/votes", SHARE_CODE, POST_ID)
                        .header("X-Voter-Key", VOTER_KEY))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.voteCount").value(1))
                .andExpect(jsonPath("$.voted").value(true));

        verify(votes).add(SHARE_CODE, POST_ID, VOTER_KEY);
    }

    @Test
    void deleteVoteRouteRemovesVoteForTheVoterHeader() throws Exception {
        when(votes.remove(SHARE_CODE, POST_ID, VOTER_KEY))
                .thenReturn(new VoteResponse(POST_ID, 0, false));

        mvc.perform(delete("/api/v1/boards/{shareCode}/posts/{postId}/votes", SHARE_CODE, POST_ID)
                        .header("X-Voter-Key", VOTER_KEY))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.voteCount").value(0))
                .andExpect(jsonPath("$.voted").value(false));

        verify(votes).remove(SHARE_CODE, POST_ID, VOTER_KEY);
    }
}
