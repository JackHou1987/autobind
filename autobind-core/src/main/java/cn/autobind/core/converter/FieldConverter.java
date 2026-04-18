package cn.autobind.core.converter;

import cn.autobind.core.bean.BeanField;

/**
 * @author houqq
 * @version 1.0.0
 * @description
 * @date 2026/01/11
 */
public interface FieldConverter<S, T> extends Converter<S, T> {

    BeanField getField();

    T getTarget();

}
