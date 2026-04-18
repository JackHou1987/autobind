package cn.autobind.core.validator;

/**
 * @author houqq
 * @version 1.0.0
 * @description
 * @date 2026/04/02
 */
public class Conditions {

    public static Condition newCondition(String condition, String errorMsg) {
        return new Condition(condition, errorMsg);
    }

    public static Condition emptyCondition() {
        return new Condition();
    }

}
