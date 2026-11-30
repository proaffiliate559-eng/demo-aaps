import type { NextConfig } from "next";

const nextConfig: NextConfig = {
  poweredByHeader: false,
  outputFileTracingRoot: __dirname, // store/ is its own app inside the repo
  // Starter products are read from this file at runtime when Supabase is not configured.
  outputFileTracingIncludes: { "/**": ["./data/products.json"] },
  experimental: {
    serverActions: { bodySizeLimit: "6mb" }, // product photo uploads (max 5 MB)
  },
};

export default nextConfig;
