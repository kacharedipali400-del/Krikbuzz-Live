
import { useEffect, useState, useRef } from "react";
import {
  Activity,
  Trophy,
  MessageCircle,
  Radio,
  RefreshCw,
  Send,
  Bot
} from "lucide-react";

import API from "./api";
import "./App.css";

function App() {
  const [match, setMatch] = useState(null);
  const [balls, setBalls] = useState([]);
  const [commentary, setCommentary] = useState([]);
  const [leaderboard, setLeaderboard] = useState([]);

  const lastSeqRef = useRef(0);

  const [selectedBucket, setSelectedBucket] = useState("");
  const [predictionMessage, setPredictionMessage] = useState("");
  const [submitting, setSubmitting] = useState(false);

  const [loading, setLoading] = useState(true);
  const [error, setError] = useState("");

  const [chatMessages, setChatMessages] = useState([]);
  const [chatText, setChatText] = useState("");
  const [chatSending, setChatSending] = useState(false);
  const [chatError, setChatError] = useState("");
  const [chatNotice, setChatNotice] = useState("");

  const [question, setQuestion] = useState("");
  const [answer, setAnswer] = useState("");
  const [asking, setAsking] = useState(false);

  // ADD BALLS WITHOUT DUPLICATES
  const addBalls = (newBalls) => {
    if (!newBalls || newBalls.length === 0) return;

    setBalls((previousBalls) => {
      const ballMap = new Map();

      [...previousBalls, ...newBalls].forEach((ball) => {
        const key = ball.seq ?? ball.id;
        ballMap.set(key, ball);
      });

      return Array.from(ballMap.values()).sort(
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

  // LOAD MATCH DATA
  const loadMatch = async () => {
    try {
      const response = await API.get("/matches");

      if (response.data.length > 0) {
        const currentMatch = response.data[0];

        const ballResponse = await API.get(
          `/matches/${currentMatch.id}/balls?since=${lastSeqRef.current}`
        );

        addBalls(ballResponse.data.balls || []);

        const commentaryResponse = await API.get(
          `/matches/${currentMatch.id}/commentary`
        );

        setCommentary(commentaryResponse.data || []);

        const leaderboardResponse = await API.get(
          `/matches/${currentMatch.id}/leaderboard`
        );

        setLeaderboard(leaderboardResponse.data || []);

        setMatch(currentMatch);
      }

      setError("");
    } catch (err) {
      console.error("Dashboard error:", err);

      setError(
        err.response?.status === 403
          ? "Access denied. Please log in again."
          : "Unable to load match. Please check your backend."
      );
    } finally {
      setLoading(false);
    }
  };

  // LOAD CHAT
  const loadChat = async (matchId) => {
    try {
      const response = await API.get(
        `/matches/${matchId}/chat`
      );

      setChatMessages(response.data || []);
      setChatError("");
    } catch (err) {
      console.error("Chat loading error:", err);
      setChatError("Unable to load chat messages.");
    }
  };

  // INITIAL LOAD AND REFRESH
  useEffect(() => {
    loadMatch();

    const timer = setInterval(loadMatch, 5000);

    return () => clearInterval(timer);
  }, []);

  // WEBSOCKET CONNECTION
  useEffect(() => {
    if (!match?.id) return;

    let socket = null;
    let reconnectTimer = null;
    let stopped = false;

    const connectWebSocket = () => {
      if (stopped) return;

      const protocol =
        window.location.protocol === "https:" ? "wss:" : "ws:";

      const wsUrl =
        `${protocol}//localhost:8080/ws` +
        `?matchId=${match.id}&since=${lastSeqRef.current}`;

      socket = new WebSocket(wsUrl);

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

            if (ball.seq == null) return;

            if (Number(ball.seq) <= lastSeqRef.current) {
              return;
            }

            addBalls([ball]);
          }
        } catch (err) {
          console.error("WebSocket message error:", err);
        }
      };

      socket.onclose = () => {
        if (!stopped) {
          console.log("WebSocket disconnected. Reconnecting...");

          reconnectTimer = setTimeout(
            connectWebSocket,
            3000
          );
        }
      };

      socket.onerror = (err) => {
        console.error("WebSocket connection error:", err);
      };
    };

    connectWebSocket();

    return () => {
      stopped = true;
      clearTimeout(reconnectTimer);

      if (socket) socket.close();
    };
  }, [match?.id]);

  // CHAT REFRESH
  useEffect(() => {
    if (!match?.id) return;

    loadChat(match.id);

    const chatTimer = setInterval(
      () => loadChat(match.id),
      3000
    );

    return () => clearInterval(chatTimer);
  }, [match?.id]);

  // SEND CHAT
  const sendChatMessage = async (event) => {
    event.preventDefault();

    const message = chatText.trim();

    if (!message || !match) return;

    try {
      setChatSending(true);
      setChatError("");
      setChatNotice("");

      await API.post(
        `/matches/${match.id}/chat`,
        { text: message }
      );

      setChatText("");
      setChatNotice("Message sent successfully!");

      await loadChat(match.id);
    } catch (err) {
      console.error("Chat sending error:", err);

      if (err.response?.status === 422) {
        setChatError("Message blocked by moderation.");
      } else if (err.response?.status === 429) {
        setChatError(
          "Maximum 5 messages per 10 seconds. Please wait."
        );
      } else if (
        err.response?.status === 401 ||
        err.response?.status === 403
      ) {
        setChatError("Please log in again to send messages.");
      } else {
        setChatError(
          err.response?.data?.message ||
          "Unable to send message. Please try again."
        );
      }
    } finally {
      setChatSending(false);
    }
  };

  // SUBMIT PREDICTION
  const submitPrediction = async () => {
    if (!selectedBucket || !match) {
      setPredictionMessage("Please select a prediction first.");
      return;
    }

    try {
      setSubmitting(true);
      setPredictionMessage("");

      const nextOver = Math.floor(match.legalBalls / 6);

      await API.post(
        `/matches/${match.id}/predictions`,
        {
          innings: match.innings || 1,
          over: nextOver,
          bucket: selectedBucket
        }
      );

      setPredictionMessage("Prediction submitted successfully!");
      setSelectedBucket("");

      const response = await API.get(
        `/matches/${match.id}/leaderboard`
      );

      setLeaderboard(response.data || []);
    } catch (err) {
      console.log("Prediction error:", err.response?.data);

      setPredictionMessage(
        err.response?.data?.detail ||
        err.response?.data?.message ||
        err.response?.data?.error ||
        "Unable to submit prediction."
      );
    } finally {
      setSubmitting(false);
    }
  };

  // ASK THE MATCH
  const askMatch = async (event) => {
    event.preventDefault();

    if (!question.trim() || !match) return;

    try {
      setAsking(true);
      setAnswer("");

      const response = await API.post(
        `/matches/${match.id}/ask`,
        { question: question.trim() }
      );

      setAnswer(response.data.answer);
    } catch (err) {
      console.error("Ask Match error:", err);

      setAnswer(
        "Unable to get an answer. Please try again."
      );
    } finally {
      setAsking(false);
    }
  };

  if (loading) {
    return (
      <div className="loading">
        Loading Krikbuzz Live...
      </div>
    );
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
    return (
      <div className="loading">
        No live match available.
      </div>
    );
  }

  const overs =
    `${Math.floor(match.legalBalls / 6)}.${match.legalBalls % 6}`;

  const runRate = match.legalBalls
    ? ((match.totalRuns * 6) / match.legalBalls).toFixed(2)
    : "0.00";

  return (
    <div className="app">

      <header className="topbar">
        <h1>
          <Activity /> KRIKBUZZ <span>LIVE</span>
        </h1>

        <div className="live">
          <Radio size={16} /> LIVE MATCH
        </div>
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
          <h3>
            <RefreshCw size={18} /> Ball by Ball
          </h3>

          <div className="ball-list">
            {balls.slice(-12).reverse().map((ball) => (
              <div className="ball" key={ball.seq ?? ball.id}>
                <span>
                  {ball.overNumber}.{ball.ballNumber}
                </span>
                <strong>{ball.event}</strong>
                <small>{ball.runs} run(s)</small>
              </div>
            ))}
          </div>

          {balls.length === 0 && (
            <p>No balls recorded yet.</p>
          )}
        </section>

        <section className="panel">
          <h3>
            <Activity size={18} /> Match Commentary
          </h3>

          {commentary.slice(0, 8).map((item) => (
            <p className="commentary" key={item.id}>
              {item.commentary}
            </p>
          ))}

          {commentary.length === 0 && (
            <p>No commentary yet.</p>
          )}
        </section>

        <section className="panel prediction-panel">
          <h3>
            <Trophy size={20} /> Over Predictions
          </h3>

          <p>
            Predict how many runs will be scored in the upcoming over.
          </p>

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

          {predictionMessage && (
            <p className="prediction-message" role="status">
              {predictionMessage}
            </p>
          )}
        </section>

        <section className="panel">
          <h3>
            <Trophy size={20} /> Prediction Leaderboard
          </h3>

          {leaderboard.length === 0 ? (
            <p>No predictions submitted yet.</p>
          ) : (
            <div className="leaderboard">
              {leaderboard.slice(0, 10).map((item, index) => (
                <div className="leaderboard-row" key={item.id}>
                  <strong>#{index + 1}</strong>
                  <span>User ID: {item.userId}</span>
                  <span>{item.bucket}</span>
                  <strong>{item.points || 0} pts</strong>
                </div>
              ))}
            </div>
          )}
        </section>

        <section className="panel ask-match">
          <h3>
            <Bot size={20} /> Ask the Match
          </h3>

          <p>
            Ask questions about the current cricket match.
          </p>

          <form className="ask-form" onSubmit={askMatch}>
            <input
              type="text"
              placeholder="Example: What is the current score?"
              value={question}
              onChange={(event) => setQuestion(event.target.value)}
              disabled={asking}
              aria-label="Ask a question about the match"
            />

            <button
              type="submit"
              disabled={!question.trim() || asking}
            >
              <Send size={16} />
              {asking ? "Thinking..." : "Ask"}
            </button>
          </form>

          {answer && (
            <div className="ask-answer" role="status">
              <strong>Match Assistant:</strong>
              <p>{answer}</p>
            </div>
          )}
        </section>

        <section className="panel fan-chat">
          <h3>
            <MessageCircle size={20} /> Fan Chat
          </h3>

          <p>Connect with other cricket fans!</p>

          <div className="chat-messages">
            {chatMessages.length === 0 ? (
              <p>No messages yet. Be the first to chat!</p>
            ) : (
              chatMessages.map((item) => (
                <div className="chat-message" key={item.id}>
                  <strong>{item.userName || "Fan"}</strong>
                  <p>{item.message}</p>

                  {item.createdAt && (
                    <small>
                      {new Date(item.createdAt).toLocaleTimeString()}
                    </small>
                  )}
                </div>
              ))
            )}
          </div>

          {chatError && (
            <p className="chat-error" role="alert">
              {chatError}
            </p>
          )}

          {chatNotice && (
            <p className="chat-success" role="status">
              {chatNotice}
            </p>
          )}

          <form className="chat-form" onSubmit={sendChatMessage}>
            <input
              type="text"
              placeholder="Write your message..."
              value={chatText}
              onChange={(event) => setChatText(event.target.value)}
              maxLength={1000}
              disabled={chatSending}
              aria-label="Chat message"
            />

            <button
              type="submit"
              disabled={!chatText.trim() || chatSending}
            >
              <Send size={16} />
              {chatSending ? "Sending..." : "Send"}
            </button>
          </form>
        </section>

      </main>
    </div>
  );
}

export default App;
