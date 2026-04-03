/**
 *
 */
package cn.autobind.core;

import java.lang.reflect.Type;

/**
 * 继承{@link TypeInfo}，代表一个javabean字段type
 * @author houqq
 * @date: 2025年6月23日
 * @see TypeInfo
 */
public interface FieldTypeInfo extends TypeInfo {

    /**
     * 获取字段的泛化类型
     */
    Type getFieldGenericType();

}
