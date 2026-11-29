# InvestSmart

InvestSmart is a paper-trading simulator with a virtual wallet, simulated orders, a watchlist, and portfolio tracking.

## Engineering highlights

- Spring transactions group order and holding updates with changes to the user's virtual balance.
- Spring Boot exposes REST endpoints for stocks, orders, wallets, watchlists, and portfolios.
- React provides the trading interface. Spring Security authenticates API requests with JWTs.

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

Open the URL Vite prints. Stock data is stored in MySQL. Keep local credentials out of version control.

## Checks

Run `./mvnw test` from the root using local backend configuration. Run `npm run lint` and `npm run build` from `frontend/` to check the client.
