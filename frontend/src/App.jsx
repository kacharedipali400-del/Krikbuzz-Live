
import { useEffect, useRef, useState } from "react";
import {
  Activity, Trophy, MessageCircle, Radio,
  RefreshCw, Send, Bot
} from "lucide-react";

import API from "./api";
import "./App.css";

function App() {
  const [token, setToken] = useState(localStorage.getItem("token"));
  const [isSignup, setIsSignup] = useState(false);
  const [name, setName] = useState("");
  const [email, setEmail] = useState("");
  const [password, setPassword] = useState("");
  const [message, setMessage] = useState("");
  const [authLoading, setAuthLoading] = useState(false);

  const handleAuth = async (e) => {
    e.preventDefault();
    setAuthLoading(true);
    setMessage("");

    try {
      const endpoint = isSignup ? "/auth/signup" : "/auth/login";
      const payload = isSignup
        ? { name, email, password }
        : { email, password };

      const response = await API.post(endpoint, payload);
      const receivedToken = response.data.token;

      if (!receivedToken) {
        throw new Error("Token not received.");
      }

      localStorage.setItem("token", receivedToken);
      localStorage.setItem("userName", response.data.name || "");
      localStorage.setItem("userId", response.data.id || "");

      setToken(receivedToken);
    } catch (err) {
      console.error("Authentication error:", err);
      setMessage(
        err.response?.data?.message ||
        err.response?.data?.error ||
        "Login failed. Check your email and password."
      );
    } finally {
      setAuthLoading(false);
    }
  };

  const logout = () => {
    localStorage.removeItem("token");
    localStorage.removeItem("userName");
    localStorage.removeItem("userId");
    setToken(null);
    setPassword("");
    setMessage("");
  };

  if (!token) {
    return (
      <div className="loading">
        <h1>KRIKBUZZ <span>LIVE</span></h1>
        <h2>{isSignup ? "Create Account" : "Login"}</h2>

        <form
          onSubmit={handleAuth}
          style={{
            display: "flex",
            flexDirection: "column",
            gap: "12px",
            maxWidth: "350px",
            margin: "20px auto"
          }}
        >
          {isSignup && (
            <input
              placeholder="Full Name"
              value={name}
              onChange={(e) => setName(e.target.value)}
              required
            />
          )}

          <input
            type="email"
            placeholder="Email"
            value={email}
            onChange={(e) => setEmail(e.target.value)}
            required
          />

          <input
            type="password"
            placeholder="Password"
            value={password}
            onChange={(e) => setPassword(e.target.value)}
            required
          />

          <button type="submit" disabled={authLoading}>
            {authLoading
              ? "Please wait..."
              : isSignup ? "Sign Up" : "Login"}
          </button>
        </form>

        {message && <p>{message}</p>}

        <button onClick={() => {
          setIsSignup(!isSignup);
          setMessage("");
        }}>
          {isSignup
            ? "Already have an account? Login"
            : "Create a new account"}
        </button>
      </div>
    );
  }

  return (
    <>
      <div style={{ textAlign: "right", padding: "10px" }}>
        Welcome {localStorage.getItem("userName")}
        <button onClick={logout} style={{ marginLeft: "12px" }}>
          Logout
        </button>
      </div>
      <Dashboard onUnauthorized={logout} />
    </>
  );
}

