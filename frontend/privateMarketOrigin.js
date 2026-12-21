// Keep private browser cookies and WebAuthn on the single approved origin.
export function privateMarketOrigin() {
  return {
    name: 'private-market-origin',
    configureServer(server) {
      server.middlewares.use((req, res, next) => {
        if (req.headers.host === '127.0.0.1:5173') {
          res.statusCode = 307;
          res.setHeader('Location', `http://localhost:5173${req.url?.startsWith('/') && !req.url.startsWith('//') ? req.url : '/'}`);
          res.setHeader('Cache-Control', 'no-store');
          res.end();
          return;
        }
        next();
      });
    },
  };
}
