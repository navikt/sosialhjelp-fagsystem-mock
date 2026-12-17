/**
 * @type {import('next').NextConfig}
 */
const nextConfig = {
  basePath: process.env.NEXT_PUBLIC_BASE_PATH ?? "/sosialhjelp/fagsystem-mock",
  assetPrefix: process.env.NEXT_PUBLIC_ASSET_PREFIX,
  output: "standalone",
  trailingSlash: true,
  agentRules: false
};

module.exports = nextConfig;
