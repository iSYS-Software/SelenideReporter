package de.isys.selrep;

import org.junit.jupiter.api.Test;

import java.util.Properties;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

public class ShardsTest {

    static class Unannotated {
    }

    @Shard(2)
    static class InShard2 {
    }

    static class InheritsShard2 extends InShard2 {
    }

    @Shard(7)
    static class InShard7 {
    }

    private static Shards shards(String... keyValues) {
        Properties properties = new Properties();
        for (int i = 0; i < keyValues.length; i += 2) {
            properties.setProperty(keyValues[i], keyValues[i + 1]);
        }
        return Shards.from(properties);
    }

    @Test
    public void withoutDefinitionsShardingIsOff() {
        Shards shards = shards("BASE.URL", "http://localhost:8080");
        assertFalse(shards.isActive());
        assertFalse(shards.isParallel());
        assertEquals(1, shards.getParallelism());
        assertTrue(shards.runs(Unannotated.class));
        assertTrue(shards.runs(InShard7.class));
        assertThrows(UITestException.class, () -> shards.shardOf(Unannotated.class));
    }

    @Test
    public void definitionsRunAllShardsInParallel() {
        Shards shards = shards("UITEST.SHARD.1", "https://stack1", "UITEST.SHARD.2", "http://localhost:8092");
        assertTrue(shards.isParallel());
        assertEquals(2, shards.getParallelism());
        assertTrue(shards.runs(Unannotated.class));
        assertTrue(shards.runs(InShard2.class));
        assertEquals("https://stack1", shards.baseUrlOf(Unannotated.class));
        assertEquals("http://localhost:8092", shards.baseUrlOf(InShard2.class));
        assertEquals("http://localhost:8092", shards.baseUrlOf(InheritsShard2.class));
    }

    @Test
    public void unannotatedClassesBelongToLowestShard() {
        Shards shards = shards("UITEST.SHARD.7", "https://seven", "UITEST.SHARD.2", "https://two");
        assertEquals(2, shards.shardOf(Unannotated.class));
        assertEquals(7, shards.shardOf(InShard7.class));
    }

    @Test
    public void selectedShardRunsAlone() {
        Shards shards = shards("UITEST.SHARD.1", "https://stack1", "UITEST.SHARD.2", "https://stack2", "UITEST.SHARD", "2");
        assertTrue(shards.isActive());
        assertFalse(shards.isParallel());
        assertEquals(1, shards.getParallelism());
        assertFalse(shards.runs(Unannotated.class));
        assertTrue(shards.runs(InShard2.class));
        assertTrue(shards.runs(InheritsShard2.class));
        assertEquals("https://stack2", shards.baseUrlOf(InShard2.class));
    }

    @Test
    public void undefinedShardInAnnotationFails() {
        Shards shards = shards("UITEST.SHARD.1", "https://stack1", "UITEST.SHARD.2", "https://stack2");
        assertThrows(UITestException.class, () -> shards.runs(InShard7.class));
    }

    @Test
    public void misconfigurationFails() {
        assertThrows(UITestException.class, () -> shards("UITEST.SHARD", "1"));
        assertThrows(UITestException.class, () -> shards("UITEST.SHARD.1", "https://stack1", "UITEST.SHARD", "2"));
        assertThrows(UITestException.class, () -> shards("UITEST.SHARD.1", "https://stack1", "UITEST.SHARD", "x"));
        assertThrows(UITestException.class, () -> shards("UITEST.SHARD.1", " "));
    }

    @Test
    public void unrelatedPropertiesAreIgnored() {
        Shards shards = shards("UITEST.SHARD.1", "https://stack1", "UITEST.SHARD.1.foo", "bar", "UITEST.SHARDX", "y");
        assertEquals(1, shards.getParallelism());
    }

}
