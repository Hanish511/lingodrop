package com.lingodrop.server.controller;

import java.time.Instant;

import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import com.lingodrop.server.dto.CasualRoomResponse;
import com.lingodrop.server.dto.RoomValidationResponse;
import com.lingodrop.server.service.CasualRoomService;
import com.lingodrop.server.service.RoomSessionRegistry;

@RestController 
@RequestMapping("/api/v1/rooms/casual")
public class CasualRoomController {

    private final CasualRoomService casualRoomService;
    private final RoomSessionRegistry registry;

    public CasualRoomController(CasualRoomService casualRoomService, RoomSessionRegistry registry){
        this.casualRoomService = casualRoomService;
        this.registry = registry;
    }

    @PostMapping
    public ResponseEntity<CasualRoomResponse> createCasualRoom(){
        String code = casualRoomService.generateRoomCode();
        return ResponseEntity.status(HttpStatus.CREATED)
                    .body(new CasualRoomResponse(code, Instant.now()));
    }   

    @GetMapping("/{roomCode}/validate")
    public ResponseEntity<RoomValidationResponse> validateRoom(@PathVariable String roomCode){
        boolean isValid = casualRoomService.validateRoom(roomCode);
        int activeCount = registry.getParticipants(roomCode).size();
        return ResponseEntity.ok(new RoomValidationResponse(roomCode, isValid, activeCount));
    }
}
