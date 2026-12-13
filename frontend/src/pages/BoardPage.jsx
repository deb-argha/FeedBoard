import { useCallback, useEffect, useRef, useState } from "react";
import { deleteBoard, getBoard } from "../api/boards.js";
import { createPost, deletePost as deletePostRequest, getPosts, setPostVote } from "../api/posts.js";
import { navigate } from "../app/navigation.js";
import BoardHeader from "../components/BoardHeader.jsx";
import FeedbackComposer, { categoryLabels } from "../components/FeedbackComposer.jsx";
import FeedbackFilters from "../components/FeedbackFilters.jsx";
import PostCard from "../components/PostCard.jsx";
import useBoardSocket from "../hooks/useBoardSocket.js";
import { applyBoardEvent, matchesCategory, mergeSnapshotWithEvents, upsertPostById } from "../feedState.js";
import { ApiError } from "../api/client.js";
import { copyText } from "../utils/copyText.js";
import { getOwnerToken, removeOwnerToken } from "../utils/ownerToken.js";
import { getVoterKey } from "../utils/voter.js";

export default function BoardPage({ shareCode }) {
  const [board, setBoard] = useState();
  const [posts, setPosts] = useState([]);
  const [sort, setSort] = useState("newest");
  const [category, setCategory] = useState("ALL");
  const [error, setError] = useState(null);
  const [success, setSuccess] = useState("");
  const [shareMessage, setShareMessage] = useState("");
  const [connection, setConnection] = useState("reconnecting");
  const [postsLoading, setPostsLoading] = useState(true);
  const [pendingVotes, setPendingVotes] = useState({});
  const [boardDeleted, setBoardDeleted] = useState(false);
  const owner = getOwnerToken(shareCode);

  const sortRef = useRef(sort);
  const categoryRef = useRef(category);
  const loadSequenceRef = useRef(0);
  const activeSnapshotsRef = useRef(new Set());
  const loadRef = useRef(() => {});
  sortRef.current = sort;
  categoryRef.current = category;

  const updatePosts = useCallback((update) => {
    setPosts((current) => update(current));
  }, []);

  const load = useCallback(async () => {
    const sequence = ++loadSequenceRef.current;
    const snapshot = { events: [] };
    activeSnapshotsRef.current.add(snapshot);
    setPostsLoading(true);
    try {
      const [nextBoard, snapshotPosts] = await Promise.all([
        getBoard(shareCode),
        getPosts(shareCode, { sort, category, voterKey: getVoterKey() }),
      ]);
      if (sequence !== loadSequenceRef.current) return;

      const merged = mergeSnapshotWithEvents(snapshotPosts, snapshot.events, sort, category);
      setBoard(nextBoard);
      updatePosts(() => merged.posts);
      setError(null);
      if (merged.refresh) queueMicrotask(() => loadRef.current());
    } catch (requestError) {
      if (sequence === loadSequenceRef.current) {
        setError(
          requestError instanceof ApiError && requestError.status === 404
            ? {
                title: "Board not found",
                message: "This board link may be incorrect or the board may have been deleted.",
              }
            : {
                title: "Could not load the board",
                message: requestError.message || "The server could not load this board right now.",
              },
        );
      }
    } finally {
      activeSnapshotsRef.current.delete(snapshot);
      if (sequence === loadSequenceRef.current) setPostsLoading(false);
    }
  }, [category, shareCode, sort, updatePosts]);
  loadRef.current = load;

  useEffect(() => {
    load();
  }, [load]);

  const onSocketEvent = useCallback((event) => {
    activeSnapshotsRef.current.forEach((snapshot) => snapshot.events.push(event));
    updatePosts((current) =>
      applyBoardEvent(current, event, sortRef.current, categoryRef.current).posts,
    );
    const shouldRefresh =
      sortRef.current === "popular" &&
      (event.type === "vote.updated" ||
        (event.type === "post.created" && matchesCategory(event.data, categoryRef.current)));
    if (shouldRefresh) loadRef.current();
  }, [updatePosts]);

  useBoardSocket({
    shareCode,
    onEvent: onSocketEvent,
    onConnection: setConnection,
    onReconnect: () => loadRef.current(),
  });

  async function post(data) {
    const created = await createPost(shareCode, data);
    setSuccess("Feedback posted.");
    setError(null);
    if (!matchesCategory(created, categoryRef.current)) return;
    if (sortRef.current === "newest") {
      activeSnapshotsRef.current.forEach((snapshot) =>
        snapshot.events.push({ type: "post.created", timestamp: new Date().toISOString(), data: created }),
      );
      updatePosts((current) => upsertPostById(current, created));
    } else {
      loadRef.current();
    }
  }

  async function vote(post) {
    if (pendingVotes[post.id]) return;
    setPendingVotes((current) => ({ ...current, [post.id]: true }));
    try {
      const result = await setPostVote(shareCode, post, getVoterKey());
      updatePosts((current) =>
        current.map((item) => item.id === post.id
          ? { ...item, voteCount: result.voteCount, voted: result.voted }
          : item),
      );
      setSuccess(result.voted ? "Your vote was added." : "Your vote was removed.");
      setError(null);
      loadRef.current();
    } catch (requestError) {
      setError({
        title: "Vote not saved",
        message: `${requestError.message} Your vote was left unchanged; press the vote button again to retry.`,
      });
    } finally {
      setPendingVotes((current) => {
        const next = { ...current };
        delete next[post.id];
        return next;
      });
    }
  }

  async function removePost(postId) {
    if (!owner || !confirm("Delete this post? This cannot be undone.")) return;
    try {
      await deletePostRequest(shareCode, postId, owner);
      activeSnapshotsRef.current.forEach((snapshot) =>
        snapshot.events.push({
          type: "post.deleted",
          timestamp: new Date().toISOString(),
          data: { postId },
        }),
      );
      updatePosts((current) => current.filter((post) => post.id !== postId));
      setSuccess("Post deleted.");
      setError(null);
    } catch (requestError) {
      setError({ title: "Post was not deleted", message: requestError.message });
    }
  }

  async function removeBoard() {
    if (!owner || !confirm("Permanently delete this board and every post and vote? This cannot be undone.")) return;
    try {
      await deleteBoard(shareCode, owner);
      removeOwnerToken(shareCode);
      setBoardDeleted(true);
      setSuccess("Board and all its feedback were permanently deleted.");
    } catch (requestError) {
      setError({ title: "Board was not deleted", message: requestError.message });
    }
  }

  const publicUrl = new URL(`/boards/${encodeURIComponent(shareCode)}`, location.origin).href;

  async function copyShareLink() {
    const copied = await copyText(publicUrl);
    setShareMessage(copied ? "Temporary link copied." : "Could not copy. Select the link and copy it.");
  }

  if (boardDeleted) {
    return (
      <main className="site-shell state-page">
        <p className="eyebrow">BOARD DELETED</p>
        <h1>That conversation has ended.</h1>
        <p className="success-message" role="status">{success}</p>
        <button className="button primary" onClick={() => navigate("/")}>Return to FeedBoard</button>
      </main>
    );
  }

  if (!board) {
    if (!error) {
      return <main className="site-shell state-page" aria-live="polite">
        <p className="eyebrow">FEEDBACK BOARD</p><h1>Loading board…</h1>
      </main>;
    }
    return (
      <main className="site-shell state-page">
        <p className="eyebrow">FEEDBACK BOARD</p>
        <h1>{error.title}</h1>
        <p className="error-copy">{error.message}</p>
        <button className="button primary" onClick={load}>Try again</button>
      </main>
    );
  }

  return (
    <main className="site-shell board-page">
      <BoardHeader board={board} />
      {error && (
        <div className="notice error-notice" role="alert">
          <div><strong>{error.title}</strong><p>{error.message}</p></div>
          <button type="button" onClick={load}>Retry loading</button>
        </div>
      )}
      {success && <p className="success-message" role="status">{success}</p>}
      <div className="board-layout">
        <div className="board-main">
          <FeedbackComposer submit={post} />
          <section className="feedback-section" aria-labelledby="feedback-heading">
            <div className="section-title">
              <div><p className="eyebrow">THE CONVERSATION</p><h2 id="feedback-heading">Feedback</h2></div>
              <span className="post-count">{posts.length} {posts.length === 1 ? "post" : "posts"}</span>
            </div>
            <FeedbackFilters
              category={category}
              onCategoryChange={(next) => {
                setCategory(next);
                updatePosts(() => []);
              }}
            />
            {postsLoading && posts.length === 0 ? (
              <div className="empty-state" aria-live="polite">Loading feedback…</div>
            ) : posts.length ? (
              <div className="posts">
                {posts.map((post) => (
                  <PostCard
                    key={post.id}
                    post={post}
                    pending={Boolean(pendingVotes[post.id])}
                    owner={Boolean(owner)}
                    onVote={vote}
                    onDelete={removePost}
                  />
                ))}
              </div>
            ) : postsLoading ? (
              <div className="empty-state" aria-live="polite">Loading feedback…</div>
            ) : (
              <div className="empty-state">
                <p>{category === "ALL" ? "No feedback yet." : `No ${categoryLabels[category]?.toLowerCase()} posts yet.`}</p>
                <span>Be the first to share a thought.</span>
              </div>
            )}
          </section>
        </div>
        <aside className="board-sidebar" aria-label="Board tools">
          <section className="sidebar-card">
            <p className="eyebrow">CONNECTION</p>
            <p className={`connection-status ${connection}`}>
              <span aria-hidden="true" />
              {connection === "live" ? "Live" : connection === "reconnecting" ? "Reconnecting" : "Disconnected"}
            </p>
            <p className="sidebar-copy">New feedback and votes appear here automatically.</p>
          </section>
          <section className="sidebar-card">
            <p className="eyebrow">SHARE THIS BOARD</p>
            <label className="visually-hidden" htmlFor="board-share-url">Temporary board link</label>
            <input id="board-share-url" className="share-url" readOnly value={publicUrl}
              onFocus={(event) => event.target.select()} />
            <button className="button secondary full-width" type="button" onClick={copyShareLink}>
              Copy temporary link
            </button>
            {shareMessage && <p className="copy-status" role="status">{shareMessage}</p>}
          </section>
          <section className="sidebar-card">
            <p className="eyebrow">SORT POSTS</p>
            <FeedbackFilters mode="sort" sort={sort} onSortChange={setSort} />
          </section>
          {owner && (
            <section className="sidebar-card owner-card">
              <p className="eyebrow">OWNER TOOLS</p>
              <p className="sidebar-copy">Moderation is enabled on this browser. Your token is never shown on the public board.</p>
              <button className="button destructive full-width" type="button" onClick={removeBoard}>
                Delete board
              </button>
              <small>Deleting permanently removes this board, all posts, and all votes.</small>
            </section>
          )}
        </aside>
      </div>
    </main>
  );
}
