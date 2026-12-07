package de.isys.selrep;

import java.util.Collections;
import java.util.Properties;
import java.util.SortedMap;
import java.util.TreeMap;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * The shard configuration, as defined by System Properties:
 * <ul>
 * <li>{@code UITEST.SHARD.<n>=<base url>} defines shard n and the base URL of the application stack it runs against.
 * If at least one shard is defined, all shards run in parallel, test classes of the same shard one after another.</li>
 * <li>{@code UITEST.SHARD=<n>} (optional) runs only shard n.</li>
 * </ul>
 * Test classes are assigned to a shard via {@link Shard}, classes without annotation belong to the shard with the
 * lowest number. Without any shard definitions, sharding is off and all test classes run as usual.
 */
public final class Shards {

    static final String SELECTED_SHARD = "UITEST.SHARD";
    static final String SHARD_DEFINITION_PREFIX = SELECTED_SHARD + ".";

    private static final Pattern SHARD_DEFINITION = Pattern.compile(Pattern.quote(SHARD_DEFINITION_PREFIX) + "(\\d+)");

    private final SortedMap<Integer, String> baseUrls;
    private final Integer selected;

    private Shards(SortedMap<Integer, String> baseUrls, Integer selected) {
        this.baseUrls = Collections.unmodifiableSortedMap(baseUrls);
        this.selected = selected;
    }

    private static Shards current;
    private static String misconfiguration;

    /**
     * The shard configuration is read from the System Properties once per JVM, so that all parts of a test run
     * (parallelism, resource locks, skipping, base URLs) agree on it, even if System Properties change later on.
     *
     * @return the shard configuration of this test run
     * @throws UITestException if the shard configuration is invalid
     */
    public static synchronized Shards current() {
        if (current == null && misconfiguration == null) {
            try {
                current = from(System.getProperties());
            }
            catch (UITestException ex) {
                misconfiguration = ex.getMessage();
            }
        }
        if (misconfiguration != null) {
            throw new UITestException(misconfiguration);
        }
        return current;
    }

    static Shards from(Properties properties) {
        SortedMap<Integer, String> baseUrls = new TreeMap<>();
        for (String name : properties.stringPropertyNames()) {
            Matcher matcher = SHARD_DEFINITION.matcher(name);
            if (matcher.matches()) {
                String baseUrl = properties.getProperty(name).trim();
                if (baseUrl.isEmpty()) {
                    throw new UITestException(name + " must define the base URL of the shard, but is empty");
                }
                baseUrls.put(parseShardNumber(name, matcher.group(1)), baseUrl);
            }
        }

        Integer selected = null;
        String selectedProperty = properties.getProperty(SELECTED_SHARD);
        if (selectedProperty != null && !selectedProperty.isBlank()) {
            selected = parseShardNumber(SELECTED_SHARD, selectedProperty.trim());
            if (!baseUrls.containsKey(selected)) {
                throw new UITestException(SELECTED_SHARD + "=" + selected + " selects an undefined shard, "
                        + "please define it via " + SHARD_DEFINITION_PREFIX + selected + "=<base url>" + definedShards(baseUrls));
            }
        }
        return new Shards(baseUrls, selected);
    }

    private static int parseShardNumber(String propertyName, String value) {
        try {
            return Integer.parseInt(value);
        }
        catch (NumberFormatException ex) {
            throw new UITestException(propertyName + " must be a shard number, but is: " + value);
        }
    }

    private static String definedShards(SortedMap<Integer, String> baseUrls) {
        return baseUrls.isEmpty() ? "" : " (defined shards: " + baseUrls.keySet() + ")";
    }

    /**
     * @return true if at least one shard is defined
     */
    public boolean isActive() {
        return !baseUrls.isEmpty();
    }

    /**
     * @return true if all defined shards run in parallel, i. e. no single shard is selected
     */
    public boolean isParallel() {
        return isActive() && selected == null;
    }

    /**
     * @return the number of shards that run concurrently
     */
    public int getParallelism() {
        return isParallel() ? baseUrls.size() : 1;
    }

    /**
     * @param testClass a test class
     * @return the number of the shard the test class belongs to
     * @throws UITestException if sharding is not active or the test class is annotated with an undefined shard
     */
    public int shardOf(Class<?> testClass) {
        if (!isActive()) {
            throw new UITestException("Sharding is not active, please define shards via " + SHARD_DEFINITION_PREFIX + "<n>=<base url>");
        }
        Shard annotation = testClass.getAnnotation(Shard.class);
        if (annotation == null) {
            return baseUrls.firstKey();
        }
        if (!baseUrls.containsKey(annotation.value())) {
            // fail loudly instead of silently never running this class
            throw new UITestException(testClass.getName() + " is annotated with @Shard(" + annotation.value()
                    + "), but " + SHARD_DEFINITION_PREFIX + annotation.value() + " is not defined" + definedShards(baseUrls));
        }
        return annotation.value();
    }

    /**
     * @param testClass a test class
     * @return true if the test class is to be executed in this test run
     */
    public boolean runs(Class<?> testClass) {
        if (!isActive()) {
            return true;
        }
        int shard = shardOf(testClass);
        return selected == null || selected == shard;
    }

    /**
     * @param testClass a test class
     * @return the base URL of the shard the test class belongs to
     */
    public String baseUrlOf(Class<?> testClass) {
        return baseUrls.get(shardOf(testClass));
    }

    @Override
    public String toString() {
        if (!isActive()) {
            return "sharding off";
        }
        return (isParallel() ? "running shards in parallel: " : "running shard " + selected + " of ") + baseUrls;
    }

}
