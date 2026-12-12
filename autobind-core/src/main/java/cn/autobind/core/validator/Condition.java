package cn.autobind.core.validator;

import cn.autobind.core.utils.StringUtils;

/**
 * @author houqq
 * @version 1.0.0
 * @description
 * @date 2026/04/02
 */
public class Condition {

    private String condition;

    private String errorMsg;

    public Condition() {
    }

    public Condition(String condition, String errorMsg) {
        this.condition = condition;
        this.errorMsg = errorMsg;
    }

    public String getCondition() {
        return condition;
    }

    public String getErrorMsg() {
        return errorMsg;
    }

    public boolean isEmpty() {
        return StringUtils.isNullOrEmpty(condition);
    }
}
