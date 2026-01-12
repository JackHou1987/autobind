package cn.autobind.core;

import java.lang.reflect.Field;

/**
 * @author houqq
 * @version 1.0.0
 * @description
 * @date 2026/01/11
 */
public interface FieldConverter<S, T> extends Converter<S, T> {

    Field getField();

    T getTarget();

}
