package cn.autobind.core.validator;

/**
 * @author houqq
 * @version 1.0.0
 * @description
 * @date 2026/04/02
 */
public class Conditions {

    /**
     * Condition 构造后不可变，空条件复用单例避免重复分配
     */
    private static final Condition EMPTY_CONDITION = new Condition();

    public static Condition newCondition(String condition, String errorMsg) {
        return new Condition(condition, errorMsg);
    }

    public static Condition emptyCondition() {
        return EMPTY_CONDITION;
    }

}
