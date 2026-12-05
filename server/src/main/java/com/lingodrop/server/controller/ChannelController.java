package com.lingodrop.server.controller;

import java.util.List;
import java.util.UUID;

import org.springframework.data.domain.Slice;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import com.lingodrop.server.dto.ChannelResponse;
import com.lingodrop.server.dto.ChatMessageHistoryResponse;
import com.lingodrop.server.dto.CreateChannelRequest;
import com.lingodrop.server.service.ChannelService;
import jakarta.validation.Valid;

@RestController
@RequestMapping("/api/v1/channels")
public class ChannelController {

    private final ChannelService channelService;

    public ChannelController(ChannelService channelService) {
        this.channelService = channelService;
    }

    @PostMapping
    public ResponseEntity<ChannelResponse> createChannel(@Valid @RequestBody CreateChannelRequest request) {
        ChannelResponse response = channelService.createChannel(request);
        return ResponseEntity.status(HttpStatus.CREATED).body(response);
    }

    @PostMapping("/{channelId}/join")
    public ResponseEntity<ChannelResponse> joinChannel(
            @PathVariable UUID channelId,
            @RequestParam UUID userId) {
        ChannelResponse response = channelService.joinChannel(channelId, userId);
        return ResponseEntity.ok(response);
    }

    @GetMapping
    public ResponseEntity<List<ChannelResponse>> getPublicChannels() {
        return ResponseEntity.ok(channelService.getPublicChannels());
    }

    @GetMapping("/user/{userId}")
    public ResponseEntity<List<ChannelResponse>> getUserChannels(@PathVariable UUID userId) {
        return ResponseEntity.ok(channelService.getUserJoinedChannels(userId));
    }

    @GetMapping("/{channelId}/messages")
    public ResponseEntity<Slice<ChatMessageHistoryResponse>> getChannelMessages(
            @PathVariable UUID channelId,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "20") int size) {
        return ResponseEntity.ok(channelService.getChannelMessageHistory(channelId, page, size));
    }
}