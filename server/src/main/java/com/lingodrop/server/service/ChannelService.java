package com.lingodrop.server.service;

import java.util.List;
import java.util.UUID;

import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Slice;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.lingodrop.server.dto.ChannelResponse;
import com.lingodrop.server.dto.ChatMessageHistoryResponse;
import com.lingodrop.server.dto.CreateChannelRequest;
import com.lingodrop.server.model.Channel;
import com.lingodrop.server.model.User;
import com.lingodrop.server.repository.ChannelRepository;
import com.lingodrop.server.repository.MessageRepository;
import com.lingodrop.server.repository.UserRepository;

@Service 
public class ChannelService {

    private final ChannelRepository channelRepository;
    private final UserRepository userRepository;
    private final MessageRepository messageRepository;

    public ChannelService(ChannelRepository channelRepository, UserRepository userRepository, MessageRepository messageRepository){
        this.channelRepository = channelRepository;
        this.userRepository = userRepository;
        this.messageRepository = messageRepository;
    }

    @Transactional 
    public ChannelResponse createChannel(CreateChannelRequest request){
        User creator = null;
        if(request.createdBy() != null){
            creator = userRepository.findById(request.createdBy())
                                .orElseThrow(() -> new IllegalArgumentException("Creator user not found"));
        }

        Channel channel = new Channel(request.name(), creator, request.isPrivate());
        Channel saved = channelRepository.save(channel);

        UUID creatorId = saved.getCreatedBy() != null ? saved.getCreatedBy().getId() : null;
        return new ChannelResponse(saved.getId(), saved.getName(), creatorId, saved.isPrivate(), saved.getCreatedAt());
    }

    @Transactional(readOnly = true)
    public List<ChannelResponse> getPublicChannels(){
        return channelRepository.findByIsPrivate(false).stream()
                        .map(ch -> new ChannelResponse(
                                ch.getId(),
                                ch.getName(),
                                ch.getCreatedBy() != null ? ch.getCreatedBy().getId() : null,
                                ch.isPrivate(),
                                ch.getCreatedAt()))
                        .toList();
    }

    @Transactional(readOnly = true)
    public Slice<ChatMessageHistoryResponse> getChannelMessageHistory(UUID channelId, int page, int size){
        PageRequest pageRequest = PageRequest.of(page, size, Sort.by(Sort.Direction.DESC, "createdAt"));
        return messageRepository.findByChannelId(channelId, pageRequest)
                .map(msg -> new ChatMessageHistoryResponse(
                            msg.getId(),
                            msg.getSender().getId(),
                            msg.getSender().getUsername(),
                            msg.getOriginalText(),
                            msg.getSourceLanguage(),
                            msg.getCreatedAt()
                        )
                    );
    }
}
