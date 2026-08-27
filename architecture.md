# Architecture

```text
TCP clients
    |
    v
ServerSocketChannel
    |
    v
Selector / NIO event loop
    |
    +---- accept ---> ClientConnection
    |
    +---- read -----> RESP parser ---> complete commands
                         |
                         v
                    worker pool
                         |
                         v
                  CommandProcessor
                         |
                         v
                     RedisStore
                         |
                         v
                   queued response
                         |
                         v
                       write
```

## Connection lifecycle

Each accepted `SocketChannel` is put into non-blocking mode and registered with the selector. `ClientConnection` keeps an input accumulator so a command split across multiple TCP reads can be reconstructed. Parsed commands are submitted to a fixed executor rather than being executed on the selector thread.

## Storage

`RedisStore` uses a `ConcurrentHashMap<String, Entry>`. An entry contains the value and an absolute expiration time. Reads lazily remove expired keys, while a scheduled reaper performs periodic cleanup.

## Protocol

The parser handles the array + bulk-string form commonly used for Redis commands, for example:

```text
*2\r\n
$4\r\nGET\r\n
$3\r\nkey\r\n
```

Responses are encoded as simple strings, integers, errors, or bulk strings.
