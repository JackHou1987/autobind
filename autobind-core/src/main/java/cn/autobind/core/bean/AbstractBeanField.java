package cn.autobind.core.bean;

import cn.autobind.core.exception.AutoBindException;
import org.springframework.util.ReflectionUtils;

import java.lang.reflect.Field;
import java.lang.reflect.Method;
import java.lang.reflect.Modifier;

/**
 * @author houqq
 * @version 1.0.0
 * @description
 * @date 2026/03/27
 */
public abstract class AbstractBeanField implements BeanField {

    private final BeanClass beanClass;

    private final Field field;

    private final Method writeMethod;

    private final Method readMethod;

    public AbstractBeanField(Field field, BeanClass beanClass) {
        if (field == null || Modifier.isStatic(field.getModifiers()) || beanClass == null) {
            throw new IllegalArgumentException("field or impl class can not be null");
        }
        this.field = field;
        this.beanClass = beanClass;
        String getterMethodName = "get" + Character.toUpperCase(field.getName().charAt(0)) + field.getName().substring(1);
        String setterMethodName = "set" + Character.toUpperCase(field.getName().charAt(0)) + field.getName().substring(1);
        this.writeMethod = ReflectionUtils.findMethod(field.getDeclaringClass(), setterMethodName, field.getType());
        this.readMethod = ReflectionUtils.findMethod(field.getDeclaringClass(), getterMethodName);
        if (this.readMethod == null || this.writeMethod == null) {
            throw new IllegalStateException("read or write method not found");
        }
    }

    @Override
    public Field getField() {
        return field;
    }

    @Override
    public Method getWriteMethod() {
        return writeMethod;
    }

    @Override
    public Method getReadMethod() {
        return readMethod;
    }

    @Override
    public void setValue(Object bean, Object value) {
        if (field == null) {
            throw new AutoBindException("bean bind exception: field not found");
        } else {
            try {
                if (bean == null) {
                    throw new AutoBindException("bean bind exception: target not found");
                }
                field.setAccessible(true);
                field.set(bean, value);
            } catch (Exception e) {
                throw new AutoBindException("bean bind exception: field set error");
            }
        }
    }

    @Override
    public Class<?> getType() {
        if (field == null) {
            throw new AutoBindException("bean bind exception: field not found");
        }
        return field.getType();
    }

    @Override
    public String getFieldName() {
        if (getField() == null) {
            return null;
        } else {
            return getField().getName();
        }
    }

    @Override
    public BeanClass getBeanClass() {
        return beanClass;
    }
}
