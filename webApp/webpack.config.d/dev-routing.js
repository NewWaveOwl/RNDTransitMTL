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
    // An empty override makes the web entry point resolve the API against window.location.origin.
    const localHtml = html.replace(endpointMeta, (_, prefix, value, suffix) => prefix + suffix);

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
    config.devServer.setupMiddlewares = middlewares => {
        middlewares.unshift({
            name: "trip-planner-entry",
            middleware(req, res, next) {
                if (!["/", "/index.html"].includes(req.path) || req.method !== "GET") return next();
                res.type("html").send(localHtml);
            },
        });
        return middlewares;
    };
}
