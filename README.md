# TourRoute · Tourism Route Optimizer

TourRoute is an interactive routing lab built with Java 17 and Spring Boot.
It models a sample city as a directed, weighted graph. Compare the route that
accounts for congestion with the shortest route by distance alone.

## Try it locally

Requires JDK 17 or newer and Maven 3.9+. The default demo profile seeds a
temporary H2 database, so you don't need to install MySQL to try it.

```sh
git clone https://github.com/Kirmada121/Tourism_Website.git
cd Tourism_Website
mvn spring-boot:run
```

Open [localhost:8080](http://localhost:8080). Start with **Gateway → Hotel** and
select **Compare both modes** to see how congestion changes the result. Demo
changes reset when you restart the app.

## What the app does

- **Route planner:** Choose two landmarks, swap the endpoints, or compare
  routing modes side by side. The schematic highlights the selected route.
  Results distinguish distance in kilometres from the routing cost.
- **Traffic studio:** Change one directed road, or simulate changes on three
  distinct roads. The UI invalidates the previous route when congestion changes.
- **Signal lab:** Allocate a shared 60-second demo budget proportionally by
  congestion. Remaining seconds go to the largest fractional remainders, so
  the allocation always totals 60 seconds when roads are present.

This is a classroom simulation. The schematic isn't to scale, there is no live
traffic feed, and the signal model is not a real intersection controller.

## How routing works

Dijkstra’s algorithm uses an adjacency list and a minimum-priority queue. The
traffic-aware mode uses `distance × congestion level` as the edge weight
(clear = 1, moderate = 2, heavy = 3). Distance-only mode uses the road distance
as the weight. Each direction is stored separately.

| Endpoint | Purpose |
| --- | --- |
| `GET /api/locations` | List landmarks |
| `GET /api/roads` | List directed roads and congestion |
| `POST /api/route` | Calculate a route |
| `PUT /api/traffic` | Change congestion on one road |
| `GET /api/signals` | Calculate the signal-time allocation |
| `POST /api/simulate` | Advance the traffic simulation |

The UI is plain HTML, CSS, and JavaScript served by the same Spring Boot app
as the JSON API.

## Optional: use MySQL

On a fresh local MySQL 8 database, run `db/mysql-schema.sql` once to
create and seed `tourism_db`. Set `TOURISM_DB_USER` and
`TOURISM_DB_PASSWORD` in your shell or IDE. Optionally set
`TOURISM_DB_URL` if you use a different server or database.

```sh
mvn spring-boot:run -Dspring-boot.run.profiles=mysql
```

Keep database credentials out of Git.

## Tests

```sh
mvn test
```

The integration tests cover the dashboard entry point, both routing modes,
validation, distinct simulation updates, and the signal-time budget.

## Optional: real routes in Dehradun

Open **Real Map** to choose among Clock Tower, Forest Research Institute,
Robber’s Cave, Sahastradhara, and Tapkeshwar Temple. **Open directions in Google
Maps** works without a key. For an in-page map, generate a
[Google Maps Demo Key](https://developers.google.com/maps/demo-key) with your
personal Google account and paste it into the Real Map form. The key is not stored
by TourRoute; it is sent to Google to load Maps. Do not commit it to GitHub.

The prototype requests basic driving routes and an estimated trip duration
without live traffic. The separate **Simulation Lab** continues to run the
project’s own Dijkstra algorithm and does not use Google Maps.
