package cn.autobind.core.binder;

import cn.autobind.core.Result;
import cn.autobind.core.exception.ConvertException;

/**
 * @author houqq
 * @version 1.0.0
 * @description
 * @date 2026/01/13
 */
public class CompatibleResult<T> implements Result<T> {

    private final Result<T> result;

    public CompatibleResult(Result<T> result) {
        if (result == null) {
            throw new IllegalArgumentException("result must not be null");
        }
        this.result = result;
    }

    public CompatibleResult(Result<T> result, boolean needThrow, String errorMessage) {
        if (result == null) {
            throw new IllegalArgumentException("result must not be null");
        }
        if (needThrow && !result.success()) {
            throw new ConvertException(errorMessage);
        } else {
            this.result = result;
        }
    }

    @Override
    public T instance() {
        return result.instance();
    }

    @Override
    public boolean success() {
        return result.success();
    }

    @Override
    public String resultMsg() {
        return result.resultMsg();
    }

    @Override
    public void setResultMsg(String resultMsg) {
        result.setResultMsg(resultMsg);
    }

    @Override
    public String getResultCode() {
        return result.getResultCode();
    }

    @Override
    public void setResultCode(String resultCode) {
        result.setResultCode(resultCode);
    }

}
