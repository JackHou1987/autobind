package cn.autobind.core.binder;

import cn.autobind.core.Result;
import cn.autobind.core.ResultExecutor;
import cn.autobind.core.exception.AutoBindException;

/**
 * @author houqq
 * @version 1.0.0
 * @description
 * @date 2026/01/13
 */
public class ExecutableResult<T> implements Result<T> {

    private final ResultExecutor<T> executor;

    private volatile Result<T> result;

    public ExecutableResult(ResultExecutor<T> executor) {
        if (executor == null) {
            throw new IllegalArgumentException("executor must not be null");
        }
        this.executor = executor;
    }

    @Override
    public boolean success() {
        return execute().success();
    }

    @Override
    public T instance() {
        return execute().instance();
    }

    @Override
    public String resultMsg() {
        return execute().resultMsg();
    }

    @Override
    public void setResultMsg(String resultMsg) {
        execute().setResultMsg(resultMsg);
    }

    @Override
    public String getResultCode() {
        return execute().getResultCode();
    }

    @Override
    public void setResultCode(String resultCode) {
        execute().setResultCode(resultCode);
    }

    private Result<T> execute() {
        if (result == null) {
            synchronized (this) {
                if (result == null) {
                    Result<T> result = executor.execute();
                    if (result == null) {
                        throw new AutoBindException("Execute result is null");
                    } else {
                        this.result = result;
                        return result;
                    }
                } else {
                    return result;
                }
            }
        } else {
            return result;
        }
    }
}
