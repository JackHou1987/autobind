package cn.autobind.core;

import cn.autobind.core.config.ResolveConfig;
import cn.autobind.core.converter.*;

import java.lang.reflect.Field;

/**
 * @author houqq
 * @version 1.0.0
 * @description
 * @date 2026/01/12
 */
public class ConverterRegistry {

    public static ResolvableConverter getResolvableConverter(Class<?> targetClass) {
        return ResolvableConverters.getConverter(targetClass);
    }

    public static ResolvableConverter getResolvableConverter(FieldTypeWrapper targetType) {
        return ResolvableConverters.getConverter(targetType);
    }

    public static ResolvableConverter getResolvableConverter(Field field, Class<?> fieldClass) {
        return ResolvableConverters.getConverter(field, fieldClass);
    }
}
