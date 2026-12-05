import React, { useState } from 'react';
import Lobby from './components/Lobby';
import ChatStudio from './components/ChatStudio';

export default function App() {
  const [activeSession, setActiveSession] = useState(null);
  const [authenticatedUser, setAuthenticatedUser] = useState(null);

  const handleJoinRoom = (sessionDetails) => {
    setActiveSession(sessionDetails);
  };

  const handleLeaveRoom = () => {
    setActiveSession(null);
  };

  const handleAuthSuccess = (user) => {
    setAuthenticatedUser(user);
  };

  const handleLogout = () => {
    setAuthenticatedUser(null);
  };

  return (
    <div className="min-h-screen bg-[#0d0f12]">
      {!activeSession ? (
        <Lobby
          onJoinRoom={handleJoinRoom}
          user={authenticatedUser}
          onAuthSuccess={handleAuthSuccess}
          onLogout={handleLogout}
        />
      ) : (
        <ChatStudio
          session={activeSession}
          onLeave={handleLeaveRoom}
        />
      )}
    </div>
  );
}