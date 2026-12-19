# Adventure game backend

A Spring Boot REST backend for a small location-based adventure game.

## Run and test

Prerequisites: JDK 24 and a reachable PostgreSQL database. The Maven wrapper downloads Maven and dependencies on first use. Configure a **disposable** database using Spring Boot environment overrides; for example, set `SPRING_DATASOURCE_URL` to your JDBC URL and set `SPRING_DATASOURCE_USERNAME` and `SPRING_DATASOURCE_PASSWORD` for that database. The checked-in configuration uses Hibernate `create-drop`, which recreates and drops the schema: do not point it at data you want to keep. Locations, exits, an item and an enemy are initialized at startup.

```sh
sh mvnw spring-boot:run
# In a separate invocation, using a disposable database:
sh mvnw test
```

The existing test loads the Spring application context and therefore also needs the database. Once Maven and dependencies are cached, use `sh mvnw -o test` to run it offline. On Windows, use `mvnw.cmd` instead of `sh mvnw`. The server defaults to `http://localhost:8080`.

## REST routes

`playerId`, `locationId`, and `itemId` are numeric IDs. Start a game first and use the returned player's `id` in subsequent requests. Directions are `N`, `S`, `E`, or `W` (case-insensitive); available exits depend on location.

| Method | Route | Behavior |
| --- | --- | --- |
| POST | `/game/start?playerName=...` | Create and return a player. `playerName` is a request parameter. |
| POST | `/game/{playerId}/move/{direction}` | Move or return a warning/result message. Some hazards require repeating the move. |
| GET | `/game/{playerId}/inventory` | List the player's items. |
| GET | `/game/location/{locationId}/items` | List items at a location. |
| POST | `/game/{playerId}/pickup/{itemId}` | Pick up an available item. |
| POST | `/game/{playerId}/drop/{itemId}` | Drop an item from the player's inventory. |
| POST | `/game/{playerId}/shop/buy` | Buy a light with a coin while in the shop. |
| POST | `/game/{playerId}/reset` | Return the player to the starting location and reset items and enemies globally, affecting other players. |
| GET | `/game/{playerId}/current/location` | Return the current `locationId` and `description`. |

For example:

```sh
curl -X POST 'http://localhost:8080/game/start?playerName=Alex'
curl 'http://localhost:8080/game/1/current/location'
curl -X POST 'http://localhost:8080/game/1/move/W'
```

Replace `1` with the `id` returned when creating the player. The controller allows cross-origin requests from `http://localhost:4200`.
