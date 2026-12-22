import { defineConfig } from "vite";
const proxy = {
  "/api": {
    target: process.env.TEAMMATCH_PROXY || "http://127.0.0.1:8082",
    changeOrigin: true,
  },
};
export default defineConfig({ server: { proxy }, preview: { proxy } });
