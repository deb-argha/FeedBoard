import { defineConfig } from "vitest/config";
import { loadEnv } from "vite";
import react from "@vitejs/plugin-react";
import tailwindcss from "@tailwindcss/vite";

export default defineConfig(({ mode }) => {
  const env = loadEnv(mode, process.cwd(), "");
  if (mode === "production" && !env.VITE_API_BASE_URL) {
    throw new Error(
        "VITE_API_BASE_URL is required for production builds (e.g. https://your-site.example.com)"
    );
  }
  return {
    plugins: [react(), tailwindcss()],
    test: {
      environment: "jsdom",
      include: ["src/**/*.test.jsx"],
      setupFiles: ["./src/test/setup.js"],
      clearMocks: true,
    },
  };
});