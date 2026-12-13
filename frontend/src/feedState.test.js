import test from "node:test";
import assert from "node:assert/strict";

import {
  applyBoardEvent,
  matchesCategory,
  mergeSnapshotWithEvents,
  parseBoardEvent,
  upsertPostById,
} from "./feedState.js";

const post = (overrides = {}) => ({
  id: 12,
  content: "A useful idea",
  category: "IDEA",
  authorName: null,
  createdAt: "2026-12-11T12:00:00Z",
  voteCount: 0,
  voted: false,
  ...overrides,
});

test("REST upsert and a duplicate post.created event keep one post per ID", () => {
  const first = post();
  const existing = post({ id: 8, content: "Another post" });
  const posts = [existing, first];
  const replacement = post({ voteCount: 5, voted: true });

  const replaced = upsertPostById(posts, replacement);
  assert.notEqual(replaced, posts);
  assert.equal(replaced.length, 2);
  assert.equal(replaced[0], existing);
  assert.deepEqual(replaced[1], replacement);

  const eventUpdated = applyBoardEvent(posts, {
    type: "post.created",
    timestamp: "2026-12-11T12:00:00Z",
    data: replacement,
  }, "newest").posts;
  assert.deepEqual(eventUpdated, replaced);
});

test("new posts are prepended without changing existing order", () => {
  const first = post({ id: 8, content: "First" });
  const second = post({ id: 9, content: "Second" });
  const incoming = post({ id: 10, content: "Newest" });

  assert.deepEqual(upsertPostById([first, second], incoming), [incoming, first, second]);
});

test("events received while loading are replayed onto the REST snapshot", () => {
  const created = post({ id: 13, content: "Created during request" });
  const events = [
    { type: "post.created", timestamp: "2026-12-11T12:00:00Z", data: created },
    { type: "vote.updated", timestamp: "2026-12-11T12:00:01Z", data: { postId: 12, voteCount: 4 } },
    { type: "post.deleted", timestamp: "2026-12-11T12:00:02Z", data: { postId: 12 } },
  ];

  const merged = mergeSnapshotWithEvents([post()], events, "newest");

  assert.deepEqual(merged.posts, [created]);
});

test("popular ordering stays server-owned and creation requests a reload", () => {
  const result = applyBoardEvent(
    [post()],
    {
      type: "post.created",
      timestamp: "2026-12-11T12:00:00Z",
      data: post({ id: 13 }),
    },
    "popular"
  );

  assert.deepEqual(result.posts, [post()]);
  assert.equal(result.refresh, true);
});

test("post.created events do not leak posts outside the active category", () => {
  const current = [post({ category: "QUESTION" })];
  const mismatched = applyBoardEvent(
    current,
    {
      type: "post.created",
      timestamp: "2026-12-11T12:00:00Z",
      data: post({ id: 13, category: "IDEA" }),
    },
    "newest",
    "QUESTION",
  );
  const matching = applyBoardEvent(
    current,
    {
      type: "post.created",
      timestamp: "2026-12-11T12:00:00Z",
      data: post({ id: 14, category: "QUESTION" }),
    },
    "newest",
    "QUESTION",
  );

  assert.deepEqual(mismatched.posts, current);
  assert.equal(mismatched.refresh, false);
  assert.deepEqual(matching.posts.map((item) => item.id), [14, 12]);
});

test("category matching supports All and exact categories", () => {
  const idea = post({ category: "IDEA" });
  assert.equal(matchesCategory(idea, "ALL"), true);
  assert.equal(matchesCategory(idea, "IDEA"), true);
  assert.equal(matchesCategory(idea, "QUESTION"), false);
  assert.equal(matchesCategory(idea, "unsupported"), false);
});

test("an empty board stays empty when filtered", () => {
  const result = mergeSnapshotWithEvents([], [], "newest", "QUESTION");
  assert.deepEqual(result.posts, []);
});

test("a populated board snapshot and loading events respect the active category", () => {
  const question = post({ id: 20, category: "QUESTION" });
  const idea = post({ id: 21, category: "IDEA" });
  const matchingEvent = {
    type: "post.created",
    timestamp: "2026-12-11T12:00:00Z",
    data: post({ id: 22, category: "QUESTION" }),
  };
  const mismatchedEvent = {
    type: "post.created",
    timestamp: "2026-12-11T12:00:01Z",
    data: post({ id: 23, category: "COMPLAINT" }),
  };

  const result = mergeSnapshotWithEvents(
    [question, idea],
    [matchingEvent, mismatchedEvent],
    "newest",
    "QUESTION",
  );

  assert.deepEqual(result.posts.map((item) => item.id), [22, 20]);
});

test("malformed events are ignored and vote/delete updates are idempotent", () => {
  const current = [post()];
  assert.equal(parseBoardEvent("{"), null);
  assert.equal(parseBoardEvent(JSON.stringify({ type: "post.created", data: { id: 14 } })), null);
  assert.deepEqual(applyBoardEvent(current, parseBoardEvent("{"), "newest").posts, current);
  assert.deepEqual(
    applyBoardEvent(current, {
      type: "post.created",
      timestamp: "2026-12-11T12:00:00Z",
      data: { id: 14 },
    }, "newest").posts,
    current
  );
  assert.equal(
    applyBoardEvent(current, {
      type: "vote.updated",
      timestamp: "2026-12-11T12:00:00Z",
      data: { postId: 12, voteCount: 2 },
    }, "newest").posts[0].voteCount,
    2
  );
  const deleted = applyBoardEvent(current, {
    type: "post.deleted",
    timestamp: "2026-12-11T12:00:00Z",
    data: { postId: 12 },
  }, "newest").posts;
  assert.deepEqual(applyBoardEvent(deleted, {
    type: "post.deleted",
    timestamp: "2026-12-11T12:00:00Z",
    data: { postId: 12 },
  }, "newest").posts, []);
  assert.equal(applyBoardEvent(current, {
    type: "vote.updated",
    timestamp: "2026-12-11T12:00:00Z",
    data: { postId: 12, voteCount: 2 },
  }, "popular").refresh, true);
});
