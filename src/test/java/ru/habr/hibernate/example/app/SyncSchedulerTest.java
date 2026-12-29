package ru.habr.hibernate.example.app;

import org.example.app.SyncScheduler;
import org.example.dto.ParsedPublicationDto;
import org.example.parser.HabrParser;
import org.example.service.HabrSyncService;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.ScheduledExecutorService;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.concurrent.atomic.AtomicLongArray;

import static org.junit.jupiter.api.Assertions.*;

class SyncSchedulerTest {

    @Test
    @DisplayName("Периодичность: планировщик повторно запускает задачу через заданный интервал")
    void runsTaskPeriodically() throws InterruptedException {
        int expectedCalls = 3;
        long interval = 100;

        CountDownLatch latch = new CountDownLatch(expectedCalls);
        AtomicInteger calls = new AtomicInteger();
        AtomicLongArray callTimes = new AtomicLongArray(expectedCalls);

        HabrParser parser = () -> {
            int callNumber = calls.getAndIncrement();

            if (callNumber < expectedCalls) {
                callTimes.set(callNumber, System.nanoTime());
                latch.countDown();
            }

            return List.of();
        };

        ScheduledExecutorService scheduler =
                new SyncScheduler().start(parser, null, interval, TimeUnit.MILLISECONDS);

        try {
            assertTrue(
                    latch.await(3, TimeUnit.SECONDS),
                    "Задача не была запущена три раза"
            );

            for (int i = 1; i < expectedCalls; i++) {
                long difference = callTimes.get(i) - callTimes.get(i - 1);

                assertTrue(
                        difference >= TimeUnit.MILLISECONDS.toNanos(70),
                        "Между запусками прошло меньше ожидаемого времени"
                );
            }
        }

        finally {
            scheduler.shutdownNow();
            scheduler.awaitTermination(1, TimeUnit.SECONDS);
        }
    }

    @Test
    @DisplayName("Живучесть: после ошибки в первом цикле планировщик продолжает работу")
    void continuesRunningAfterException() throws InterruptedException {
        int expectedCalls = 3;

        CountDownLatch latch = new CountDownLatch(expectedCalls);
        AtomicInteger calls = new AtomicInteger();

        HabrParser parser = () -> {
            int callNumber = calls.incrementAndGet();
            latch.countDown();

            if (callNumber == 1) {
                throw new RuntimeException("Тестовая ошибка парсера");
            }

            return List.of();
        };

        ScheduledExecutorService scheduler =
                new SyncScheduler().start(parser, null, 100, TimeUnit.MILLISECONDS);

        try {
            assertTrue(
                    latch.await(3, TimeUnit.SECONDS),
                    "Планировщик прекратил работу после исключения"
            );

            assertTrue(
                    calls.get() >= expectedCalls,
                    "После ошибки задача не запустилась повторно"
            );
        }

        finally {
            scheduler.shutdownNow();
            scheduler.awaitTermination(1, TimeUnit.SECONDS);
        }
    }
}