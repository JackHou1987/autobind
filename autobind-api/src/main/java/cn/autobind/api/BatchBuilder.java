package cn.autobind.api;

import cn.autobind.core.Result;
import cn.autobind.core.binder.DefaultResult;
import cn.autobind.core.binder.ExecutableResult;

import java.util.HashMap;
import java.util.Map;

/**
 * @author houqq
 * @version 1.0.0
 * @description
 * @date 2026/01/12
 */
public class BatchBuilder {

    private Object source;

    private final Map<String, Class<?>> conversions = new HashMap<>();

    BatchBuilder() {

    }

    public BatchBuilder from(Object source) {
        this.source = source;
        return this;
    }

    public <T> BatchBuilder to(String resultKey, Class<T> targetClass) {
        conversions.put(resultKey, targetClass);
        return this;
    }

    public Result<Map<String, Result<?>>> execute() {
        return new ExecutableResult<>(() -> {
            Map<String, Result<?>> results = new HashMap<>();
            for (Map.Entry<String, Class<?>> entry : conversions.entrySet()) {
                Result<?> result = AutoBind.convert(source, entry.getValue());
                results.put(entry.getKey(), result);
            }
            return DefaultResult.successResult(results);
        });
    }
}
