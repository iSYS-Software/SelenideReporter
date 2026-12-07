package de.isys.selrep;

import java.lang.annotation.ElementType;
import java.lang.annotation.Inherited;
import java.lang.annotation.Retention;
import java.lang.annotation.RetentionPolicy;
import java.lang.annotation.Target;

/**
 * Assigns a test class to a shard. Shards are defined via System Properties {@code UITEST.SHARD.<n>=<base url>}
 * and run in parallel, each against its own application stack. Classes without this annotation belong to the
 * shard with the lowest number. See {@link Shards} for details.
 */
@Inherited
@Retention(RetentionPolicy.RUNTIME)
@Target(ElementType.TYPE)
public @interface Shard {

    /**
     * @return the number of the shard this test class runs in, which must be defined via {@code UITEST.SHARD.<n>}
     */
    int value();

}
