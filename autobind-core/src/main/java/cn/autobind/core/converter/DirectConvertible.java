package cn.autobind.core.converter;

import cn.autobind.core.validator.Validator;

/**
 * DirectConvertible
 *
 * @author jackhou1987
 * @version 1.0
 * @date 2026/11/14 12:48
 */
public interface DirectConvertible {

    boolean supportsDirect();

    Object directConvert(Object source, Validator validator);
}
