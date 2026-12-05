/*
 * Copyright 2026 European Union Agency for the Operational Management of Large-Scale IT Systems
 * in the Area of Freedom, Security and Justice (eu-LISA)
 *
 * Licensed under the EUPL, Version 1.2 or – as soon they will be approved by the
 * European Commission - subsequent versions of the EUPL (the "Licence");
 * You may not use this work except in compliance with the Licence.
 * You may obtain a copy at: https://joinup.ec.europa.eu/software/page/eupl
 */

package eu.ecodex.connector.infrastructure.adapter.out.security;

import java.lang.management.ManagementFactory;

/**
 * Measures how many bytes a piece of code allocates on the current thread.
 *
 * <p>Dividing the figure by the size of the payload the code works on gives the number of copies
 * of the payload it makes: a stable figure, unlike the heap usage, which depends on the garbage
 * collector.
 */
@SuppressWarnings({"MissingJavadocMethod"})
public final class AllocationMeter {
    private static final com.sun.management.ThreadMXBean THREADS =
        (com.sun.management.ThreadMXBean) ManagementFactory.getThreadMXBean();

    private AllocationMeter() {
    }

    /**
     * An operation which may throw.
     */
    @FunctionalInterface
    public interface Operation {
        void run() throws Exception;
    }

    /**
     * Runs the operation and returns the number of bytes the current thread allocated meanwhile.
     */
    public static long allocatedBytes(Operation operation) throws Exception {
        var threadId = Thread.currentThread().threadId();
        var before = THREADS.getThreadAllocatedBytes(threadId);
        operation.run();

        return THREADS.getThreadAllocatedBytes(threadId) - before;
    }

    /**
     * Runs the operation and returns how many times the payload size it allocated.
     */
    public static double copiesOf(long payloadSize, Operation operation) throws Exception {
        return (double) allocatedBytes(operation) / payloadSize;
    }
}
