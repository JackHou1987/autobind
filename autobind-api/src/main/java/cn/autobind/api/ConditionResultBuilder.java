package cn.autobind.api;

/**
 * @author houqq
 * @version 1.0.0
 * @description
 * @date 2026/01/13
 */
public class ConditionResultBuilder<S> {

    private final S source;

    private final boolean condition;

    ConditionResultBuilder(S source, boolean condition) {
        this.source = source;
        this.condition = condition;
    }

    public <T> ConditionOtherwiseBuilder<S, T> to(Class<T> targetClass) {
        return new ConditionOtherwiseBuilder<>(this);
    }

    public S source() {
        return source;
    }

    public boolean condition() {
        return condition;
    }
}
