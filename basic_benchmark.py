#!/usr/bin/env python3
import socket
import statistics
import sys
import time

HOST = "127.0.0.1"
PORT = int(sys.argv[1]) if len(sys.argv) > 1 else 6379
ITERATIONS = int(sys.argv[2]) if len(sys.argv) > 2 else 1000


def command(*parts: str) -> bytes:
    encoded = [p.encode() for p in parts]
    out = f"*{len(encoded)}\r\n".encode()
    for item in encoded:
        out += f"${len(item)}\r\n".encode() + item + b"\r\n"
    return out

latencies_ms = []
with socket.create_connection((HOST, PORT), timeout=2) as sock:
    request = command("PING")
    for _ in range(ITERATIONS):
        start = time.perf_counter_ns()
        sock.sendall(request)
        sock.recv(64)
        latencies_ms.append((time.perf_counter_ns() - start) / 1_000_000)

print(f"iterations={ITERATIONS}")
print(f"avg_ms={statistics.mean(latencies_ms):.3f}")
print(f"p50_ms={statistics.median(latencies_ms):.3f}")
print(f"min_ms={min(latencies_ms):.3f}")
print(f"max_ms={max(latencies_ms):.3f}")
