package de.isys.selrep;

import org.junit.jupiter.api.extension.ConditionEvaluationResult;
import org.junit.jupiter.api.extension.ExecutionCondition;
import org.junit.jupiter.api.extension.ExtensionContext;

/**
 * Skips test classes that do not belong to the shard selected via {@code UITEST.SHARD} and fails test classes
 * annotated with an undefined shard. Registered for all subclasses of {@link UITest}, see {@link Shards}.
 */
public class ShardCondition implements ExecutionCondition {

    @Override
    public ConditionEvaluationResult evaluateExecutionCondition(ExtensionContext context) {
        return context.getTestClass()
                .map(testClass -> evaluate(testClass, Shards.current()))
                .orElse(ConditionEvaluationResult.enabled("not a test class"));
    }

    static ConditionEvaluationResult evaluate(Class<?> testClass, Shards shards) {
        if (!shards.isActive()) {
            return ConditionEvaluationResult.enabled("sharding off");
        }
        int shard = shards.shardOf(testClass);
        return shards.runs(testClass)
                ? ConditionEvaluationResult.enabled("belongs to shard " + shard + ", " + shards)
                : ConditionEvaluationResult.disabled("belongs to shard " + shard + ", " + shards);
    }

}
