package edu.smartuniversity.server.concurrency;

import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.ConcurrentMap;
import java.util.concurrent.locks.ReentrantLock;

/**
 * Per-course locks used to serialize the critical "last seat" registration window.
 *
 * <p>Two students registering for the last seat must not both succeed. The database transaction
 * plus a row lock is the authoritative guard; this manager adds an in-process guard and keeps the
 * intent obvious. See {@code docs/architecture.md}.
 *
 * <p>TODO(logic): wire {@link #lockFor(int)} into the registration service together with the
 * database transaction (owner: server logic &amp; integration).</p>
 */
public final class CourseLockManager {

    private final ConcurrentMap<Integer, ReentrantLock> locks = new ConcurrentHashMap<>();

    /** Returns the lock for a course, creating it on first use. */
    public ReentrantLock lockFor(int courseId) {
        return locks.computeIfAbsent(courseId, ignored -> new ReentrantLock());
    }

    /** Removes a course lock once no thread holds or waits for it. */
    public void release(int courseId) {
        locks.computeIfPresent(courseId, (id, lock) ->
                lock.isLocked() || lock.hasQueuedThreads() ? lock : null);
    }

    public int trackedCourses() {
        return locks.size();
    }
}
