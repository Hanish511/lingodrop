import React, { useState, useRef, useEffect } from 'react';
import { useWebSocketChat } from '../hooks/useWebSocketChat';
import { SUPPORTED_LANGUAGES } from '../constants/languages';
import { api } from '../services/api';
import {
  Send,
  Users,
  Copy,
  Check,
  LogOut,
  Globe,
  Radio,
  ChevronRight,
  Lock,
  Hash
} from 'lucide-react';

export default function ChatStudio({ session, onLeave }) {
  const {
    messages,
    participants,
    connectionStatus,
    currentLanguage,
    sendMessage,
    switchLanguage,
  } = useWebSocketChat({
    roomCode: session.roomCode,
    username: session.username,
    initialLanguage: session.language,
  });

  const [inputText, setInputText] = useState('');
  const [copied, setCopied] = useState(false);
  const [showParticipants, setShowParticipants] = useState(false);
  const [showOriginalMap, setShowOriginalMap] = useState({});
  const [historyMessages, setHistoryMessages] = useState([]);
  const messagesEndRef = useRef(null);

  // Load past logs if it's a persistent ranked channel
  useEffect(() => {
    if (session.isChannel) {
      api.getChannelHistory(session.roomCode, 0, 30)
        .then((data) => {
          if (data.content) {
            // Reverse so oldest messages are at the top
            setHistoryMessages(data.content.reverse());
          }
        })
        .catch(console.error);
    }
  }, [session]);

  // Smooth scroll to bottom on new messages
  useEffect(() => {
    messagesEndRef.current?.scrollIntoView({ behavior: 'smooth' });
  }, [messages, historyMessages]);

  const handleSend = (e) => {
    e.preventDefault();
    if (!inputText.trim()) return;
    sendMessage(inputText);
    setInputText('');
  };

  const copyInviteOrCode = () => {
    // If it's a channel, copy the full shareable invite link; if casual, copy the 6-digit code
    const shareText = session.isChannel
      ? `${window.location.origin}?invite=${session.roomCode}`
      : session.roomCode;

    navigator.clipboard.writeText(shareText);
    setCopied(true);
    setTimeout(() => setCopied(false), 2000);
  };

  const toggleOriginal = (idx) => {
    setShowOriginalMap((prev) => ({ ...prev, [idx]: !prev[idx] }));
  };

  const currentLangObj = SUPPORTED_LANGUAGES.find((l) => l.code === currentLanguage) || {
    name: currentLanguage.toUpperCase(),
    flag: '🌐',
  };

  return (
    <div className="flex h-screen bg-[#0d0f12] text-[#e6e8eb]">
      {/* Main Studio Area */}
      <div className="flex-1 flex flex-col h-full overflow-hidden">
        {/* Notion-Style Clean Navigation Header */}
        <header className="h-14 border-b border-[#23272f] bg-[#16181d] px-4 flex items-center justify-between z-10">
          <div className="flex items-center gap-3">
            {/* Room / Channel Identification Badge */}
            <div className="flex items-center gap-1.5 bg-[#0f1115] border border-[#23272f] px-2.5 py-1 rounded-md">
              {session.isChannel && session.isPrivate ? (
                <Lock className="w-3.5 h-3.5 text-amber-400" />
              ) : session.isChannel ? (
                <Hash className="w-3.5 h-3.5 text-neutral-400" />
              ) : (
                <span className="text-[11px] text-neutral-400 font-medium">Room:</span>
              )}

              <span className="text-xs font-mono font-semibold text-white">
                {session.channelName || session.roomCode}
              </span>

              {/* Copy Button (Invite Link or Code) */}
              <button
                onClick={copyInviteOrCode}
                title={session.isChannel ? 'Copy Shareable Invite Link' : 'Copy Room Code'}
                className="ml-1 flex items-center gap-1 text-neutral-400 hover:text-white transition-colors"
              >
                {copied ? (
                  <Check className="w-3.5 h-3.5 text-emerald-400" />
                ) : (
                  <Copy className="w-3.5 h-3.5" />
                )}
                <span className="text-[10px] text-neutral-400 font-sans font-normal ml-0.5">
                  {copied ? (
                    <span className="text-emerald-400">Copied!</span>
                  ) : session.isChannel ? (
                    'Copy Link'
                  ) : (
                    'Copy'
                  )}
                </span>
              </button>
            </div>

            {/* Connection Status Pill */}
            <div className="flex items-center gap-1.5 text-[11px] text-neutral-400">
              <Radio
                className={`w-3 h-3 ${
                  connectionStatus === 'CONNECTED' ? 'text-emerald-400' : 'text-amber-400 animate-pulse'
                }`}
              />
              <span className="capitalize">{connectionStatus.toLowerCase()}</span>
            </div>
          </div>

          {/* Center/Right: Language Switcher & Controls */}
          <div className="flex items-center gap-3">
            {/* Inline Dynamic Language Selector */}
            <div className="flex items-center gap-1.5 bg-[#0f1115] border border-[#23272f] rounded-lg px-2.5 py-1">
              <Globe className="w-3.5 h-3.5 text-indigo-400" />
              <span className="text-xs">{currentLangObj.flag}</span>
              <select
                value={currentLanguage}
                onChange={(e) => switchLanguage(e.target.value)}
                className="bg-transparent text-xs text-white font-medium focus:outline-none cursor-pointer"
              >
                {SUPPORTED_LANGUAGES.map((lang) => (
                  <option key={lang.code} value={lang.code} className="bg-[#16181d] text-white">
                    {lang.flag} {lang.name}
                  </option>
                ))}
              </select>
            </div>

            {/* Participants Toggle Pill */}
            <button
              onClick={() => setShowParticipants(!showParticipants)}
              className="flex items-center gap-1.5 bg-[#0f1115] hover:bg-[#1a1d24] border border-[#23272f] px-2.5 py-1 rounded-lg text-xs text-neutral-300 transition-colors"
            >
              <Users className="w-3.5 h-3.5" />
              <span>{participants.length}</span>
            </button>

            {/* Leave Room Button */}
            <button
              onClick={onLeave}
              title="Leave Room"
              className="p-1.5 hover:bg-[#23272f] rounded-lg text-neutral-400 hover:text-white transition-colors"
            >
              <LogOut className="w-4 h-4" />
            </button>
          </div>
        </header>

        {/* Message Stream */}
        <main className="flex-1 overflow-y-auto p-4 space-y-3">
          {/* History messages (if persistent channel) */}
          {historyMessages.map((msg) => (
            <div key={msg.id} className="max-w-xl opacity-75">
              <div className="flex items-baseline gap-2 mb-0.5">
                <span className="text-xs font-semibold text-neutral-300">{msg.senderUsername}</span>
                <span className="text-[10px] text-neutral-500">
                  {new Date(msg.createdAt).toLocaleTimeString([], { hour: '2-digit', minute: '2-digit' })}
                </span>
                <span className="text-[9px] uppercase px-1 py-0.2 bg-neutral-800 text-neutral-400 rounded">
                  past log ({msg.sourceLanguage})
                </span>
              </div>
              <p className="text-sm text-neutral-200">{msg.originalText}</p>
            </div>
          ))}

          {/* Real-Time Live Messages Empty State */}
          {messages.length === 0 && historyMessages.length === 0 && (
            <div className="h-full flex flex-col items-center justify-center text-center text-neutral-500 py-12">
              <Globe className="w-8 h-8 stroke-1 text-neutral-600 mb-2" />
              <p className="text-sm font-medium">
                {session.channelName ? `#${session.channelName}` : `Room ${session.roomCode}`} is active
              </p>
              <p className="text-xs">Type a message below. It translates automatically for others in real time.</p>
            </div>
          )}

          {/* Real-Time Localized Messages Feed */}
          {messages.map((msg, idx) => {
            const isMe = msg.senderUsername === session.username;
            const hasTranslation = msg.sourceLanguage !== msg.targetLanguage;
            const isShowingOriginal = showOriginalMap[idx];

            return (
              <div
                key={idx}
                className={`flex flex-col ${isMe ? 'items-end' : 'items-start'} transition-all`}
              >
                <div
                  className={`max-w-xl rounded-xl px-3.5 py-2.5 ${
                    isMe
                      ? 'bg-[#1e232d] border border-[#2b3240] text-white'
                      : 'bg-[#16181d] border border-[#23272f] text-neutral-100'
                  }`}
                >
                  {/* Sender & Language Meta */}
                  <div className="flex items-center gap-2 mb-1">
                    <span className="text-xs font-semibold text-neutral-300">
                      {isMe ? 'You' : msg.senderUsername}
                    </span>
                    <span className="text-[10px] text-neutral-500">
                      {new Date(msg.timestamp).toLocaleTimeString([], { hour: '2-digit', minute: '2-digit' })}
                    </span>
                    {hasTranslation && (
                      <span className="text-[9px] uppercase tracking-wider px-1.5 py-0.5 rounded bg-indigo-950/60 border border-indigo-900/50 text-indigo-300 font-mono">
                        {msg.sourceLanguage} → {msg.targetLanguage}
                      </span>
                    )}
                  </div>

                  {/* Message Content (Localized or Original toggle) */}
                  <p className="text-sm leading-relaxed text-neutral-100">
                    {isShowingOriginal ? msg.originalText : msg.localizedText}
                  </p>

                  {/* Show Original Toggle Pill */}
                  {hasTranslation && (
                    <button
                      onClick={() => toggleOriginal(idx)}
                      className="mt-1.5 text-[10px] text-neutral-400 hover:text-white flex items-center gap-1 transition-colors"
                    >
                      <ChevronRight className="w-2.5 h-2.5" />
                      <span>{isShowingOriginal ? 'Show Translation' : `Show Original (${msg.sourceLanguage.toUpperCase()})`}</span>
                    </button>
                  )}
                </div>
              </div>
            );
          })}
          <div ref={messagesEndRef} />
        </main>

        {/* Message Input Footer */}
        <footer className="p-3 bg-[#16181d] border-t border-[#23272f]">
          <form onSubmit={handleSend} className="max-w-4xl mx-auto flex gap-2">
            <input
              type="text"
              placeholder={`Message in ${currentLangObj.name}...`}
              value={inputText}
              onChange={(e) => setInputText(e.target.value)}
              className="flex-1 bg-[#0f1115] border border-[#23272f] rounded-lg px-3.5 py-2 text-sm text-white placeholder-neutral-500 focus:outline-none focus:border-neutral-500 transition-colors"
            />
            <button
              type="submit"
              disabled={!inputText.trim()}
              className="bg-white hover:bg-neutral-100 disabled:opacity-30 disabled:hover:bg-white text-black px-4 py-2 rounded-lg text-xs font-semibold flex items-center gap-1.5 transition-all shadow"
            >
              <span>Send</span>
              <Send className="w-3.5 h-3.5" />
            </button>
          </form>
        </footer>
      </div>

      {/* Notion-Style Collapsible Active Participants Sidebar */}
      {showParticipants && (
        <aside className="w-64 border-l border-[#23272f] bg-[#121418] p-4 flex flex-col">
          <div className="flex justify-between items-center mb-4 pb-2 border-b border-[#23272f]">
            <span className="text-xs font-semibold text-neutral-300 uppercase tracking-wider">Active Members</span>
            <span className="text-xs text-neutral-500">{participants.length}</span>
          </div>

          <div className="space-y-2 overflow-y-auto flex-1">
            {participants.map((p) => {
              const pLang = SUPPORTED_LANGUAGES.find((l) => l.code === p.preferredLanguage.toLowerCase());
              return (
                <div
                  key={p.sessionId}
                  className="flex items-center justify-between p-2 rounded-lg bg-[#16181d] border border-[#23272f]"
                >
                  <div className="flex items-center gap-2">
                    <div className="w-2 h-2 rounded-full bg-emerald-400" />
                    <span className="text-xs font-medium text-neutral-200">
                      {p.username} {p.username === session.username && '(You)'}
                    </span>
                  </div>
                  <span className="text-xs" title={pLang?.name || p.preferredLanguage}>
                    {pLang?.flag || p.preferredLanguage.toUpperCase()}
                  </span>
                </div>
              );
            })}
          </div>
        </aside>
      )}
    </div>
  );
}