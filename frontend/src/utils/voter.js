const VOTER_KEY = "feedboard:voter";

export function getVoterKey() {
  let key = localStorage.getItem(VOTER_KEY);
  if (!key) {
    key = `voter-${crypto.randomUUID()}`;
    localStorage.setItem(VOTER_KEY, key);
  }
  return key;
}
