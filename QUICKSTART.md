# Quick Start Guide

Get your stock exchange up and running in 5 minutes!

## 🚀 Quick Start

### 1. Build and Run

```bash
# Build
mvn clean install

# Run
mvn spring-boot:run
```

The exchange will start on `http://localhost:8080`

### 2. Test the Exchange

#### Place a Buy Order

```bash
curl -X POST http://localhost:8080/api/v1/orders \
  -H "Content-Type: application/json" \
  -d '{
    "symbol": "AAPL",
    "side": "BUY",
    "price": 15000,
    "orderType": "LIMIT",
    "quantity": 100,
    "userId": 1
  }'
```

Save the `orderId` from the response!

#### Place a Matching Sell Order

```bash
curl -X POST http://localhost:8080/api/v1/orders \
  -H "Content-Type: application/json" \
  -d '{
    "symbol": "AAPL",
    "side": "SELL",
    "price": 15000,
    "orderType": "LIMIT",
    "quantity": 50,
    "userId": 2
  }'
```

The orders will match automatically! 🎉

#### Check Order Status

```bash
curl http://localhost:8080/api/v1/orders/{orderId}
```

#### View Market Data

```bash
# L1 (Best Bid/Ask)
curl http://localhost:8080/api/v1/marketdata/l1/AAPL

# L2 (Order Book)
curl http://localhost:8080/api/v1/marketdata/orderbook/AAPL?depth=10

# Candlesticks
curl http://localhost:8080/api/v1/marketdata/candles/AAPL?interval=60
```

## 🐳 Docker

### Run with Docker Compose

```bash
# Start PostgreSQL, Prometheus, and Grafana
docker-compose up -d

# Build Docker image
docker build -t stock-exchange .

# Run container
docker run -p 8080:8080 \
  -e SPRING_PROFILES_ACTIVE=prod \
  -e DB_USERNAME=exchange \
  -e DB_PASSWORD=exchange123 \
  stock-exchange
```

### Access Services

- **Stock Exchange**: http://localhost:8080
- **Prometheus**: http://localhost:9090
- **Grafana**: http://localhost:3000 (admin/admin)
- **H2 Console**: http://localhost:8080/h2-console (dev only)

## 📊 Complete Trading Example

```bash
# 1. Place multiple buy orders
curl -X POST http://localhost:8080/api/v1/orders \
  -H "Content-Type: application/json" \
  -d '{"symbol":"AAPL","side":"BUY","price":15000,"orderType":"LIMIT","quantity":100,"userId":1}'

curl -X POST http://localhost:8080/api/v1/orders \
  -H "Content-Type: application/json" \
  -d '{"symbol":"AAPL","side":"BUY","price":14900,"orderType":"LIMIT","quantity":200,"userId":1}'

# 2. Place multiple sell orders
curl -X POST http://localhost:8080/api/v1/orders \
  -H "Content-Type: application/json" \
  -d '{"symbol":"AAPL","side":"SELL","price":15010,"orderType":"LIMIT","quantity":150,"userId":2}'

curl -X POST http://localhost:8080/api/v1/orders \
  -H "Content-Type: application/json" \
  -d '{"symbol":"AAPL","side":"SELL","price":14990,"orderType":"LIMIT","quantity":80,"userId":2}'

# 3. View the order book
curl http://localhost:8080/api/v1/marketdata/orderbook/AAPL?depth=5

# Expected output:
# {
#   "symbol": "AAPL",
#   "bids": [
#     {"price": 15000, "quantity": 100},
#     {"price": 14900, "quantity": 200}
#   ],
#   "asks": [
#     {"price": 14990, "quantity": 80},
#     {"price": 15010, "quantity": 150}
#   ]
# }

# 4. Place a market-sweeping order
curl -X POST http://localhost:8080/api/v1/orders \
  -H "Content-Type: application/json" \
  -d '{"symbol":"AAPL","side":"BUY","price":15020,"orderType":"LIMIT","quantity":250,"userId":3}'

# This will match with the sell orders at 14990 and 15010!

# 5. Check the updated order book
curl http://localhost:8080/api/v1/marketdata/orderbook/AAPL?depth=5
```

## 🧪 Run Tests

```bash
# Run all tests
mvn test

# Run specific test
mvn test -Dtest=OrderBookTest

# Run with coverage
mvn test jacoco:report
```

## 📈 Monitor Performance

### Application Metrics

```bash
# Health check
curl http://localhost:8080/actuator/health

# All metrics
curl http://localhost:8080/actuator/metrics

# Specific metric (e.g., JVM memory)
curl http://localhost:8080/actuator/metrics/jvm.memory.used

# Prometheus format
curl http://localhost:8080/actuator/prometheus
```

### View Logs

```bash
# Tail application logs
tail -f logs/stock-exchange.log

# Filter for specific component
tail -f logs/stock-exchange.log | grep MatchingEngine
```

## 🔧 Configuration

### Change Server Port

```bash
mvn spring-boot:run -Dspring-boot.run.arguments=--server.port=9090
```

### Enable Debug Logging

```bash
mvn spring-boot:run -Dspring-boot.run.arguments=--logging.level.com.stockexchange=DEBUG
```

### Use Production Profile

```bash
mvn spring-boot:run -Dspring-boot.run.profiles=prod
```

## 💡 Tips

1. **User IDs**: Different user IDs represent different traders
2. **Prices**: Stored as cents (15000 = $150.00)
3. **Quantities**: Number of shares
4. **Symbols**: Automatically converted to uppercase
5. **Wallet**: Each user starts with $100,000 in test mode

## 🐛 Troubleshooting

### Port Already in Use

```bash
# Check what's using port 8080
lsof -i :8080

# Kill the process
kill -9 <PID>

# Or use a different port
mvn spring-boot:run -Dspring-boot.run.arguments=--server.port=9090
```

### Out of Memory

Increase JVM memory:
```bash
export MAVEN_OPTS="-Xmx2g"
mvn spring-boot:run
```

### Database Issues

Reset the H2 database:
```bash
# Just restart the application (in-memory database)
```

## 📚 Next Steps

- Read the full [README.md](README.md) for architecture details
- Explore the API with Postman or curl
- Monitor metrics with Prometheus and Grafana
- Write your own trading strategies!

## 🎯 Example Trading Strategies

### Market Making

```bash
# Place orders on both sides
curl -X POST http://localhost:8080/api/v1/orders \
  -H "Content-Type: application/json" \
  -d '{"symbol":"AAPL","side":"BUY","price":14990,"orderType":"LIMIT","quantity":100,"userId":1}'

curl -X POST http://localhost:8080/api/v1/orders \
  -H "Content-Type: application/json" \
  -d '{"symbol":"AAPL","side":"SELL","price":15010,"orderType":"LIMIT","quantity":100,"userId":1}'

# Earn the spread when both fill!
```

### Arbitrage Detection

```bash
# Monitor order book for price discrepancies
watch -n 1 'curl -s http://localhost:8080/api/v1/marketdata/orderbook/AAPL?depth=5'
```

Happy Trading! 🚀📈
