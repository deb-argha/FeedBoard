import { fireEvent, render, screen, waitFor } from "@testing-library/react";
import { beforeEach, describe, expect, it, vi } from "vitest";
import BoardPage from "./BoardPage.jsx";
import { getBoard } from "../api/boards.js";
import { createPost, getPosts, setPostVote } from "../api/posts.js";

vi.mock("../api/boards.js", () => ({
  deleteBoard: vi.fn(),
  getBoard: vi.fn(),
}));
vi.mock("../api/posts.js", () => ({
  createPost: vi.fn(),
  deletePost: vi.fn(),
  getPosts: vi.fn(),
  setPostVote: vi.fn(),
}));
vi.mock("../hooks/useBoardSocket.js", () => ({ default: () => {} }));

const board = { id: 1, title: "Team retreat", description: "Share your thoughts", shareCode: "share" };
const post = {
  id: 8,
  content: "More time for lunch",
  category: "IDEA",
  authorName: null,
  createdAt: "2026-12-11T12:00:00Z",
  voteCount: 0,
  voted: false,
};

describe("BoardPage", () => {
  beforeEach(() => {
    getBoard.mockResolvedValue(board);
    getPosts.mockResolvedValue([]);
    createPost.mockResolvedValue({ ...post, id: 9 });
    setPostVote.mockResolvedValue({ voteCount: 1, voted: true });
    vi.stubGlobal("localStorage", {
      getItem: vi.fn(() => null),
      setItem: vi.fn(),
      removeItem: vi.fn(),
    });
  });

  it("shows loading, then the empty state", async () => {
    let resolvePosts;
    getPosts.mockReturnValue(new Promise((resolve) => { resolvePosts = resolve; }));
    render(<BoardPage shareCode="share" />);
    expect(screen.getByText("Loading board…")).toBeInTheDocument();
    await waitFor(() => expect(resolvePosts).toBeDefined());
    resolvePosts([]);
    expect(await screen.findByText("No feedback yet.")).toBeInTheDocument();
  });

  it("distinguishes load errors and retries", async () => {
    getBoard.mockRejectedValueOnce(new Error("Connection failed")).mockResolvedValue(board);
    render(<BoardPage shareCode="share" />);
    expect(await screen.findByRole("heading", { name: "Could not load the board" })).toBeInTheDocument();
    fireEvent.click(screen.getByRole("button", { name: "Try again" }));
    expect(await screen.findByRole("heading", { name: "Team retreat" })).toBeInTheDocument();
  });

  it("passes selected category and sort to loads and shows vote success", async () => {
    getPosts.mockResolvedValue([post]);
    render(<BoardPage shareCode="share" />);
    expect(await screen.findByText(post.content)).toBeInTheDocument();
    expect(screen.getByRole("link", { name: "Team retreat" })).toHaveAttribute("href", "/boards/share");

    fireEvent.click(screen.getByRole("button", { name: "Questions" }));
    await waitFor(() => expect(getPosts).toHaveBeenLastCalledWith("share", expect.objectContaining({
      category: "QUESTION",
      sort: "newest",
    })));
    fireEvent.click(screen.getByRole("button", { name: "Most popular" }));
    await waitFor(() => expect(getPosts).toHaveBeenLastCalledWith("share", expect.objectContaining({
      category: "QUESTION",
      sort: "popular",
    })));
  });

  it("shows success after a vote and after posting", async () => {
    getPosts.mockResolvedValue([post]);
    render(<BoardPage shareCode="share" />);
    fireEvent.click(await screen.findByRole("button", { name: "Vote for post; 0 votes" }));
    expect(await screen.findByRole("status")).toHaveTextContent("Your vote was added.");

    fireEvent.change(screen.getByLabelText("Your feedback"), { target: { value: "New thought" } });
    fireEvent.click(screen.getByRole("button", { name: "Post feedback" }));
    expect(await screen.findByRole("status")).toHaveTextContent("Feedback posted.");
  });
});
