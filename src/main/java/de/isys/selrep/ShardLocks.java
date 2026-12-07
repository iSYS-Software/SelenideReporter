package de.isys.selrep;

import org.junit.jupiter.api.parallel.ResourceLocksProvider;

import java.util.Collections;
import java.util.Set;

/**
 * Gives each test class an exclusive lock on its shard, so that test classes of the same shard never run
 * concurrently, while test classes of different shards do. Registered for all subclasses of {@link UITest}.
 */
public class ShardLocks implements ResourceLocksProvider {

    private static final String LOCK_PREFIX = "de.isys.selrep.shard.";

    @Override
    public Set<Lock> provideForClass(Class<?> testClass) {
        try {
            Shards shards = Shards.current();
            if (shards.isActive()) {
                return Set.of(new Lock(LOCK_PREFIX + shards.shardOf(testClass)));
            }
        }
        catch (UITestException ex) {
            // misconfiguration is reported for the test class by ShardCondition, not here during scheduling
        }
        return Collections.emptySet();
    }

}
