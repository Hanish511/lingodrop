package com.lingodrop.server.controller;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.time.OffsetDateTime;
import java.util.List;
import java.util.UUID;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.http.MediaType;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

import com.lingodrop.server.dto.ChannelResponse;
import com.lingodrop.server.service.ChannelService;

@WebMvcTest(ChannelController.class)
public class ChannelControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @MockitoBean
    private ChannelService channelService;

    @Test
    void shouldCreateChannelSuccessfully() throws Exception {
        UUID channelId = UUID.randomUUID();
        when(channelService.createChannel(any())).thenReturn(new ChannelResponse(channelId, "Gaming Lounge", null, false, OffsetDateTime.now()));

        String payload = """
            {
                "name": "Gaming Lounge",
                "isPrivate": false
            }
        """;

        mockMvc.perform(post("/api/v1/channels")
                    .contentType(MediaType.APPLICATION_JSON)
                    .content(payload))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.name").value("Gaming Lounge"))
                .andExpect(jsonPath("$.isPrivate").value(false));
    }

    @Test
    void shouldReturnPublicChannels() throws Exception {
        when(channelService.getPublicChannels()).thenReturn(List.of(
                new ChannelResponse(UUID.randomUUID(), "General", null, false, OffsetDateTime.now())
        ));

        mockMvc.perform(get("/api/v1/channels"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].name").value("General"));
    }

    @Test
    void shouldJoinChannelViaInvite() throws Exception {
        UUID channelId = UUID.randomUUID();
        UUID userId = UUID.randomUUID();
        when(channelService.joinChannel(channelId, userId)).thenReturn(
                new ChannelResponse(channelId, "Secret Room", userId, true, OffsetDateTime.now())
        );

        mockMvc.perform(post("/api/v1/channels/" + channelId + "/join?userId=" + userId))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.name").value("Secret Room"))
                .andExpect(jsonPath("$.isPrivate").value(true));
    }
}
