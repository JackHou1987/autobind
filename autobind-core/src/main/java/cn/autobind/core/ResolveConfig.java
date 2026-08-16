package cn.autobind.core;

import cn.autobind.core.bean.BeanField;
import cn.autobind.core.converter.Converter;
import cn.autobind.core.validator.Validator;

import java.math.RoundingMode;

/**
 * @author houqq
 * @version 1.0.0
 * @description
 * @date 2026/03/30
 */
public interface ResolveConfig {

    @Deprecated
    boolean fastMode();

    ResolveConfig enableFastMode();

    int scale();

    ResolveConfig setScale(int scale);

    String dateFormat();

    ResolveConfig setDateFormat(String dateFormat);

    String decimalFormat();

    ResolveConfig setDecimalFormat(String decimalFormat);

    RoundingMode roundingMode();

    ResolveConfig setRoundingMode(RoundingMode roundingMode);

    String defaultValue();

    ResolveConfig setDefaultValue(String defaultValue);

    String charset();

    ResolveConfig setCharset(String charset);

    Converter<?, ?> customConverter();

    ResolveConfig setCustomConverter(Class<?> converterClass);

    Validator validator();

    ResolveConfig setValidator(Validator validator);

    boolean failFast();

    ResolveConfig enableFailFast();

    boolean validationEnable();

    ResolveConfig disableValidation();

    ResolveConfig merge(BeanField beanField);

}
