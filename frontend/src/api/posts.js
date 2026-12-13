import { api } from "./client.js";

export function getPosts(shareCode, { sort, category, voterKey }) {
  const query = new URLSearchParams({ sort });
  if (category !== "ALL") query.set("category", category);
  return api(`/api/v1/boards/${encodeURIComponent(shareCode)}/posts?${query}`, {
    headers: { "X-Voter-Key": voterKey },
  });
}

export function createPost(shareCode, data) {
  return api(`/api/v1/boards/${encodeURIComponent(shareCode)}/posts`, {
    method: "POST",
    body: JSON.stringify(data),
  });
}

export function deletePost(shareCode, postId, ownerToken) {
  return api(`/api/v1/boards/${encodeURIComponent(shareCode)}/posts/${postId}`, {
    method: "DELETE",
    headers: { "X-Owner-Token": ownerToken },
  });
}

export function setPostVote(shareCode, post, voterKey) {
  return api(`/api/v1/boards/${encodeURIComponent(shareCode)}/posts/${post.id}/votes`, {
    method: post.voted ? "DELETE" : "POST",
    headers: { "X-Voter-Key": voterKey },
  });
}
