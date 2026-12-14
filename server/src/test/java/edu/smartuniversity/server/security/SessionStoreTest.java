package edu.smartuniversity.server.security;

import edu.smartuniversity.shared.models.Role;
import edu.smartuniversity.shared.models.User;
import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
import java.util.concurrent.atomic.AtomicInteger;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

class SessionStoreTest {

    private static User user(int id) {
        return new User(id, "user" + id, "hash", "User " + id, "user" + id + "@uni.edu", Role.STUDENT);
    }

    @Test
    void createsAndFindsASession() {
        SessionStore store = new SessionStore();

        Session session = store.create(user(1));

        assertFalse(session.token().isBlank());
        assertEquals(1, session.userId());
        assertEquals(Role.STUDENT, session.role());
        assertTrue(store.find(session.token()).isPresent());
        assertEquals(1, store.size());
    }

    @Test
    void everyLoginGetsADifferentToken() {
        SessionStore store = new SessionStore();

        Session first = store.create(user(1));
        Session second = store.create(user(1));

        assertNotEquals(first.token(), second.token());
        assertEquals(2, store.size());
    }

    @Test
    void rejectsMissingAndUnknownTokens() {
        SessionStore store = new SessionStore();

        assertFalse(store.find(null).isPresent());
        assertFalse(store.find("").isPresent());
        assertFalse(store.find("does-not-exist").isPresent());
    }

    @Test
    void removeInvalidatesTheToken() {
        SessionStore store = new SessionStore();
        Session session = store.create(user(1));

        store.remove(session.token());
        store.remove("unknown-token");

        assertFalse(store.find(session.token()).isPresent());
        assertEquals(0, store.size());
    }

    @Test
    void removeByUserIdInvalidatesEverySessionOfThatUserOnly() {
        SessionStore store = new SessionStore();
        Session first = store.create(user(1));
        Session second = store.create(user(1));
        Session other = store.create(user(2));

        store.removeByUserId(1);

        assertFalse(store.find(first.token()).isPresent());
        assertFalse(store.find(second.token()).isPresent());
        assertTrue(store.find(other.token()).isPresent());
        assertEquals(1, store.size());
    }

    @Test
    void worksWhenManyThreadsUseItAtOnce() throws Exception {
        SessionStore store = new SessionStore();
        int threads = 8;
        int perThread = 50;
        AtomicInteger nextId = new AtomicInteger();
        ExecutorService pool = Executors.newFixedThreadPool(threads);
        List<Future<?>> tasks = new ArrayList<>();

        for (int i = 0; i < threads; i++) {
            tasks.add(pool.submit(() -> {
                for (int j = 0; j < perThread; j++) {
                    Session session = store.create(user(nextId.incrementAndGet()));
                    assertTrue(store.find(session.token()).isPresent());
                }
            }));
        }
        for (Future<?> task : tasks) {
            task.get();
        }
        pool.shutdown();

        assertEquals(threads * perThread, store.size());
    }
}
