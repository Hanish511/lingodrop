package com.lingodrop.server.controller;

import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.util.Collections;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

import com.lingodrop.server.service.CasualRoomService;
import com.lingodrop.server.service.RoomSessionRegistry;

@WebMvcTest(CasualRoomController.class)
public class CasualRoomControllerTest {

    @Autowired 
    private MockMvc mockMvc;

    @MockitoBean 
    private CasualRoomService casualRoomService;

    @MockitoBean 
    private RoomSessionRegistry registry;

    @Test 
    void shouldCreateCasualRoomWith201CreatedAnd6DigitCode() throws Exception{
        when(casualRoomService.generateRoomCode()).thenReturn("482910");

        mockMvc.perform(post("/api/v1/rooms/casual"))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.roomCode").value("482910"))
                .andExpect(jsonPath("$.createdAt").exists());
    }

    @Test
    void shouldValidateCasualRoomSuccessfully() throws Exception{
        String roomCode = "482910";
        when(casualRoomService.validateRoom(roomCode)).thenReturn(true);
        when(registry.getParticipants(roomCode)).thenReturn(Collections.emptyList());

        mockMvc.perform(get("/api/v1/rooms/casual/" + roomCode + "/validate"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.roomCode").value(roomCode))
                .andExpect(jsonPath("$.isValid").value(true))
                .andExpect(jsonPath("$.activeParticipants").value(0));
    }
}