function Dashboard({ onUnauthorized }) {
  const [match, setMatch] = useState(null);
  const [balls, setBalls] = useState([]);
  const [commentary, setCommentary] = useState([]);
  const [leaderboard, setLeaderboard] = useState([]);
  const [loading, setLoading] = useState(true);
  const [error, setError] = useState("");
  const [selectedBucket, setSelectedBucket] = useState("");
  const [predictionMessage, setPredictionMessage] = useState("");
  const [submitting, setSubmitting] = useState(false);
  const [chatMessages, setChatMessages] = useState([]);
  const [chatText, setChatText] = useState("");
  const [chatError, setChatError] = useState("");
  const [chatNotice, setChatNotice] = useState("");
  const [question, setQuestion] = useState("");
  const [answer, setAnswer] = useState("");
  const [asking, setAsking] = useState(false);

  const lastSeqRef = useRef(0);

  const addBalls = (newBalls) => {
    if (!newBalls?.length) return;

    setBalls((previous) => {
      const map = new Map();

      [...previous, ...newBalls].forEach((ball) => {
        map.set(ball.seq ?? ball.id, ball);
      });

      return Array.from(map.values()).sort(
        (a, b) => (a.seq ?? a.id) - (b.seq ?? b.id)
      );
    });

    newBalls.forEach((ball) => {
      if (ball.seq != null) {
        lastSeqRef.current = Math.max(
          lastSeqRef.current,
          Number(ball.seq)
        );
      }
    });
  };

  const loadMatch = async () => {
    try {
      const response = await API.get("/matches");
      const currentMatch = response.data[0];

      if (!currentMatch) {
        setMatch(null);
        setError("No live match available.");
        return;
      }

      setMatch(currentMatch);

      const [ballRes, commentaryRes, leaderboardRes] =
        await Promise.all([
          API.get(
            `/matches/${currentMatch.id}/balls?since=${lastSeqRef.current}`
          ),
          API.get(`/matches/${currentMatch.id}/commentary`),
          API.get(`/matches/${currentMatch.id}/leaderboard`)
        ]);

      addBalls(ballRes.data.balls || []);
      setCommentary(commentaryRes.data || []);
      setLeaderboard(leaderboardRes.data || []);
      setError("");
    } catch (err) {
      console.error("Dashboard error:", err);

      if ([401, 403].includes(err.response?.status)) {
        onUnauthorized();
        return;
      }

      setError("Unable to load match. Check backend.");
    } finally {
      setLoading(false);
    }
  };

  const loadChat = async (id) => {
    try {
      const response = await API.get(`/matches/${id}/chat`);
      setChatMessages(response.data || []);
    } catch (err) {
      console.error("Chat loading error:", err);
    }
  };

  useEffect(() => {
    loadMatch();

    const timer = setInterval(loadMatch, 5000);

    return () => clearInterval(timer);
  }, []);

  useEffect(() => {
    if (!match?.id) return;

    let socket;
    let reconnectTimer;
    let stopped = false;

    const connect = () => {
      if (stopped) return;

      const protocol =
        window.location.protocol === "https:" ? "wss:" : "ws:";

      socket = new WebSocket(
        `${protocol}//localhost:8080/ws?matchId=${match.id}&since=${lastSeqRef.current}`
      );

      socket.onopen = () => {
        console.log("WebSocket connected successfully!");
      };

      socket.onmessage = (event) => {
        try {
          const data = JSON.parse(event.data);

          if (data.type === "ball" && data.ball) {
            const ball = {
              ...data.ball,
              seq: data.seq ?? data.ball.seq
            };

            if (
              ball.seq != null &&
              Number(ball.seq) > lastSeqRef.current
            ) {
              addBalls([ball]);
            }
          }
        } catch (err) {
          console.error("WebSocket message error:", err);
        }
      };

      socket.onclose = () => {
        if (!stopped) {
          reconnectTimer = setTimeout(connect, 3000);
        }
      };

      socket.onerror = (err) => {
        console.error("WebSocket error:", err);
      };
    };

    connect();

    return () => {
      stopped = true;
      clearTimeout(reconnectTimer);
      socket?.close();
    };
  }, [match?.id]);

  useEffect(() => {
    if (!match?.id) return;

    loadChat(match.id);

    const timer = setInterval(
      () => loadChat(match.id),
      3000
    );

    return () => clearInterval(timer);
  }, [match?.id]);

  const sendChat = async (e) => {
    e.preventDefault();

    if (!chatText.trim() || !match) return;

    try {
      await API.post(`/matches/${match.id}/chat`, {
        text: chatText.trim()
      });

      setChatText("");
      setChatError("");
      setChatNotice("Message sent successfully!");

      loadChat(match.id);
    } catch (err) {
      if (err.response?.status === 422) {
        setChatError("Message blocked by moderation.");
      } else if (err.response?.status === 429) {
        setChatError("Maximum 5 messages per 10 seconds.");
      } else {
        setChatError("Unable to send message.");
      }
    }
  };

  const submitPrediction = async () => {
    if (!selectedBucket || !match) return;

    try {
      setSubmitting(true);
      setPredictionMessage("");

      const currentOver = Math.floor(match.legalBalls / 6);
      const ballsInOver = match.legalBalls % 6;

      const upcomingOver =
        currentOver + (ballsInOver === 0 ? 0 : 1);

      await API.post(`/matches/${match.id}/predictions`, {
        innings: match.innings || 1,
        over: upcomingOver,
        bucket: selectedBucket
      });

      setPredictionMessage("Prediction submitted successfully!");
      setSelectedBucket("");

      const response = await API.get(
        `/matches/${match.id}/leaderboard`
      );

      setLeaderboard(response.data || []);

    } catch (err) {
      setPredictionMessage(
        err.response?.data?.message ||
        err.response?.data?.error ||
        "Unable to submit prediction."
      );
    } finally {
      setSubmitting(false);
    }
  };

  const askMatch = async (e) => {
    e.preventDefault();

    if (!question.trim() || !match) return;

    try {
      setAsking(true);

      const response = await API.post(
        `/matches/${match.id}/ask`,
        { question: question.trim() }
      );

      setAnswer(response.data.answer);
    } catch {
      setAnswer("Unable to get an answer. Please try again.");
    } finally {
      setAsking(false);
    }
  };

  if (loading) {
    return <div className="loading">Loading Krikbuzz Live...</div>;
  }

  if (error) {
    return (
      <div className="loading">
        {error}
        <button onClick={loadMatch}>Retry</button>
      </div>
    );
  }

  if (!match) {
    return <div className="loading">No live match available.</div>;
  }

  const overs =
    `${Math.floor(match.legalBalls / 6)}.${match.legalBalls % 6}`;

  const runRate = match.legalBalls
    ? ((match.totalRuns * 6) / match.legalBalls).toFixed(2)
    : "0.00";

  return (
    <div className="app">
      <header className="topbar">
        <h1><Activity /> KRIKBUZZ <span>LIVE</span></h1>
        <div className="live"><Radio size={16} /> LIVE MATCH</div>
      </header>

      <main className="container">
        <section className="match-heading">
          <p>INTERNATIONAL CRICKET • LIVE CENTRE</p>
          <h2>{match.teamA} vs {match.teamB}</h2>
          <span>{match.status}</span>
        </section>

        <section className="score-card">
          <div>
            <p>LIVE SCORE</p>
            <h2>{match.totalRuns}/{match.wickets}</h2>
            <h3>{match.teamA}</h3>
            <p>Overs: {overs}</p>
          </div>

          <div className="score-stats">
            <div>
              <span>Run Rate</span>
              <strong>{runRate}</strong>
            </div>
            <div>
              <span>Legal Balls</span>
              <strong>{match.legalBalls}</strong>
            </div>
          </div>
        </section>

        <section className="panel">
          <h3><RefreshCw size={18} /> Ball by Ball</h3>

          <div className="ball-list">
            {balls.slice(-12).reverse().map((ball) => (
              <div className="ball" key={ball.seq ?? ball.id}>
                <span>{ball.overNumber}.{ball.ballNumber}</span>
                <strong>{ball.event}</strong>
                <small>{ball.runs} run(s)</small>
              </div>
            ))}
          </div>

          {balls.length === 0 && <p>No balls recorded yet.</p>}
        </section>

        <section className="panel">
          <h3><Activity size={18} /> Match Commentary</h3>

          {commentary.slice(0, 8).map((item) => (
            <p className="commentary" key={item.id}>
              {item.commentary}
            </p>
          ))}
        </section>

        <section className="panel prediction-panel">
          <h3><Trophy size={20} /> Over Predictions</h3>
          <p>Predict how many runs will be scored in the upcoming over.</p>

          <div className="prediction-options">
            {["0-5", "6-10", "11+"].map((bucket) => (
              <button
                key={bucket}
                className={
                  selectedBucket === bucket
                    ? "prediction-option selected"
                    : "prediction-option"
                }
                onClick={() => setSelectedBucket(bucket)}
                disabled={submitting}
              >
                {bucket} Runs
              </button>
            ))}
          </div>

          <button
            className="submit-prediction"
            onClick={submitPrediction}
            disabled={!selectedBucket || submitting}
          >
            {submitting ? "Submitting..." : "Submit Prediction"}
          </button>

          <p>{predictionMessage}</p>
        </section>

        <section className="panel">
          <h3><Trophy size={20} /> Prediction Leaderboard</h3>

          {leaderboard.length === 0
            ? <p>No predictions submitted yet.</p>
            : leaderboard.slice(0, 10).map((item, index) => (
              <div className="leaderboard-row" key={item.id}>
                <strong>#{index + 1}</strong>
                <span>User ID: {item.userId}</span>
                <span>{item.bucket}</span>
                <strong>{item.points || 0} pts</strong>
              </div>
            ))}
        </section>

        <section className="panel ask-match">
          <h3><Bot size={20} /> Ask the Match</h3>
          <p>Ask questions about the current cricket match.</p>

          <form className="ask-form" onSubmit={askMatch}>
            <input
              value={question}
              onChange={(e) => setQuestion(e.target.value)}
              placeholder="Example: What is the current score?"
            />

            <button type="submit" disabled={asking}>
              <Send size={16} />
              {asking ? "Thinking..." : "Ask"}
            </button>
          </form>

          {answer && <div className="ask-answer">{answer}</div>}
        </section>

        <section className="panel fan-chat">
          <h3><MessageCircle size={20} /> Fan Chat</h3>
          <p>Connect with other cricket fans!</p>

          <div className="chat-messages">
            {chatMessages.length === 0
              ? <p>No messages yet.</p>
              : chatMessages.map((item) => (
                <div className="chat-message" key={item.id}>
                  <strong>{item.userName || "Fan"}</strong>
                  <p>{item.message}</p>

                  {item.createdAt && (
                    <small>
                      {new Date(item.createdAt).toLocaleTimeString()}
                    </small>
                  )}
                </div>
              ))}
          </div>

          {chatError && <p className="chat-error">{chatError}</p>}
          {chatNotice && <p className="chat-success">{chatNotice}</p>}

          <form className="chat-form" onSubmit={sendChat}>
            <input
              value={chatText}
              onChange={(e) => setChatText(e.target.value)}
              placeholder="Write your message..."
              maxLength={1000}
            />

            <button type="submit" disabled={!chatText.trim()}>
              <Send size={16} /> Send
            </button>
          </form>
        </section>
      </main>
    </div>
  );
}

export default App;
