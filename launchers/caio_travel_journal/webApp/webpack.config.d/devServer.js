// The RND Transit web app runs on 8080 and redirects its result back to
// http://localhost:8081/#/callback?result=..., so the launcher must serve on 8081.
config.devServer = config.devServer || {};
config.devServer.port = 8081;
