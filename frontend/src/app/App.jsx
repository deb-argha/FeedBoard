import { useEffect, useState } from "react";
import BoardPage from "../pages/BoardPage.jsx";
import HomePage from "../pages/HomePage.jsx";

export default function App() {
  const [path, setPath] = useState(location.pathname);
  useEffect(() => {
    const handlePopState = () => setPath(location.pathname);
    addEventListener("popstate", handlePopState);
    return () => removeEventListener("popstate", handlePopState);
  }, []);

  const match = path.match(/^\/boards\/([^/]+)$/);
  return match ? <BoardPage shareCode={decodeURIComponent(match[1])} /> : <HomePage />;
}
