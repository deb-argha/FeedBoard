import { api } from "./client.js";

export function createBoard(data) {
  return api("/api/v1/boards", {
    method: "POST",
    body: JSON.stringify(data),
  });
}

export function getBoard(shareCode) {
  return api(`/api/v1/boards/${encodeURIComponent(shareCode)}`);
}

export function deleteBoard(shareCode, ownerToken) {
  return api(`/api/v1/boards/${encodeURIComponent(shareCode)}`, {
    method: "DELETE",
    headers: { "X-Owner-Token": ownerToken },
  });
}
