package de.isys.selrep;

import org.junit.platform.launcher.LauncherSession;
import org.junit.platform.launcher.LauncherSessionListener;

import java.util.Map;

/**
 * Enables JUnit's parallel execution of test classes when several shards are defined, with a parallelism of one
 * per shard. Registered automatically via {@code META-INF/services}. JUnit configuration parameters that are 
 * already set as System Properties are left untouched, so they can be used to override this behavior.
 * <p>
 * The maximum pool size is deliberately left at JUnit's default: a thread waiting for the lock of its shard (see
 * {@link ShardLocks}) must not keep test classes of other shards from running, so JUnit needs to be able to start
 * additional threads. The locks still ensure that at most one test class per shard runs at any time.
 */
public class ShardParallelism implements LauncherSessionListener {

    @Override
    public void launcherSessionOpened(LauncherSession session) {
        Shards shards;
        try {
            shards = Shards.current();
        }
        catch (UITestException ex) {
            // misconfiguration is reported for each test class by ShardCondition
            return;
        }
        if (!shards.isParallel()) {
            return;
        }
        Map.of(
                "junit.jupiter.execution.parallel.enabled", "true",
                "junit.jupiter.execution.parallel.mode.default", "same_thread",
                "junit.jupiter.execution.parallel.mode.classes.default", "concurrent",
                "junit.jupiter.execution.parallel.config.strategy", "fixed",
                "junit.jupiter.execution.parallel.config.fixed.parallelism", String.valueOf(shards.getParallelism())
        ).forEach((key, value) -> {
            if (System.getProperty(key) == null) {
                System.setProperty(key, value);
            }
        });
        System.out.println("Sharding: " + shards);
    }

}
