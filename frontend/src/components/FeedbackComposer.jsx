import { useRef, useState } from "react";

export const categoryLabels = { IDEA: "Idea", QUESTION: "Question", COMPLAINT: "Complaint" };

export default function FeedbackComposer({ submit }) {
  const [content, setContent] = useState("");
  const [category, setCategory] = useState("IDEA");
  const [authorName, setName] = useState("");
  const [busy, setBusy] = useState(false);
  const [error, setError] = useState("");
  const submitLock = useRef(false);

  async function send(event) {
    event.preventDefault();
    if (submitLock.current) return;
    submitLock.current = true;
    setBusy(true);
    setError("");
    try {
      await submit({ content, category, authorName: authorName || null });
      setContent("");
      setName("");
    } catch (requestError) {
      setError(requestError.message);
    } finally {
      submitLock.current = false;
      setBusy(false);
    }
  }

  return (
    <section className="card compose">
      <h2>Add feedback</h2>
      <form onSubmit={send}>
        <label className="visually-hidden" htmlFor="post-content">Your feedback</label>
        <textarea
          id="post-content"
          required
          maxLength="1000"
          rows="4"
          value={content}
          onChange={(event) => setContent(event.target.value)}
          placeholder="What would you like to share?"
        />
        <div className="fields">
          <label>
            Category
            <select value={category} onChange={(event) => setCategory(event.target.value)}>
              {Object.entries(categoryLabels).map(([value, label]) => (
                <option value={value} key={value}>{label}</option>
              ))}
            </select>
          </label>
          <label>
            Name <small>optional</small>
            <input
              maxLength="40"
              value={authorName}
              onChange={(event) => setName(event.target.value)}
              placeholder="Anonymous"
            />
          </label>
          <button className="primary" disabled={busy}>
            {busy ? "Posting…" : "Post feedback"}
          </button>
        </div>
        {error && <p className="error" role="alert">{error} Your draft is still here; you can try again.</p>}
      </form>
    </section>
  );
}
