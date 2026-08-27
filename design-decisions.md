# Design Decisions

## Java NIO instead of one blocking thread per connection

A selector-based event loop lets one thread monitor many sockets without blocking on individual reads. This keeps the networking layer explicit and demonstrates low-level I/O concepts useful for a systems-oriented portfolio project.

## Worker pool for command execution

The selector should stay responsive, so complete commands are handed to a fixed-size executor. The store itself is thread-safe through `ConcurrentHashMap`.

## Per-connection input buffering

TCP does not preserve application message boundaries. A request may arrive in multiple reads or several requests may arrive in one read, so each connection accumulates bytes and drains only complete RESP commands.

## TTL as an absolute timestamp

Expiration is represented by an absolute millisecond timestamp. This makes checking whether a key has expired straightforward and keeps the storage entry self-contained.

## Scope is intentionally limited

This implementation does not attempt to clone all of Redis. The smaller command surface keeps the project understandable while leaving room for future extensions such as lists, hashes, persistence, replication, authentication, or richer RESP support.
