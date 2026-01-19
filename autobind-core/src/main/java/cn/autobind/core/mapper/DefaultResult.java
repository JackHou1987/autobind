/**
 *
 */
package cn.autobind.core.mapper;

import cn.autobind.core.utils.Constants;
import cn.autobind.core.Result;
import com.alibaba.fastjson.JSONObject;


/**
 * 缺省Result
 * @author houqq
 * @date: 2025年7月9日
 */
public class DefaultResult<T> implements Result<T> {

    private boolean success;

    private String resultMsg;

    private T instance;

    public DefaultResult(T instance, boolean success, String resultMsg) {
        this.instance = instance;
        this.success = success;
        this.resultMsg = resultMsg;
    }

    public DefaultResult() {
        success = true;
        resultMsg = Constants.SUCCESS_MESSAGE;
    }

    @Override
    public boolean success() {
        return success;
    }

    public static <T> Result<T> errorResult(T instance, String resultCode, String resultMsg) {
        return new DefaultResult<>(instance, false, resultMsg);
    }

    public static <T> Result<T> errorResult(T instance, String resultMsg) {
        return new DefaultResult<>(instance, false, resultMsg);
    }

    public static <T> Result<T> errorResult(String resultMsg) {
        return new DefaultResult<>(null, false, resultMsg);
    }

    public static <T> Result<T> errorResult(T instance) {
        return new DefaultResult<>(instance, false, Constants.FAIL_MESSAGE);
    }

    public static <T> Result<T> errorResult() {
        return new DefaultResult<>(null, false, Constants.FAIL_MESSAGE);
    }

    public static <T> Result<T> successResult(T instance) {
        return new DefaultResult<>(instance, true, Constants.SUCCESS_MESSAGE);
    }

    public static <T> Result<T> successResult() {
        return new DefaultResult<>(null, true, Constants.SUCCESS_MESSAGE);
    }

    @Override
    public T instance() {
        return instance;
    }

    @Override
    public String resultMsg() {
        return resultMsg;
    }

    public void setSuccess(boolean success) {
        this.success = success;
    }

    public void setResultMsg(String resultMsg) {
        this.resultMsg = resultMsg;
    }

    public void setInstance(T instance) {
        this.instance = instance;
    }

    @Override
    public String toString() {
        return "DefaultResult [success=" + success + ", resultMsg=" + resultMsg
                + ", instance=" + JSONObject.toJSONString(instance) + "]";
    }

    public void error(String errorMsg) {
        this.setSuccess(false);
        this.setResultMsg(errorMsg);
    }
}
