import { useRef, useState } from "react";
import { createBoard } from "../api/boards.js";
import { navigate } from "../app/navigation.js";
import { copyText } from "../utils/copyText.js";
import { saveOwnerToken } from "../utils/ownerToken.js";

export default function HomePage() {
  const [title, setTitle] = useState("");
  const [description, setDescription] = useState("");
  const [busy, setBusy] = useState(false);
  const [error, setError] = useState("");
  const [created, setCreated] = useState(null);
  const [copyMessage, setCopyMessage] = useState("");
  const submitLock = useRef(false);

  async function submit(event) {
    event.preventDefault();
    if (submitLock.current) return;
    submitLock.current = true;
    setBusy(true);
    setError("");
    try {
      const board = await createBoard({ title, description: description || null });
      let ownerSaved = true;
      try {
        saveOwnerToken(board.shareCode, board.ownerToken);
      } catch {
        ownerSaved = false;
      }
      setCreated({
        ...board,
        ownerSaved,
        publicUrl: new URL(`/boards/${encodeURIComponent(board.shareCode)}`, location.origin).href,
      });
    } catch (requestError) {
      setError(requestError.message);
    } finally {
      submitLock.current = false;
      setBusy(false);
    }
  }

  return (
    <main className="site-shell">
      <a className="skip-link" href="#main-content">Skip to content</a>
      <header className="site-nav">
        <a className="wordmark" href="/" onClick={(event) => { event.preventDefault(); navigate("/"); }}>
          FeedBoard<span aria-hidden="true">.</span>
        </a>
        <nav className="nav-links" aria-label="Main navigation">
          <a className="nav-link" href="#how-heading">How it works</a>
          <a className="nav-action" href="#create-board">Create a board <span aria-hidden="true">↗</span></a>
        </nav>
      </header>
      <section className="landing-hero" id="main-content">
        <div className="hero-copy">
          <p className="eyebrow">A QUIETER WAY TO GATHER FEEDBACK</p>
          <h1>Make room for<br /><em>every point of view.</em></h1>
          <p className="hero-description">
            A simple, shareable space for ideas, questions, and honest feedback. No accounts, no noise.
          </p>
          <a className="button primary" href="#create-board">Start a board <span aria-hidden="true">↓</span></a>
        </div>
        <div className="preview-card" aria-label="Preview of feedback on a sample board">
          <div className="preview-heading">
            <div><small>TEAM RETREAT</small><h2>What should we make time for?</h2></div>
            <span className="preview-live"><i aria-hidden="true" /> LIVE</span>
          </div>
          <div className="preview-post">
            <span className="preview-votes">↑ <b>18</b></span>
            <div><span className="category-pill idea">IDEA</span><p>A no-meetings morning to work on the things we never get to.</p><small>Anonymous · just now</small></div>
          </div>
          <div className="preview-post">
            <span className="preview-votes">↑ <b>11</b></span>
            <div><span className="category-pill question">QUESTION</span><p>Could we make the next one outdoors?</p><small>Sam · 4 min ago</small></div>
          </div>
          <div className="preview-post preview-post-last">
            <span className="preview-votes">↑ <b>6</b></span>
            <div><span className="category-pill complaint">COMPLAINT</span><p>More time for lunch, please.</p><small>Anonymous · 12 min ago</small></div>
          </div>
        </div>
      </section>

      <section className="create-section" id="create-board" aria-labelledby="create-heading">
        {created ? (
          <div className="card creation-result">
            <p className="eyebrow">BOARD CREATED</p>
            <h2 id="create-heading">Your board is ready.</h2>
            <p className="muted">Save these details before you continue. The owner token is shown only in this confirmation.</p>
            <label>
              Public board link
              <span className="copy-row">
                <input readOnly value={created.publicUrl} onFocus={(event) => event.target.select()} />
                <button type="button" onClick={async () => setCopyMessage(
                  await copyText(created.publicUrl)
                    ? "Share link copied."
                    : "Could not copy. Select the link and copy it.",
                )}>Copy link</button>
              </span>
            </label>
            <label>
              One-time owner token
              <span className="copy-row">
                <input readOnly value={created.ownerToken} onFocus={(event) => event.target.select()} />
                <button type="button" onClick={async () => setCopyMessage(
                  await copyText(created.ownerToken)
                    ? "Owner token copied. Keep it somewhere secure."
                    : "Could not copy. Select the token and copy it.",
                )}>Copy token</button>
              </span>
            </label>
            <p className={created.ownerSaved ? "notice" : "notice warning"} role="status">
              {created.ownerSaved
                ? "The owner token is also saved in this browser. It cannot be recovered if browser storage is cleared."
                : "This browser could not save the owner token. Copy it now; it cannot be recovered later."}
            </p>
            {copyMessage && <p className="success-message" role="status">{copyMessage}</p>}
            <a className="button primary" href={`/boards/${encodeURIComponent(created.shareCode)}`}
              onClick={(event) => { event.preventDefault(); navigate(event.currentTarget.getAttribute("href")); }}>
              Open your board <span aria-hidden="true">↗</span>
            </a>
          </div>
        ) : (
          <div className="card create-card">
            <p className="eyebrow">BEGIN WITH A QUESTION</p>
            <h2 id="create-heading">Create your board</h2>
            <p className="muted">A title is all you need. Add a description to give people a little context.</p>
            <form onSubmit={submit}>
              <label>
                Board title
                <input required maxLength="120" value={title}
                  onChange={(event) => setTitle(event.target.value)} placeholder="Spring club ideas" />
              </label>
              <label>
                Description <small>optional</small>
                <textarea maxLength="500" rows="3" value={description}
                  onChange={(event) => setDescription(event.target.value)} placeholder="What feedback do you need?" />
              </label>
              {error && <p className="error" role="alert">{error}</p>}
              <button className="button primary" disabled={busy}>
                {busy ? "Creating…" : "Create board"} <span aria-hidden="true">↗</span>
              </button>
            </form>
          </div>
        )}
      </section>

      <section className="how-section" aria-labelledby="how-heading">
        <p className="eyebrow">THREE SMALL STEPS</p>
        <h2 id="how-heading">Good conversations start here.</h2>
        <div className="steps">
          <article><span>01</span><h3>Set the scene</h3><p>Create a board and give it a clear question or prompt.</p></article>
          <article><span>02</span><h3>Share the link</h3><p>Invite people in. They can post without making an account.</p></article>
          <article><span>03</span><h3>Find the signal</h3><p>Vote, sort, and see new feedback arrive in real time.</p></article>
        </div>
      </section>
      <footer className="site-footer">
        <a className="wordmark" href="/" onClick={(event) => { event.preventDefault(); navigate("/"); }}>
          FeedBoard<span aria-hidden="true">.</span>
        </a>
        <p>Better feedback, together.</p>
      </footer>
    </main>
  );
}
