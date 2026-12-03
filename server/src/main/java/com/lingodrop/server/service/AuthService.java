package com.lingodrop.server.service;

import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.lingodrop.server.dto.AuthResponse;
import com.lingodrop.server.dto.LoginRequest;
import com.lingodrop.server.dto.RegisterRequest;
import com.lingodrop.server.model.User;
import com.lingodrop.server.repository.UserRepository;

@Service 
public class AuthService {

    private final UserRepository userRepository;
    private final PasswordEncoder passwordEncoder;

    public AuthService(UserRepository userRepository, PasswordEncoder passwordEncoder) {
        this.userRepository = userRepository;
        this.passwordEncoder = passwordEncoder;
    }

    @Transactional
    public AuthResponse register(RegisterRequest request){
        if(userRepository.findByUsername(request.username()).isPresent()){
            throw new IllegalArgumentException("Username is already taken");
        }

        String hashedPassword = passwordEncoder.encode(request.password());
        User user = new User(request.username(), hashedPassword, request.nativeLanguage().toLowerCase());
        User savedUser = userRepository.save(user);
        
        return new AuthResponse(savedUser.getId(), savedUser.getUsername(), savedUser.getNativeLanguage());
    }

    @Transactional(readOnly = true)
    public AuthResponse login(LoginRequest request){
        User user = userRepository.findByUsername(request.username())
                                .orElseThrow(() -> new IllegalArgumentException("Invalid username or password"));
        
        if(!passwordEncoder.matches(request.password(), user.getPasswordHash())){
            throw new IllegalArgumentException("Invalid username or password");
        }

        return new AuthResponse(user.getId(), user.getUsername(), user.getNativeLanguage());
    }
}
