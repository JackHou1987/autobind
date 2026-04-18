package cn.autobind.core.result;

/**
 * @author houqq
 * @version 1.0.0
 * @description ResultExecutor
 * @date 2026/01/13
 */
@FunctionalInterface
public interface ResultExecutor<T> {

    Result<T> execute();
}
