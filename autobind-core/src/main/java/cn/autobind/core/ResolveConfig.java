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

    int scale();

    ResolveConfig withScale(int scale);

    String dateFormat();

    ResolveConfig withDateFormat(String dateFormat);

    String decimalFormat();

    ResolveConfig withDecimalFormat(String decimalFormat);

    RoundingMode roundingMode();

    ResolveConfig withRoundingMode(RoundingMode roundingMode);

    String defaultValue();

    ResolveConfig withDefaultValue(String defaultValue);

    String charset();

    ResolveConfig withCharset(String charset);

    Converter<?, ?> customConverter();

    ResolveConfig withCustomConverter(Class<?> converterClass);

    Validator validator();

    ResolveConfig withValidator(Validator validator);

    boolean failFast();

    ResolveConfig withFailFast();

    boolean validationEnable();

    ResolveConfig withValidation();

    ResolveConfig withoutValidation();

    ResolveConfig merge(BeanField beanField);

}
