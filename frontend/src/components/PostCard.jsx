import { categoryLabels } from "./FeedbackComposer.jsx";

export default function PostCard({ post, pending, owner, onVote, onDelete }) {
  return (
    <article className="post-card" data-testid={`post-${post.id}`}>
      <button
        className={post.voted ? "vote-button voted" : "vote-button"}
        type="button"
        onClick={() => onVote(post)}
        disabled={pending}
        aria-pressed={post.voted}
        aria-label={`${post.voted ? "Remove vote from" : "Vote for"} post; ${post.voteCount} votes`}
      >
        <span aria-hidden="true">↑</span><span>{post.voteCount}</span>
      </button>
      <div className="post-copy">
        <div className="post-meta">
          <span className={`category-pill ${post.category.toLowerCase()}`}>{categoryLabels[post.category]}</span>
          <span>{post.authorName || "Anonymous"}</span>
          <time dateTime={post.createdAt}>{new Date(post.createdAt).toLocaleString()}</time>
        </div>
        <p>{post.content}</p>
      </div>
      {owner && (
        <button
          className="delete-button"
          type="button"
          aria-label={`Delete post by ${post.authorName || "Anonymous"}`}
          onClick={() => onDelete(post.id)}
        >
          <span aria-hidden="true">×</span>
        </button>
      )}
    </article>
  );
}
