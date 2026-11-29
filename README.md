# InvestSmart

InvestSmart is a paper-trading simulator for Indian equities. It combines NSE/BSE market data with a virtual wallet, simulated orders, watchlists, candlestick charts, and portfolio tracking.

## Engineering highlights

- **Order and wallet consistency.** Spring transactions and database locking guard against concurrent orders spending the same virtual balance.
- **Market data.** The backend retrieves quotes and historical data from Upstox. It batches quote requests and caches results to reduce repeated upstream calls.
- **Portfolio accounting.** The application tracks holdings, weighted-average cost, and profit and loss.
- **Account security.** Spring Security handles authentication using JWTs in HttpOnly cookies, CSRF protection, email verification, and administrator MFA.

## Repository layout

| Path | Purpose |
| --- | --- |
| `src/main/` | Spring Boot backend and application configuration |
| `frontend/` | React application built with Vite |
| `pom.xml` | Java dependencies and build configuration |

## Run locally

Use JDK 21, MySQL, and a Node.js version supported by the frontend's Vite release. Create a local MySQL database, then set the following environment variables in the shell that starts Spring Boot.

| Variable | Value |
| --- | --- |
| `DB_URL` | JDBC URL of your database, such as `jdbc:mysql://localhost:3306/investsmart` |
| `DB_USERNAME` | Local database username |
| `DB_PASSWORD` | Local database password |
| `JWT_SECRET` | A private signing secret |

Start the backend from the repository root.

```sh
./mvnw spring-boot:run
```

On Windows, use `.\mvnw.cmd spring-boot:run`. In a second terminal, start the frontend.

```sh
cd frontend
npm ci
npm run dev
```

Open the URL Vite prints. Live quotes and historical data depend on Upstox access. Keep local credentials out of version control.

## Checks

Run `./mvnw test` from the root using local backend configuration. Run `npm run lint` and `npm run build` from `frontend/` to check the client.
