// Serve GO from the same origin as the development UI. The routing tunnel can
// accept authenticated POSTs even when its deployment doesn't serve CORS preflights.
if (config.devServer && process.argv.includes("serve")) {
    const fs = require("node:fs");
    const path = require("node:path");
    const route = "/v1/trips/generate";
    const indexPath = config.devServer.static
        .map(entry => path.join(entry.directory || entry, "index.html"))
        .find(file => fs.existsSync(file));
    const html = fs.readFileSync(indexPath, "utf8");
    const endpointMeta = /(<meta name="trip-generation-endpoint" content=")([^"]*)(")/;
    const match = html.match(endpointMeta);
    if (!match) throw new Error("Missing trip-generation-endpoint in the web entry page");
    const endpoint = new URL(match[2].replace(/&amp;/g, "&") || route, "http://127.0.0.1:18088");
    config.devServer.proxy = [{
        pathFilter: (pathname, req) => pathname === route && req.method === "POST",
        target: endpoint.origin,
        pathRewrite: () => endpoint.pathname + endpoint.search,
        changeOrigin: true,
        on: {
            proxyReq(request) {
                request.removeHeader("cookie");
                request.removeHeader("origin");
            },
        },
    }];
}
