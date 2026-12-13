import { navigate } from "../app/navigation.js";

export default function BoardHeader({ board }) {
  return (
    <header className="board-header">
      <a className="wordmark" href="/" onClick={(event) => { event.preventDefault(); navigate("/"); }}>
        FeedBoard<span aria-hidden="true">.</span>
      </a>
      <div className="board-heading">
        <p className="eyebrow">SHARED BOARD</p>
        <h1>
          <a
            href={`/boards/${encodeURIComponent(board.shareCode)}`}
            onClick={(event) => {
              event.preventDefault();
              navigate(event.currentTarget.getAttribute("href"));
            }}
          >
            {board.title}
          </a>
        </h1>
        {board.description && <p className="board-description">{board.description}</p>}
      </div>
      <a className="back-link" href="/" onClick={(event) => { event.preventDefault(); navigate("/"); }}>
        Make a board <span aria-hidden="true">↗</span>
      </a>
    </header>
  );
}
