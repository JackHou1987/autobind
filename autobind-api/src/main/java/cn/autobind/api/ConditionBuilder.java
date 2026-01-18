package cn.autobind.api;


/**
 * @author houqq
 * @version 1.0.0
 * @description
 * @date 2026/01/13
 */
public class ConditionBuilder<S> {

    private final boolean condition;

    ConditionBuilder(boolean condition) {
        this.condition = condition;
    }

    public ConditionResultBuilder<S> from(S source) {
        return new ConditionResultBuilder<>(source, condition);
    }
}
