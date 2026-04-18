package cn.autobind.api;

import cn.autobind.core.result.Result;
import cn.autobind.core.result.ExecutableResult;

/**
 * @author houqq
 * @version 1.0.0
 * @description
 * @date 2026/01/13
 */
public class ConditionOtherwiseBuilder<S, T> {

    private final ConditionResultBuilder<S> conditionResultBuilder;

    ConditionOtherwiseBuilder(ConditionResultBuilder<S> conditionResultBuilder) {
        this.conditionResultBuilder = conditionResultBuilder;
    }

    public <O> Result<T> otherwise(O source, Class<T> targetClass) {
        return new ExecutableResult<>(() -> {
            if (conditionResultBuilder.condition()) {
                return AutoBind.safeConvert(conditionResultBuilder.source(), targetClass);
            } else {
                return AutoBind.safeConvert(source, targetClass);
            }
        });
    }

}
