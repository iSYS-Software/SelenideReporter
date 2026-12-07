package de.isys.selrep;

import org.junit.platform.launcher.LauncherSession;
import org.junit.platform.launcher.LauncherSessionListener;

import java.util.Map;

/**
 * Enables JUnit's parallel execution of test classes when several shards are defined, with one thread per shard.
 * Registered automatically via {@code META-INF/services}. JUnit configuration parameters that are already set as
 * System Properties are left untouched, so they can be used to override this behavior.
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
                "junit.jupiter.execution.parallel.config.fixed.parallelism", String.valueOf(shards.getParallelism()),
                "junit.jupiter.execution.parallel.config.fixed.max-pool-size", String.valueOf(shards.getParallelism())
        ).forEach((key, value) -> {
            if (System.getProperty(key) == null) {
                System.setProperty(key, value);
            }
        });
        System.out.println("Sharding: " + shards);
    }

}
