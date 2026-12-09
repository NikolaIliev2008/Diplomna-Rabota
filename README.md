# WareMind

WareMind is a web app for managing warehouse stock, planning orders and tracking deliveries. Later on it will get AI agents that help spot problems before they turn into angry customers. I'm building it as my diploma project at TUES.

The idea comes from things I've seen in the warehouse of an online shop. The stock in the system often doesn't match what is on the shelves. Orders get accepted for products that aren't there anymore, and then someone has to pick a replacement by hand. Suppliers are late and nobody notices until it's too late, and deliveries get ordered at the wrong time or in the wrong amount. WareMind is my attempt to fix that. All the data in the project is made up.

## Features

- Warehouses, products, suppliers and their prices
- A stock history where every delivery, sale and correction is saved and never deleted, so you can see the stock now or at any moment in the past
- Login with three roles: admin, manager and employee. Accounts get locked after too many wrong passwords, and users can change their password.
- Sign in with Google, but only for people the admin has already added with their email
- A REST API documented with Swagger
- A React frontend with a login page and an inventory page that shows what is running low

## How it's built

```mermaid
flowchart LR
    browser([Browser]) --> frontend[React frontend]
    frontend --> backend[Spring Boot backend]
    backend --> db[(PostgreSQL)]
    backend -.-> agents[AI agents, later]
```

The backend is in `warehouse-ai/` and uses Java 25 with Spring Boot 4, Spring Security, JPA and Flyway for the database migrations. The frontend is in `frontend/` and uses React with TypeScript and Vite. The database is PostgreSQL 17, running in Docker.

## Running it locally

You need Docker Desktop, Java 25 and Node.js 24.

Start the database from the root folder:

```
docker compose up -d
```

Then start the backend in one terminal:

```
cd warehouse-ai
.\mvnw.cmd spring-boot:run
```

On Linux or macOS it's `./mvnw spring-boot:run`. When you see `Started WarehouseAiApplication`, the backend is up on http://127.0.0.1:8080. The Swagger page is at http://127.0.0.1:8080/swagger-ui.html.

And the frontend in another terminal:

```
cd frontend
npm install
npm run dev
```

Now open http://localhost:5173 and log in.

The first time the backend starts with an empty database, it fills it with some demo data: two warehouses, ten products and a week of deliveries and sales.

## Demo accounts

These only exist for local testing.

| Username | Password | Role |
|---|---|---|
| admin | admin-demo | Admin, can also manage users |
| manager | manager-demo | Manager, sees everything except user management |
| employee | employee-demo | Employee, sees the stock but not supplier prices |

Five wrong passwords lock the account for 15 minutes. An admin can unlock it earlier by resetting the password.

## Google sign-in

This part is optional. Without it the Google button just doesn't show up.

Create an OAuth client of type "Web application" in the Google Cloud console and add `http://localhost:5173/login/oauth2/code/google` as a redirect URI. Then put the keys in `warehouse-ai/.env`:

```
GOOGLE_CLIENT_ID=...
GOOGLE_CLIENT_SECRET=...
DEMO_ADMIN_EMAIL=your.address@gmail.com
```

The last line links your Google account to the demo admin. Google only tells WareMind who you are. Whether you can get in and what you can do still comes from the WareMind database, so a Google account that no user has as their email is turned away. An admin sets the email of other users through `PUT /api/users/{username}/email`.

## Settings

Everything works with the default values, so you don't have to set anything. If you want to change something, like the database address or the demo passwords, look at `warehouse-ai/src/main/resources/application.properties`. Every value there can be overridden with an environment variable, for example `DB_URL` or `DEMO_DATA_ENABLED`.

Secrets like API keys go in a `.env` file, which git ignores. Please don't commit them.

## Tests

The backend tests start their own throwaway database, so Docker has to be running:

```
cd warehouse-ai
.\mvnw.cmd test
```

The frontend tests use a fake backend and don't need anything else:

```
cd frontend
npm test
```

## The API

Apart from the health check and the docs, you have to be logged in to use the API. Requests that change something also need the CSRF token from the `XSRF-TOKEN` cookie, sent back in the `X-XSRF-TOKEN` header. The easiest way to try everything is Swagger, which handles this for you.

The main parts are:

- `/api/auth` for login, logout, the current user and changing your password
- `/api/warehouses` and `/api/products` for the catalog and the stock
- `/api/users` for managing users, admins only

## Folders

```
compose.yaml        the database for local development
warehouse-ai/       the Spring Boot backend
  config/           security, demo data, Swagger setup
  controller/       REST endpoints
  service/          business logic
  repository/       database access
  model/            database entities
  dto/              what the API sends and receives
  exception/        error handling
  db/migration/     database migrations
frontend/           the React app
  pages/            login and inventory pages
  components/       shared parts like the header
```

## Author

Nikola Iliev, TUES, 2026/2027
