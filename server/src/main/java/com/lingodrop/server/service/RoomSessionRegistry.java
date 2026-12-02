package com.lingodrop.server.service;

import java.util.Collections;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.concurrent.ConcurrentHashMap;
import java.util.stream.Collectors;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;

import com.lingodrop.server.dto.RoomParticipant;

@Service 
public class RoomSessionRegistry {

    private static final Logger log = LoggerFactory.getLogger(RoomSessionRegistry.class);

    private final ConcurrentHashMap<String, ConcurrentHashMap<String, RoomParticipant>> rooms = new ConcurrentHashMap<>();

    private final ConcurrentHashMap<String, String> sessionToRoomMap = new ConcurrentHashMap<>();

    public record EvictionResult(String roomCode, RoomParticipant participant){}

    public void addParticipant(String roomCode, RoomParticipant participant){
        rooms.computeIfAbsent(roomCode, k -> new ConcurrentHashMap<>())
            .put(participant.sessionId(), participant);
        sessionToRoomMap.put(participant.sessionId(), roomCode);

        log.info("User [{}] (session: {}) joined room [{}] with language [{}]", participant.username(), participant.sessionId(), roomCode, participant.preferredLanguage());
    }

    public boolean updateParticipantLanguage(String sessionId, String newLanguage){
        String roomCode = sessionToRoomMap.get(sessionId);
        if(roomCode == null){
            return false;
        }

        ConcurrentHashMap<String, RoomParticipant> participants = rooms.get(roomCode);
        if(participants == null){
            return false;
        }

        participants.computeIfPresent(sessionId, (k, oldParticipant) -> oldParticipant.withPreferredLanguage(newLanguage));

        log.info("User in session [{}] updated language to [{}] in room [{}]", sessionId, newLanguage, roomCode);

        return true;
    }

    public Optional<EvictionResult> removeParticipant(String sessionId){
        String roomCode = sessionToRoomMap.remove(sessionId);
        if(roomCode == null){
            return Optional.empty();
        }

        ConcurrentHashMap<String, RoomParticipant> participants = rooms.get(roomCode);
        if(participants == null){
            return Optional.empty();
        }

        RoomParticipant removed = participants.remove(sessionId);

        if(participants.isEmpty()){
            rooms.remove(roomCode);
            log.info("Room [{}] is now empty and has been destroyed from memory", roomCode);
        }

        return Optional.ofNullable(removed)
                    .map(p -> new EvictionResult(roomCode, p));
    }

    public Map<String, List<RoomParticipant>> getSubscribersByLanguage(String roomCode, String senderSessionId){
        ConcurrentHashMap<String, RoomParticipant> participants = rooms.get(roomCode);
        if(participants == null) {
            return Collections.emptyMap();
        }

        return participants.values().stream()
                .filter(p -> !p.sessionId().equals(senderSessionId))
                .collect(Collectors.groupingBy(RoomParticipant::preferredLanguage));
    }

    public List<RoomParticipant> getParticipants(String roomCode) {
        ConcurrentHashMap<String, RoomParticipant> participants = rooms.get(roomCode);
        if(participants == null){
            return Collections.emptyList();
        }
        return List.copyOf(participants.values());
    }

    public int getActiveRoomCount(){
        return rooms.size();
    }

}
