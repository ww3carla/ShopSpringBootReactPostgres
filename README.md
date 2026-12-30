# Full-Stack Shop

[![CI](https://github.com/ww3carla/ShopSpringBootReactPostgres/actions/workflows/ci.yml/badge.svg)](https://github.com/ww3carla/ShopSpringBootReactPostgres/actions/workflows/ci.yml)

An online shop with a Spring Boot REST API, a React frontend and a PostgreSQL database. Customers browse products, manage a cart and place orders. Admins manage the catalogue.

It started as a university course project. I then reviewed it for security and correctness problems and fixed the ones I found. [What comes from the course and what I did](#course-code-and-my-work) is listed below.

**Live demo:** [shop-carla.netlify.app](https://shop-carla.netlify.app/) · **API docs:** [Swagger UI](https://shopspringbootreactpostgres.onrender.com/swagger-ui/index.html)

> The API runs on a free Render instance that sleeps when idle. The first request can take a few minutes. You can register your own account to try the shop.

## Tech stack

| Part | Technologies |
|---|---|
| Backend | Java 21, Spring Boot 3.5, Spring Security (JWT), Spring Data JPA, Flyway |
| Frontend | React 19, Vite, TanStack Query, Tailwind CSS |
| Data | PostgreSQL, Redis (optional cache), Firebase Firestore (support chat) |
| Testing and CI | JUnit 5, MockMvc, Testcontainers, Node test runner, GitHub Actions |
| Hosting | Netlify, Render, Neon |

## Course code and my work

The starting point is the course project by [Ghiurutan Alexandru](https://github.com/AlexandruGH/ShopSpringBootReactPostgres), imported in the first commits of this repository.

**From the course**

- Project structure, database schema and deployment setup
- JWT login and the admin/customer roles
- Product CRUD, with Redis caching
- The first versions of the cart and of order placement
- Admin dashboard and Firestore support chat

**Added or changed by me**

- **Registration:** endpoint, page and duplicate username handling
- **Orders:** fixed overselling, duplicate orders and negative quantities; added order history
- **Cart:** editable quantities, current prices and stock limits
- **Security:** removed the public `admin/admin` account, stopped passwords from reaching the logs, moved keys to environment variables
- **API errors:** input validation and consistent status codes and messages
- **Reliability:** the shop keeps working when Redis is down
- **Maintenance:** automated tests, CI, dependency upgrades, a working Docker Compose setup and faster startup

I used Claude Code as an AI assistant for the review and for the changes after registration.

## Problems worth a closer look

**Selling the last item twice.** Two simultaneous orders could both read "stock: 1" and both succeed. Orders now lock the product rows (`SELECT ... FOR UPDATE`), always in id order so that two orders cannot deadlock. A test on a real PostgreSQL makes five buyers compete for one item; without the lock, all five succeed.

**Paying twice for one cart.** A lost response makes people click again. Each cart carries a request id, and the API returns the existing order when it sees the same id again. A unique index backs this up.

**Price changes during checkout.** The server always calculates the total from the database. The browser also sends the total the customer confirmed, and the order is rejected with `409` if the two differ.

**A cache that could take the shop down.** When Redis was unreachable, product requests hung. Cache errors are now logged and the data comes from PostgreSQL.

## API

| Method | Path | Access |
|---|---|---|
| `POST` | `/api/auth/register`, `/api/auth/login` | Public |
| `GET` | `/api/products`, `/api/products/{id}` | Logged in |
| `POST` | `/api/products` | Admin |
| `PUT`, `DELETE` | `/api/products/{id}` | Admin |
| `DELETE` | `/api/products` | Admin |
| `GET`, `POST` | `/api/orders` | Logged in, own orders only |
| `GET` | `/api/admin/dashboard` | Admin |

Handled errors return `{"message": "..."}`. User-facing messages are in Romanian.

## Run locally

You need Docker and Node.js 24.

1. Copy `.env.example` to `.env` and set `JWT_SECRET` (at least 32 characters) and `ADMIN_PASSWORD` (at least 12).
2. Start PostgreSQL, Redis and the API on `http://localhost:8080`:

   ```sh
   docker compose up --build
   ```

3. Copy `frontend/.env.example` to `frontend/.env`. The Firebase key is only needed for the chat.
4. In a second terminal, start the frontend and open the address it prints:

   ```sh
   cd frontend
   npm install
   npm run dev
   ```

Log in as `admin` with your `ADMIN_PASSWORD`, or register a customer account.

To run the API without Docker Compose, see [`backend/shop/.env.example`](backend/shop/.env.example) for its environment variables.

## Tests

The backend tests need Java 21 and a running Docker, because they start a temporary PostgreSQL.

```sh
cd backend/shop
sh gradlew test
```

On Windows, use `.\gradlew.bat test`.

```sh
cd frontend
npm test
```

GitHub Actions runs both suites and both builds on every push.

## Known limitations

- The support chat is not connected to the shop login. It needs Firebase Authentication before real use.
- There is no payment step, and orders have no status.
- Products and order history are not paginated.
- The cart is stored in the browser, so it does not follow the user to another device.
- An admin who saves a product while it is being bought can overwrite its new stock.
- Spring Boot 3.5 no longer receives free updates. The next step is Spring Boot 4.

## Course resources

- [Project requirements](https://alexandrugh.github.io/AC_Inginerie_Software_2025-2026/)
- [Project documentation](https://alexandrugh.github.io/Shop-Project-Documentation/)
- [React documentation](https://alexandrugh.github.io/react-project-doc/)
