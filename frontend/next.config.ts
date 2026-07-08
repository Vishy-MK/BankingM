import type { NextConfig } from "next";
import path from "node:path";

const nextConfig: NextConfig = {
  // A parent directory (outside this repo) has its own lockfile, which
  // makes Next.js misinfer the workspace root. Pin it explicitly to this
  // project.
  turbopack: {
    root: path.resolve(__dirname),
  },
};

export default nextConfig;
