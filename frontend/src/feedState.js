const categories = new Set(["IDEA", "QUESTION", "COMPLAINT"]);

export function isValidPost(post) {
  return Boolean(
    post &&
      Number.isSafeInteger(post.id) &&
      post.id > 0 &&
      typeof post.content === "string" &&
      categories.has(post.category) &&
      (post.authorName === null || typeof post.authorName === "string") &&
      typeof post.createdAt === "string" &&
      Number.isFinite(Date.parse(post.createdAt)) &&
      Number.isFinite(post.voteCount) &&
      post.voteCount >= 0 &&
      typeof post.voted === "boolean"
  );
}

export function matchesCategory(post, category = "ALL") {
  return category === "ALL" || post?.category === category;
}

export function upsertPostById(posts, incoming) {
  if (!isValidPost(incoming)) return posts;

  const existingIndex = posts.findIndex((post) => post.id === incoming.id);
  if (existingIndex < 0) return [incoming, ...posts];

  const updated = posts.slice();
  updated[existingIndex] = incoming;
  return updated;
}

function isValidEvent(event) {
  if (
    !event ||
    !event.data ||
    typeof event.type !== "string" ||
    typeof event.timestamp !== "string" ||
    !Number.isFinite(Date.parse(event.timestamp))
  ) {
    return false;
  }
  if (event.type === "post.created") return isValidPost(event.data);
  if (event.type === "post.deleted") {
    return Number.isSafeInteger(event.data.postId) && event.data.postId > 0;
  }
  if (event.type === "vote.updated") {
    return (
      Number.isSafeInteger(event.data.postId) &&
      event.data.postId > 0 &&
      Number.isFinite(event.data.voteCount) &&
      event.data.voteCount >= 0
    );
  }
  return false;
}

export function parseBoardEvent(raw) {
  try {
    const event = JSON.parse(raw);
    return isValidEvent(event) ? event : null;
  } catch {
    return null;
  }
}

export function applyBoardEvent(posts, event, sort, category = "ALL") {
  if (!isValidEvent(event)) return { posts, refresh: false };

  if (event.type === "post.created") {
    if (!matchesCategory(event.data, category)) return { posts, refresh: false };
    return sort === "popular"
      ? { posts, refresh: true }
      : { posts: upsertPostById(posts, event.data), refresh: false };
  }

  if (event.type === "post.deleted") {
    return {
      posts: posts.filter((post) => post.id !== event.data.postId),
      refresh: false,
    };
  }

  return {
    posts: posts.map((post) =>
      post.id === event.data.postId
        ? { ...post, voteCount: event.data.voteCount }
        : post
    ),
    refresh: sort === "popular",
  };
}

export function mergeSnapshotWithEvents(snapshot, events, sort, category = "ALL") {
  return events.reduce(
    (result, event) => {
      const applied = applyBoardEvent(result.posts, event, sort, category);
      return {
        posts: applied.posts,
        refresh: result.refresh || applied.refresh,
      };
    },
    {
      posts: snapshot.filter((post) => isValidPost(post) && matchesCategory(post, category)),
      refresh: false,
    }
  );
}
