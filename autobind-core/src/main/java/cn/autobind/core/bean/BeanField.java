package cn.autobind.core.bean;

import cn.autobind.core.validator.Condition;

import java.lang.reflect.Field;
import java.lang.reflect.Method;
import java.math.RoundingMode;

/**
 * @author houqq
 * @version 1.0.0
 * @description
 * @date 2026/03/27
 */
public interface BeanField {

    BeanClass getBeanClass();

    Field getField();

    Method getWriteMethod();

    Method getReadMethod();

    Object getFieldAnnotation();

    Class<?> getFieldAnnotationType();

    String getDefaultValue();

    String getFieldName();

    void setValue(Object bean, Object value);

    Class<?> getType();

    Condition getCondition();

    int scale();

    RoundingMode getRoundingMode();

    String getDateFormate();

    Object getValue(Object bean);

    boolean beanType();
}
