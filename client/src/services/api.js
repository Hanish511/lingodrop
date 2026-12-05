const BASE_URL = '/api/v1';

export const api = {
  // Casual Mode
  createCasualRoom: async () => {
    const res = await fetch(`${BASE_URL}/rooms/casual`, { method: 'POST' });
    if (!res.ok) throw new Error('Failed to create room');
    return res.json();
  },

  validateCasualRoom: async (roomCode) => {
    const res = await fetch(`${BASE_URL}/rooms/casual/${roomCode}/validate`);
    if (!res.ok) throw new Error('Invalid room code');
    return res.json();
  },

  // Ranked Mode (Auth)
  register: async (username, password, nativeLanguage) => {
    const res = await fetch(`${BASE_URL}/auth/register`, {
      method: 'POST',
      headers: { 'Content-Type': 'application/json' },
      body: JSON.stringify({ username, password, nativeLanguage }),
    });
    const data = await res.json();
    if (!res.ok) throw new Error(data.message || 'Registration failed');
    return data;
  },

  login: async (username, password) => {
    const res = await fetch(`${BASE_URL}/auth/login`, {
      method: 'POST',
      headers: { 'Content-Type': 'application/json' },
      body: JSON.stringify({ username, password }),
    });
    const data = await res.json();
    if (!res.ok) throw new Error(data.message || 'Invalid credentials');
    return data;
  },

  // Ranked Mode (Channels)
  getPublicChannels: async () => {
    const res = await fetch(`${BASE_URL}/channels`);
    if (!res.ok) throw new Error('Failed to fetch channels');
    return res.json();
  },

  getUserChannels: async (userId) => {
    const res = await fetch(`${BASE_URL}/channels/user/${userId}`);
    if (!res.ok) throw new Error('Failed to fetch your channels');
    return res.json();
  },

  joinChannel: async (channelId, userId) => {
    const res = await fetch(`${BASE_URL}/channels/${channelId}/join?userId=${userId}`, {
      method: 'POST',
    });
    const data = await res.json();
    if (!res.ok) throw new Error(data.message || 'Failed to join channel');
    return data;
  },

  createChannel: async (name, createdBy, isPrivate = false) => {
    const res = await fetch(`${BASE_URL}/channels`, {
      method: 'POST',
      headers: { 'Content-Type': 'application/json' },
      body: JSON.stringify({ name, createdBy, isPrivate }),
    });
    if (!res.ok) throw new Error('Failed to create channel');
    return res.json();
  },

  getChannelHistory: async (channelId, page = 0, size = 20) => {
    const res = await fetch(`${BASE_URL}/channels/${channelId}/messages?page=${page}&size=${size}`);
    if (!res.ok) throw new Error('Failed to load history');
    return res.json();
  },
};