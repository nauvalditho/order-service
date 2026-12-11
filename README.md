# Order Service

## What this does

Before an order is placed, the Order Service asks another system, the Inventory Service, whether the product is in stock.

Sometimes the Inventory Service is slow or briefly down. If the Order Service just waited for it, customers would be stuck too, and a problem in one system would spread to the other. So the Order Service handles it like this:

- It doesn't wait forever. Each question to the Inventory Service gets 1 second to answer.
- If it gets no answer or an error, it tries again up to 2 more times, because short hiccups usually fix themselves.
- If it still gets no answer, it gives a safe reply: "we can't confirm the stock, so don't place the order yet."

## How to run

You need Java 17. You don't need to install Maven: the project downloads it the first time you run it.

Run the tests:

```shell
./mvnw test          # on Windows: mvnw.cmd test
```

Start the app:

```shell
./mvnw quarkus:dev
```

The app expects the Inventory Service at `http://localhost:8081`. To use a different address, set `INVENTORY_SERVICE_URL` before starting.

Check a product:

```shell
curl "http://localhost:8080/api/orders/check/P-001?quantity=2"
```

The reply says whether the order can go ahead (`orderable`) and whether the stock info came from the safe fallback (`inventoryDegraded`).

## What the tests check

The tests start a pretend Inventory Service, so nothing else needs to be running. They check that:

- a normal answer comes straight through
- after a failure or a slow answer, the next try succeeds
- if the Inventory Service keeps failing or is too slow, the safe reply comes back within a few seconds
- a bad request (like 400 Bad Request) is not tried again, because asking again won't change the answer

## Why these settings

**Wait 1 second per try.** A stock check normally takes a fraction of a second. If there's no answer after a full second, something is wrong, and waiting longer only keeps the customer waiting.

**Try again up to 2 more times, about 0.2 seconds apart.** Most short problems, like a server restarting or a dropped connection, clear up within moments. The gap between tries is slightly random, so many order servers don't all call back at the same instant. No new try starts after 3 seconds, so the longest a customer waits is about 3.5 seconds.

**Bad requests are not retried.** If the Inventory Service says the question itself is wrong (for example, an unknown product), asking again gets the same answer, so that error goes straight back to the caller.

**If all tries fail, treat the stock as zero.** When we can't confirm the stock, the safest choice is not to sell. Selling something we might not have is worse than asking the customer to try again a bit later. The fallback reply has the same shape as a normal one, so nothing else needs special handling. It's also marked (`inventoryDegraded: true`) and logged as a warning, so it's easy to spot.

## Why not retry forever?

Trying until it works sounds safer, but in a live system it usually makes things worse:

- When the Inventory Service is struggling, every order server keeps calling it again and again. That extra traffic can stop it from ever recovering.
- Every waiting request takes up part of the Order Service. Once there are enough of them, the Order Service stops responding to everyone, not just the orders that need a stock check.
- Customers are left waiting with no end in sight.
- For actions that change something, like reserving stock or taking a payment, trying again after a timeout can do it twice.
- Errors that will never fix themselves, like a wrong address, get retried forever and hide the real problem.

So retries need a limit, a short pause between tries, and a fallback for when they run out. In production you would usually also add a "circuit breaker", which stops calling a service for a while once it keeps failing.

## Project layout

- `client/InventoryClient`: calls the Inventory Service
- `service/impl/InventoryServiceImpl`: the timeout, retry and fallback rules
- `resource/OrderResource`: the stock-check endpoint above
- `dto/ProductDto`: the product stock data
- `src/test`: the tests and the pretend Inventory Service
