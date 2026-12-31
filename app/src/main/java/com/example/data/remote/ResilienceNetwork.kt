package com.example.data.remote

import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.asCoroutineDispatcher
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Semaphore
import kotlinx.coroutines.sync.withPermit
import okhttp3.Interceptor
import okhttp3.Response
import java.io.IOException
import java.util.ArrayDeque
import java.util.concurrent.ConcurrentHashMap
import java.util.concurrent.Executors
import java.util.concurrent.TimeUnit

/**
 * Thrown immediately when an upstream host's circuit breaker is OPEN so repositories
 * roll back / fail over to cached data or secondary upstreams in <1ms.
 */
class CircuitOpenException(
    val host: String,
    val retryAfterMs: Long,
) : IOException("Circuit breaker OPEN for $host (retry in ${retryAfterMs}ms)")

enum class CircuitState {
    CLOSED,
    OPEN,
    HALF_OPEN,
}

/**
 * Thread-safe per-host circuit breaker preventing cascading stalls on flaky endpoints.
 */
class HostCircuitBreaker(
    private val failureThreshold: Int = 4,
    private val cooldownMs: Long = 20_000L,
    private val clockMs: () -> Long = System::currentTimeMillis,
) : Interceptor {

    private data class HostBucket(
        var state: CircuitState = CircuitState.CLOSED,
        var consecutiveFailures: Int = 0,
        var openedAtMs: Long = 0L,
        var halfOpenProbeInFlight: Boolean = false,
    )

    private val buckets = ConcurrentHashMap<String, HostBucket>()

    fun stateOf(host: String): CircuitState {
        val bucket = buckets[host.lowercase()] ?: return CircuitState.CLOSED
        synchronized(bucket) {
            if (bucket.state == CircuitState.OPEN && clockMs() - bucket.openedAtMs >= cooldownMs) {
                return CircuitState.HALF_OPEN
            }
            return bucket.state
        }
    }

    override fun intercept(chain: Interceptor.Chain): Response {
        val request = chain.request()
        val host = request.url.host.lowercase()
        val bucket = buckets.getOrPut(host) { HostBucket() }

        var isHalfOpenProbe = false
        synchronized(bucket) {
            val now = clockMs()
            when (bucket.state) {
                CircuitState.OPEN -> {
                    val elapsed = now - bucket.openedAtMs
                    if (elapsed < cooldownMs) {
                        throw CircuitOpenException(host = host, retryAfterMs = cooldownMs - elapsed)
                    }
                    bucket.state = CircuitState.HALF_OPEN
                    bucket.halfOpenProbeInFlight = true
                    isHalfOpenProbe = true
                }
                CircuitState.HALF_OPEN -> {
                    if (bucket.halfOpenProbeInFlight) {
                        throw CircuitOpenException(host = host, retryAfterMs = 1_000L)
                    }
                    bucket.halfOpenProbeInFlight = true
                    isHalfOpenProbe = true
                }
                CircuitState.CLOSED -> Unit
            }
        }

        try {
            val response = chain.proceed(request)
            val isServerFault = response.code >= 500 || response.code == 429
            synchronized(bucket) {
                if (isHalfOpenProbe) {
                    bucket.halfOpenProbeInFlight = false
                }
                if (isServerFault) {
                    recordFailureLocked(bucket)
                } else {
                    bucket.consecutiveFailures = 0
                    bucket.state = CircuitState.CLOSED
                }
            }
            return response
        } catch (e: IOException) {
            // Respect explicit coroutine/user cancellations without tripping the circuit
            if (!chain.call().isCanceled()) {
                synchronized(bucket) {
                    if (isHalfOpenProbe) {
                        bucket.halfOpenProbeInFlight = false
                    }
                    recordFailureLocked(bucket)
                }
            } else if (isHalfOpenProbe) {
                synchronized(bucket) {
                    bucket.halfOpenProbeInFlight = false
                }
            }
            throw e
        }
    }

    private fun recordFailureLocked(bucket: HostBucket) {
        bucket.consecutiveFailures += 1
        if (bucket.state == CircuitState.HALF_OPEN || bucket.consecutiveFailures >= failureThreshold) {
            bucket.state = CircuitState.OPEN
            bucket.openedAtMs = clockMs()
        }
    }
}

/**
 * Per-host sliding-window rate limiter respecting upstream API quotas (e.g. AniList 90 req/min).
 */
