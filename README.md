# Mini RedisA small Redis-compatible in-memory database server implemented in Java 17.

This is the result of refactoring and extending the uploaded code to the repository, adding tests, writing documentation, dockerizing the project, and preparing a benchmark script.

## Features
Built-in features include the following.

- Non-blocking java nio server with selector
- Thread pool for processing commands
- RESP parsing andRESP formatting
- Concurrent in-memory store
- Expiring keys using EX and PX timeouts
- Supported commands: PING, ECHO, SET, GET, DEL, EXISTS, COMMAND
- Partial reading of TCP packets for each connection
- Queuing of outgoing packets for non-blocking writing

The command set is deliberately limited, and this is not a complete Redis implementation.

## Project structure
```

mini-redis/
├── pom.xml
├── Dockerfile
├── README.md
├── docs/
│   ├── architecture.md
│   └── design-decisions.md
├── benchmarks/
│   └── basic_benchmark.py
├── scripts/
│   └── run.sh
└── src/
├── main/java/com/example/miniredis/
│   ├── RedisServer.java
│   ├── ClientConnection.java
│   ├── RespParser.java
│   ├── RedisStore.java
│   └── CommandProcessor.java
└── test/java/com/example/miniredis/
├── RespParserTest.java
├── RedisStoreTest.java
└── CommandProcessorTest.java
└── .github/workflows/ci.yml
```

## Running the server
It is necessary to have Java version 17+ and Maven installed. To run the server, execute the following commands:
```
mvn clean test
mvn package

java -jar target/mini-redis-1.0.0.jar
```
By default, the server runs on port 6379. To specify a different port, pass it as the first argument when launching the server:
```
java -jar target/mini-redis-1.0.0.jar 6380
```
## Testing the server
If redis-cli is installed on the system, it is possible to issue commands directly to the server:
```
redis-cli -p 6379 PING
redis-cli -p 6379 SET name "Mini Redis"
redis-cli -p 6379 GET name
redis-cli -p 6379 SET temporary hello EX 5
redis-cli -p 6379 EXISTS name
redis-cli -p 6379 DEL name
```
## Using Docker
To build an image and run a container:
```
docker build -t mini-redis .
docker run --rm -p 6379:6379 mini-redis
```
## Benchmark
To run the benchmark, start the server and execute the following command:
```
python benchmarks/basic_benchmark.py
```
The script uses only the standard library and sends commands via a TCP socket. The script is very simple and was created solely for the purpose of reproducing results.
## CV description
Mini Redis: Java NIO In-Memory Database Server
Built a Redis-compatible in-memory database from scratch with Java NIO, a selector-based event loop, a thread pool for processing commands, RESP parser, concurrent storage, and key expiration. In addition, tests were written, documentation was made, the project was dockerized, and a benchmark was prepared.