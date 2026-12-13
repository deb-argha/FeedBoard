export function navigate(path) {
  history.pushState({}, "", path);
  dispatchEvent(new PopStateEvent("popstate"));
}
