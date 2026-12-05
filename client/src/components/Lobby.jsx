import React, { useState, useEffect } from 'react';
import { SUPPORTED_LANGUAGES } from '../constants/languages';
import { api } from '../services/api';
import { Sparkles, ArrowRight, Lock, Globe, Hash, Plus, Link as LinkIcon } from 'lucide-react';

export default function Lobby({ onJoinRoom, user, onAuthSuccess, onLogout }) {
  const [activeTab, setActiveTab] = useState('casual'); // 'casual' | 'ranked'
  
  // Casual State
  const [casualUsername, setCasualUsername] = useState('');
  const [casualLanguage, setCasualLanguage] = useState('en');
  const [roomCodeInput, setRoomCodeInput] = useState('');
  const [isGenerating, setIsGenerating] = useState(false);
  const [error, setError] = useState('');

  // Ranked State
  const [authMode, setAuthMode] = useState('login'); // 'login' | 'register'
  const [authUsername, setAuthUsername] = useState('');
  const [authPassword, setAuthPassword] = useState('');
  const [authLanguage, setAuthLanguage] = useState('en');
  const [myChannels, setMyChannels] = useState([]);
  const [publicChannels, setPublicChannels] = useState([]);
  const [newChannelName, setNewChannelName] = useState('');
  const [isPrivateChannel, setIsPrivateChannel] = useState(false);
  const [isCreatingChannel, setIsCreatingChannel] = useState(false);
  const [inviteInput, setInviteInput] = useState('');

  // Handle direct URL invite links (e.g. ?invite=UUID)
  useEffect(() => {
    const params = new URLSearchParams(window.location.search);
    const inviteParam = params.get('invite');
    if (inviteParam) {
      setInviteInput(inviteParam);
      setActiveTab('ranked');
    }
  }, []);

  useEffect(() => {
    if (user && activeTab === 'ranked') {
      loadAllChannels();
    }
  }, [user, activeTab]);

  const loadAllChannels = async () => {
    try {
      const [userChs, pubChs] = await Promise.all([
        api.getUserChannels(user.id),
        api.getPublicChannels(),
      ]);
      setMyChannels(userChs);
      setPublicChannels(pubChs);
    } catch (err) {
      setError('Failed to load channels');
    }
  };

  const handleCreateCasual = async () => {
    if (!casualUsername.trim()) {
      setError('Please enter your name');
      return;
    }
    setError('');
    setIsGenerating(true);
    try {
      const res = await api.createCasualRoom();
      onJoinRoom({
        roomCode: res.roomCode,
        username: casualUsername.trim(),
        language: casualLanguage,
        isChannel: false,
      });
    } catch (err) {
      setError('Could not generate room. Ensure server is running.');
    } finally {
      setIsGenerating(false);
    }
  };

  const handleJoinCasual = async (e) => {
    e.preventDefault();
    if (!casualUsername.trim()) {
      setError('Please enter your name');
      return;
    }
    if (!roomCodeInput.trim() || roomCodeInput.length !== 6) {
      setError('Please enter a valid 6-digit room code');
      return;
    }
    setError('');
    try {
      const res = await api.validateCasualRoom(roomCodeInput.trim());
      if (res.isValid) {
        onJoinRoom({
          roomCode: roomCodeInput.trim(),
          username: casualUsername.trim(),
          language: casualLanguage,
          isChannel: false,
        });
      } else {
        setError('Room code is invalid');
      }
    } catch (err) {
      setError('Room not found or server offline');
    }
  };

  const handleAuthSubmit = async (e) => {
    e.preventDefault();
    setError('');
    try {
      if (authMode === 'register') {
        const res = await api.register(authUsername, authPassword, authLanguage);
        onAuthSuccess(res);
      } else {
        const res = await api.login(authUsername, authPassword);
        onAuthSuccess(res);
      }
    } catch (err) {
      setError(err.message);
    }
  };

  const handleCreateChannel = async (e) => {
    e.preventDefault();
    if (!newChannelName.trim()) return;
    try {
      await api.createChannel(newChannelName.trim(), user.id, isPrivateChannel);
      setNewChannelName('');
      setIsPrivateChannel(false);
      setIsCreatingChannel(false);
      loadAllChannels();
    } catch (err) {
      setError(err.message);
    }
  };

  const handleJoinViaInvite = async (e) => {
    e.preventDefault();
    if (!inviteInput.trim()) return;
    try {
      // Strip out URL if user pasted full URL (e.g., http://localhost:5173/?invite=UUID)
      const cleanId = inviteInput.includes('invite=')
        ? inviteInput.split('invite=')[1].split('&')[0]
        : inviteInput.trim();

      const joined = await api.joinChannel(cleanId, user.id);
      setInviteInput('');
      loadAllChannels();
      onJoinRoom({
        roomCode: joined.id,
        channelName: joined.name,
        username: user.username,
        language: user.nativeLanguage,
        isChannel: true,
        isPrivate: joined.isPrivate,
      });
    } catch (err) {
      setError('Could not join private channel. Verify invite link/ID.');
    }
  };

  return (
    <div className="min-h-screen bg-[#0d0f12] text-[#e6e8eb] flex flex-col justify-center items-center p-4 selection:bg-neutral-800">
      {/* Brand Header */}
      <div className="w-full max-w-md text-center mb-8">
        <div className="inline-flex items-center gap-2 px-3 py-1 rounded-full bg-[#16181d] border border-[#23272f] text-xs font-medium text-neutral-400 mb-3">
          <Globe className="w-3.5 h-3.5 text-indigo-400" />
          <span>Real-Time Cross-Lingual Studio</span>
        </div>
        <h1 className="text-3xl font-semibold tracking-tight text-white mb-2">LingoDrop</h1>
        <p className="text-sm text-neutral-400">Speak in your language. Everyone reads in theirs.</p>
      </div>

      {/* Main Card */}
      <div className="w-full max-w-md bg-[#16181d] border border-[#23272f] rounded-xl shadow-2xl p-6">
        {/* Mode Selector Tabs */}
        <div className="flex bg-[#0f1115] p-1 rounded-lg border border-[#1e2229] mb-6">
          <button
            onClick={() => { setActiveTab('casual'); setError(''); }}
            className={`flex-1 py-1.5 text-xs font-medium rounded-md transition-all ${
              activeTab === 'casual'
                ? 'bg-[#23272f] text-white shadow-sm'
                : 'text-neutral-400 hover:text-neutral-200'
            }`}
          >
            Casual (No Login)
          </button>
          <button
            onClick={() => { setActiveTab('ranked'); setError(''); }}
            className={`flex-1 py-1.5 text-xs font-medium rounded-md transition-all ${
              activeTab === 'ranked'
                ? 'bg-[#23272f] text-white shadow-sm'
                : 'text-neutral-400 hover:text-neutral-200'
            }`}
          >
            Ranked Channels {user && '• Active'}
          </button>
        </div>

        {error && (
          <div className="mb-4 px-3 py-2 bg-red-950/40 border border-red-900/50 rounded-lg text-xs text-red-300">
            {error}
          </div>
        )}

        {/* ================= CASUAL MODE ================= */}
        {activeTab === 'casual' && (
          <div className="space-y-4">
            <div>
              <label className="block text-xs font-medium text-neutral-400 mb-1.5">Your Display Name</label>
              <input
                type="text"
                placeholder="e.g. Alex"
                value={casualUsername}
                onChange={(e) => setCasualUsername(e.target.value)}
                className="w-full bg-[#0f1115] border border-[#23272f] rounded-lg px-3 py-2 text-sm text-white placeholder-neutral-600 focus:outline-none focus:border-neutral-500 transition-colors"
              />
            </div>

            <div>
              <label className="block text-xs font-medium text-neutral-400 mb-1.5">Native Reading Language</label>
              <select
                value={casualLanguage}
                onChange={(e) => setCasualLanguage(e.target.value)}
                className="w-full bg-[#0f1115] border border-[#23272f] rounded-lg px-3 py-2 text-sm text-white focus:outline-none focus:border-neutral-500 transition-colors"
              >
                {SUPPORTED_LANGUAGES.map((lang) => (
                  <option key={lang.code} value={lang.code}>
                    {lang.flag} {lang.name}
                  </option>
                ))}
              </select>
            </div>

            <div className="pt-2 border-t border-[#23272f] space-y-3">
              <button
                type="button"
                onClick={handleCreateCasual}
                disabled={isGenerating}
                className="w-full bg-white hover:bg-neutral-100 text-black text-xs font-semibold py-2.5 rounded-lg transition-colors flex items-center justify-center gap-2 shadow"
              >
                <Sparkles className="w-3.5 h-3.5" />
                <span>{isGenerating ? 'Spinning Up...' : 'Create Instant 6-Digit Room'}</span>
              </button>

              <div className="relative flex py-1 items-center">
                <div className="flex-grow border-t border-[#23272f]"></div>
                <span className="flex-shrink mx-3 text-[10px] text-neutral-500 uppercase tracking-wider">or join code</span>
                <div className="flex-grow border-t border-[#23272f]"></div>
              </div>

              <form onSubmit={handleJoinCasual} className="flex gap-2">
                <input
                  type="text"
                  maxLength={6}
                  placeholder="6-digit code"
                  value={roomCodeInput}
                  onChange={(e) => setRoomCodeInput(e.target.value)}
                  className="flex-1 bg-[#0f1115] border border-[#23272f] rounded-lg px-3 py-2 text-sm font-mono text-center tracking-widest text-white placeholder-neutral-600 focus:outline-none focus:border-neutral-500 transition-colors"
                />
                <button
                  type="submit"
                  className="bg-[#23272f] hover:bg-[#2d323c] text-white px-4 py-2 rounded-lg text-xs font-medium transition-colors flex items-center gap-1.5"
                >
                  <span>Join</span>
                  <ArrowRight className="w-3 h-3" />
                </button>
              </form>
            </div>
          </div>
        )}

        {/* ================= RANKED MODE ================= */}
        {activeTab === 'ranked' && (
          <div>
            {!user ? (
              /* Auth Form */
              <form onSubmit={handleAuthSubmit} className="space-y-4">
                <div className="flex justify-between items-center mb-1">
                  <span className="text-xs font-medium text-white">
                    {authMode === 'login' ? 'Sign in to account' : 'Create new account'}
                  </span>
                  <button
                    type="button"
                    onClick={() => { setAuthMode(authMode === 'login' ? 'register' : 'login'); setError(''); }}
                    className="text-xs text-neutral-400 hover:text-white underline underline-offset-4"
                  >
                    {authMode === 'login' ? 'Need an account?' : 'Already have one?'}
                  </button>
                </div>

                <div>
                  <label className="block text-xs font-medium text-neutral-400 mb-1.5">Username</label>
                  <input
                    type="text"
                    required
                    value={authUsername}
                    onChange={(e) => setAuthUsername(e.target.value)}
                    className="w-full bg-[#0f1115] border border-[#23272f] rounded-lg px-3 py-2 text-sm text-white placeholder-neutral-600 focus:outline-none focus:border-neutral-500"
                  />
                </div>

                <div>
                  <label className="block text-xs font-medium text-neutral-400 mb-1.5">Password</label>
                  <input
                    type="password"
                    required
                    value={authPassword}
                    onChange={(e) => setAuthPassword(e.target.value)}
                    className="w-full bg-[#0f1115] border border-[#23272f] rounded-lg px-3 py-2 text-sm text-white placeholder-neutral-600 focus:outline-none focus:border-neutral-500"
                  />
                </div>

                {authMode === 'register' && (
                  <div>
                    <label className="block text-xs font-medium text-neutral-400 mb-1.5">Native Language</label>
                    <select
                      value={authLanguage}
                      onChange={(e) => setAuthLanguage(e.target.value)}
                      className="w-full bg-[#0f1115] border border-[#23272f] rounded-lg px-3 py-2 text-sm text-white focus:outline-none focus:border-neutral-500"
                    >
                      {SUPPORTED_LANGUAGES.map((lang) => (
                        <option key={lang.code} value={lang.code}>
                          {lang.flag} {lang.name}
                        </option>
                      ))}
                    </select>
                  </div>
                )}

                <button
                  type="submit"
                  className="w-full bg-white hover:bg-neutral-100 text-black text-xs font-semibold py-2.5 rounded-lg transition-colors mt-2"
                >
                  {authMode === 'login' ? 'Sign In' : 'Create Account'}
                </button>
              </form>
            ) : (
              /* Channel Dashboard */
              <div className="space-y-4">
                <div className="flex justify-between items-center pb-3 border-b border-[#23272f]">
                  <div>
                    <p className="text-xs font-semibold text-white">{user.username}</p>
                    <p className="text-[10px] text-neutral-400 uppercase">Native: {user.nativeLanguage}</p>
                  </div>
                  <button
                    onClick={onLogout}
                    className="text-[11px] text-neutral-400 hover:text-red-400 transition-colors"
                  >
                    Logout
                  </button>
                </div>

                {/* Join Private Channel via Invite Link */}
                <form onSubmit={handleJoinViaInvite} className="flex gap-2">
                  <input
                    type="text"
                    placeholder="Paste invite link or Channel ID..."
                    value={inviteInput}
                    onChange={(e) => setInviteInput(e.target.value)}
                    className="flex-1 bg-[#0f1115] border border-[#23272f] rounded-lg px-3 py-1.5 text-xs text-white placeholder-neutral-600 focus:outline-none"
                  />
                  <button
                    type="submit"
                    className="bg-[#23272f] hover:bg-[#2e333d] text-white px-3 py-1.5 rounded-lg text-xs font-medium flex items-center gap-1"
                  >
                    <LinkIcon className="w-3 h-3" />
                    <span>Join</span>
                  </button>
                </form>

                {/* Header for Channels with "New" toggle */}
                <div className="flex justify-between items-center pt-2">
                  <span className="text-xs font-medium text-neutral-400 uppercase tracking-wider">My Channels</span>
                  <button
                    onClick={() => setIsCreatingChannel(!isCreatingChannel)}
                    className="text-xs text-neutral-300 hover:text-white flex items-center gap-1"
                  >
                    <Plus className="w-3.5 h-3.5" />
                    <span>New Channel</span>
                  </button>
                </div>

                {/* Channel Creator Modal / Input */}
                {isCreatingChannel && (
                  <form onSubmit={handleCreateChannel} className="space-y-2 p-3 bg-[#0f1115] border border-[#23272f] rounded-lg">
                    <input
                      type="text"
                      placeholder="Channel name..."
                      value={newChannelName}
                      onChange={(e) => setNewChannelName(e.target.value)}
                      className="w-full bg-[#16181d] border border-[#23272f] rounded-lg px-3 py-1.5 text-xs text-white placeholder-neutral-600 focus:outline-none"
                    />
                    <div className="flex items-center justify-between">
                      <label className="flex items-center gap-2 cursor-pointer text-xs text-neutral-400">
                        <input
                          type="checkbox"
                          checked={isPrivateChannel}
                          onChange={(e) => setIsPrivateChannel(e.target.checked)}
                          className="rounded bg-[#16181d] border-[#23272f] text-indigo-500 focus:ring-0"
                        />
                        <span className="flex items-center gap-1">
                          <Lock className="w-3 h-3 text-amber-400" />
                          <span>Private (Invite Only)</span>
                        </span>
                      </label>
                      <button
                        type="submit"
                        className="bg-white text-black px-3 py-1 rounded-md text-xs font-medium"
                      >
                        Create
                      </button>
                    </div>
                  </form>
                )}

                {/* Channels List */}
                <div className="space-y-1.5 max-h-56 overflow-y-auto">
                  {myChannels.length === 0 ? (
                    <p className="text-xs text-neutral-500 py-3 text-center">You haven't joined any channels yet.</p>
                  ) : (
                    myChannels.map((ch) => (
                      <button
                        key={ch.id}
                        onClick={() =>
                          onJoinRoom({
                            roomCode: ch.id,
                            channelName: ch.name,
                            username: user.username,
                            language: user.nativeLanguage,
                            isChannel: true,
                            isPrivate: ch.isPrivate,
                          })
                        }
                        className="w-full flex items-center justify-between p-2.5 rounded-lg bg-[#0f1115] hover:bg-[#1a1d24] border border-[#23272f] transition-all text-left group"
                      >
                        <div className="flex items-center gap-2">
                          {ch.isPrivate ? (
                            <Lock className="w-3.5 h-3.5 text-amber-400" />
                          ) : (
                            <Hash className="w-4 h-4 text-neutral-500 group-hover:text-white transition-colors" />
                          )}
                          <span className="text-xs font-medium text-neutral-200 group-hover:text-white">{ch.name}</span>
                        </div>
                        <ArrowRight className="w-3.5 h-3.5 text-neutral-600 group-hover:text-neutral-300" />
                      </button>
                    ))
                  )}
                </div>
              </div>
            )}
          </div>
        )}
      </div>
    </div>
  );
}