package com.lingodrop.server.service;

import java.util.List;
import java.util.Map;
import java.util.Optional;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import com.lingodrop.server.dto.RoomParticipant;

import static org.assertj.core.api.Assertions.assertThat;

public class RoomSessionRegistryTest {

    private RoomSessionRegistry registry;

    @BeforeEach 
    void setUp(){
        registry = new RoomSessionRegistry();
    }

    @Test 
    void shouldAddParticipantsAndGroupSubscribersByLanguageExcludingSender(){
        String roomCode = "123456";
        RoomParticipant alice = new RoomParticipant("sess-alice", "Alice", "en");
        RoomParticipant xolo = new RoomParticipant("sess-xolo", "Xolo", "es");
        RoomParticipant peter = new RoomParticipant("sess-perter", "Peter", "es");
        RoomParticipant kento = new RoomParticipant("sess-kento", "Kento", "ja");

        registry.addParticipant(roomCode, alice);
        registry.addParticipant(roomCode, xolo);
        registry.addParticipant(roomCode, peter);
        registry.addParticipant(roomCode, kento);

        Map<String, List<RoomParticipant>> groups = registry.getSubscribersByLanguage(roomCode, "sess-alice");

        assertThat(groups).hasSize(2);
        assertThat(groups.get("es")).extracting(RoomParticipant::username)
                                        .containsExactlyInAnyOrder("Xolo", "Peter");
        assertThat(groups.get("ja")).extracting(RoomParticipant::username)
                                        .containsExactly("Kento");
        
        assertThat(groups.containsKey("en")).isFalse();
    }

    @Test
    void shouldUpdateParticipantLanguageDynamically(){
        String roomCode = "123456";
        RoomParticipant xolo = new RoomParticipant("sess-xolo", "Xolo", "es");
        registry.addParticipant(roomCode, xolo);

        boolean updated = registry.updateParticipantLanguage("sess-xolo", "fr");
        assertThat(updated).isTrue();

        List<RoomParticipant> participants = registry.getParticipants(roomCode);
        assertThat(participants).hasSize(1);
        assertThat(participants.get(0).preferredLanguage()).isEqualTo("fr");
    }

    @Test 
    void shouldRemoveParticipantBySessionId(){
        String roomCode = "123456";
        RoomParticipant xolo = new RoomParticipant("sess-xolo", "Xolo", "es");
        RoomParticipant alice = new RoomParticipant("sess-alice", "Alice", "en");
        
        registry.addParticipant(roomCode, xolo);
        registry.addParticipant(roomCode, alice);

        Optional<RoomSessionRegistry.EvictionResult> eviction = registry.removeParticipant("sess-xolo");

        assertThat(eviction).isPresent();
        assertThat(eviction.get().roomCode()).isEqualTo(roomCode);
        assertThat(eviction.get().participant().username()).isEqualTo("Xolo");

        assertThat(registry.getParticipants(roomCode)).hasSize(1);
    }

    @Test 
    void shouldDestroyRoomWhenLastParticipantLeaves(){
        String roomCode = "123456";
        RoomParticipant xolo = new RoomParticipant("sess-xolo", "Xolo", "es");
        registry.addParticipant(roomCode, xolo);
        assertThat(registry.getActiveRoomCount()).isEqualTo(1);

        registry.removeParticipant("sess-xolo");

        assertThat(registry.getActiveRoomCount()).isEqualTo(0);
        assertThat(registry.getParticipants(roomCode)).isEmpty();
    }
}
