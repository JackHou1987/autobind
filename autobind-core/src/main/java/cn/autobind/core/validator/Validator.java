/**
 *
 */
package cn.autobind.core.validator;

import cn.autobind.core.AutoBindField;

/**
 * 类型转换校验器，分为自定义校验器和基于EL表达式校验器，自定义校验器为全局校验器，EL表达式校验器为字段级校验器
 * 其中EL表达式在{@link AutoBindField}中设置
 * @author houqq
 * @date: 2025年10月21日
 */
@FunctionalInterface
public interface Validator {

    /**
     * 校验Javabean字段值
     * @param object javabean对象
     * @param errors ValidationErrors
     */
    void validate(Object object, ValidationErrors errors);

    interface ValidationErrors {

        void collectError(String fieldName, String msg);

    }
}
