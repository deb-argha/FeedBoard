const tokenKey = (shareCode) => `feedboard:owner:${shareCode}`;

export function saveOwnerToken(shareCode, token) {
  localStorage.setItem(tokenKey(shareCode), token);
}

export function getOwnerToken(shareCode) {
  return localStorage.getItem(tokenKey(shareCode));
}

export function removeOwnerToken(shareCode) {
  localStorage.removeItem(tokenKey(shareCode));
}
