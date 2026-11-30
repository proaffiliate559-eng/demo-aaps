import type { NextConfig } from "next";

const nextConfig: NextConfig = {
  poweredByHeader: false,
  outputFileTracingRoot: __dirname, // store/ is its own app inside the repo
  experimental: {
    serverActions: { bodySizeLimit: "6mb" }, // product photo uploads (max 5 MB)
  },
};

export default nextConfig;
