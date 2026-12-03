package com.lingodrop.server.service;

import java.security.SecureRandom;

import org.springframework.stereotype.Service;

@Service 
public class CasualRoomService {

    private static final SecureRandom RANDOM = new SecureRandom();
    private static final int MIN_CODE = 100000;
    private static final int MAX_CODE = 999999;

    private final RoomSessionRegistry registry;

    public CasualRoomService(RoomSessionRegistry registry){
        this.registry = registry;
    }

    public String generateRoomCode() {
        int code = MIN_CODE + RANDOM.nextInt(MAX_CODE - MIN_CODE + 1);
        return String.valueOf(code);
    }

    public boolean validateRoom(String roomCode){
        if(roomCode == null || !roomCode.matches("^\\d{6}$")){
            return false;
        }
        return true;
    }
}
