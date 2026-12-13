import { fireEvent, render, screen } from "@testing-library/react";
import { describe, expect, it, vi } from "vitest";
import PostCard from "./PostCard.jsx";

const samplePost = (voted) => ({
  id: 27,
  content: "More time for lunch",
  category: "IDEA",
  authorName: null,
  createdAt: "2026-12-11T12:00:00Z",
  voteCount: 3,
  voted,
});

describe("PostCard", () => {
  it.each([
    [false, "Vote for post; 3 votes"],
    [true, "Remove vote from post; 3 votes"],
  ])("reflects voted=%s and dispatches vote actions", (voted, label) => {
    const onVote = vi.fn();
    const onDelete = vi.fn();
    render(
      <PostCard
        post={samplePost(voted)}
        pending={false}
        owner
        onVote={onVote}
        onDelete={onDelete}
      />,
    );
    const voteButton = screen.getByRole("button", { name: label });
    expect(voteButton).toHaveAttribute("aria-pressed", String(voted));
    fireEvent.click(voteButton);
    expect(onVote).toHaveBeenCalledWith(samplePost(voted));
    fireEvent.click(screen.getByRole("button", { name: "Delete post by Anonymous" }));
    expect(onDelete).toHaveBeenCalledWith(27);
  });
});
