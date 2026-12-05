import { useEffect, useRef, useState, useCallback } from 'react';
import { Client } from '@stomp/stompjs';
import SockJS from 'sockjs-client';

export function useWebSocketChat({ roomCode, username, initialLanguage }) {
  const [messages, setMessages] = useState([]);
  const [participants, setParticipants] = useState([]);
  const [connectionStatus, setConnectionStatus] = useState('CONNECTING'); // 'CONNECTED' | 'DISCONNECTED'
  const [currentLanguage, setCurrentLanguage] = useState(initialLanguage.toLowerCase());

  const stompClientRef = useRef(null);
  const langSubRef = useRef(null);

  useEffect(() => {
    const socket = new SockJS('/ws');
    const client = new Client({
      webSocketFactory: () => socket,
      reconnectDelay: 5000,
      debug: (str) => {
        // Disabled in production for clean console
      },
    });

    client.onConnect = () => {
      setConnectionStatus('CONNECTED');

      // 1. Subscribe to Room Presence Events (Joins, Leaves, Language Switches)
      client.subscribe(`/topic/room/${roomCode}/events`, (frame) => {
        const event = JSON.parse(frame.body);
        if (event.activeParticipants) {
          setParticipants(event.activeParticipants);
        }
      });

      // 2. Subscribe to Localized Language Topic
      subscribeToLanguageTopic(client, currentLanguage);

      // 3. Send JOIN frame to register in RoomSessionRegistry
      client.publish({
        destination: `/app/chat.join/${roomCode}`,
        body: JSON.stringify({
          username,
          preferredLanguage: currentLanguage,
        }),
      });
    };

    client.onDisconnect = () => {
      setConnectionStatus('DISCONNECTED');
    };

    client.activate();
    stompClientRef.current = client;

    return () => {
      if (client.active) {
        client.deactivate();
      }
    };
  }, [roomCode, username]);

  // Helper to cleanly switch STOMP language subscriptions
  const subscribeToLanguageTopic = (client, lang) => {
    if (langSubRef.current) {
      langSubRef.current.unsubscribe();
    }
    const sub = client.subscribe(`/topic/room/${roomCode}/${lang.toLowerCase()}`, (frame) => {
      const msg = JSON.parse(frame.body);
      setMessages((prev) => [...prev, msg]);
    });
    langSubRef.current = sub;
  };

  // Dynamic Language Switch mid-session
  const switchLanguage = useCallback((newLang) => {
    const normalized = newLang.toLowerCase();
    setCurrentLanguage(normalized);

    const client = stompClientRef.current;
    if (client && client.connected) {
      // Unsubscribe old, subscribe new
      subscribeToLanguageTopic(client, normalized);

      // Notify backend to update in-memory session registry
      client.publish({
        destination: `/app/chat.switch-language/${roomCode}`,
        body: JSON.stringify({ newLanguage: normalized }),
      });
    }
  }, [roomCode]);

  // Send Message
  const sendMessage = useCallback((text) => {
    const client = stompClientRef.current;
    if (client && client.connected && text.trim()) {
      client.publish({
        destination: `/app/chat.send/${roomCode}`,
        body: JSON.stringify({
          senderUsername: username,
          originalText: text.trim(),
          sourceLanguage: currentLanguage,
        }),
      });
    }
  }, [roomCode, username, currentLanguage]);

  return {
    messages,
    participants,
    connectionStatus,
    currentLanguage,
    sendMessage,
    switchLanguage,
  };
}