class HostRateLimiter(
    private val clockMs: () -> Long = System::currentTimeMillis,
    private val sleeper: (Long) -> Unit = { ms -> Thread.sleep(ms) },
) : Interceptor {

    private data class Quota(val maxRequests: Int, val windowMs: Long)

    private val windows = ConcurrentHashMap<String, ArrayDeque<Long>>()

    private fun quotaFor(host: String): Quota = when {
        host.contains("anilist") -> Quota(maxRequests = 55, windowMs = 60_000L)
        host.contains("megaplay") -> Quota(maxRequests = 16, windowMs = 4_000L)
        host.contains("soraix") -> Quota(maxRequests = 30, windowMs = 8_000L)
        else -> Quota(maxRequests = 30, windowMs = 10_000L)
    }

    override fun intercept(chain: Interceptor.Chain): Response {
        val request = chain.request()
        val host = request.url.host.lowercase()
        val quota = quotaFor(host)
        val queue = windows.getOrPut(host) { ArrayDeque() }

        while (!chain.call().isCanceled()) {
            var waitMs = 0L
            synchronized(queue) {
                val now = clockMs()
                while (queue.isNotEmpty() && now - queue.first() >= quota.windowMs) {
                    queue.removeFirst()
                }
                if (queue.size < quota.maxRequests) {
                    queue.addLast(now)
                    waitMs = 0L
                } else {
                    val oldest = queue.first()
                    waitMs = (quota.windowMs - (now - oldest)).coerceAtLeast(25L)
                }
            }
            if (waitMs <= 0L) break
            try {
                sleeper(waitMs.coerceAtMost(2_000L))
            } catch (_: InterruptedException) {
                Thread.currentThread().interrupt()
                throw IOException("Interrupted while rate-limiting $host")
            }
        }

        return chain.proceed(request)
    }
}

/**
 * Applies explicit per-endpoint connect/read/write timeouts for every API path.
 */
class PerEndpointTimeoutInterceptor : Interceptor {
    override fun intercept(chain: Interceptor.Chain): Response {
        val request = chain.request()
        val host = request.url.host.lowercase()
        val path = request.url.encodedPath.lowercase()

        val (connectSec, readSec, writeSec) = when {
            host.contains("megaplay") -> Triple(4, 5, 4)
            path.startsWith("/api/stream") || path.startsWith("/api/subtitles") -> Triple(10, 18, 12)
            path.startsWith("/api/pages") || path.startsWith("/api/chapters") -> Triple(10, 16, 12)
            else -> Triple(10, 14, 12)
        }

        return chain
            .withConnectTimeout(connectSec, TimeUnit.SECONDS)
            .withReadTimeout(readSec, TimeUnit.SECONDS)
            .withWriteTimeout(writeSec, TimeUnit.SECONDS)
            .proceed(request)
    }
}

/**
 * Fast TTL + bounded-size in-memory response cache paired with Room SQLite disk persistence.
 */
class MemoryTtlCache<K : Any, V : Any>(
    private val maxEntries: Int = 64,
    private val clockMs: () -> Long = System::currentTimeMillis,
) {
    private data class Entry<V>(
        val value: V,
        val expiresAtMs: Long,
        var lastAccessMs: Long,
    )

    private val store = ConcurrentHashMap<K, Entry<V>>()

    fun getIfFresh(key: K): V? {
        val entry = store[key] ?: return null
        val now = clockMs()
        if (now >= entry.expiresAtMs) {
            store.remove(key, entry)
            return null
        }
        entry.lastAccessMs = now
        return entry.value
    }

    fun put(key: K, value: V, ttlMs: Long) {
        val now = clockMs()
        store[key] = Entry(
            value = value,
            expiresAtMs = now + ttlMs.coerceAtLeast(1_000L),
            lastAccessMs = now,
        )
        if (store.size > maxEntries) {
            pruneOldest()
        }
    }

    fun invalidate(key: K) {
        store.remove(key)
    }

    fun clear() {
        store.clear()
    }

    private fun pruneOldest() {
        val now = clockMs()
        store.entries.removeIf { it.value.expiresAtMs <= now }
        while (store.size > maxEntries) {
            val lruKey = store.entries.minByOrNull { it.value.lastAccessMs }?.key ?: break
            store.remove(lruKey)
        }
    }
}

/**
 * Bounded coroutine work queue for non-critical background jobs (cache warming,
 * reminder scheduling, prefetch) so heavy work never starves UI or foreground streams.
 */
class BackgroundWorkQueue(
    maxConcurrent: Int = 2,
) {
    private val executor = Executors.newFixedThreadPool(maxConcurrent) { runnable ->
        Thread(runnable, "soraix-work-queue").apply { isDaemon = true }
    }
    val dispatcher: CoroutineDispatcher = executor.asCoroutineDispatcher()
    private val scope = CoroutineScope(SupervisorJob() + dispatcher)
    private val semaphore = Semaphore(maxConcurrent)

    fun enqueue(block: suspend () -> Unit) {
        scope.launch {
            semaphore.withPermit {
                runCatching { block() }
            }
        }
    }
}
