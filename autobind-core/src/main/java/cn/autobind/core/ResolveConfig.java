package cn.autobind.core;

import cn.autobind.core.bean.BeanField;
import cn.autobind.core.config.EnumMatchMode;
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

    /**
     * 枚举转换匹配模式，默认 {@link EnumMatchMode#NAME}
     */
    EnumMatchMode enumMatchMode();

    ResolveConfig setEnumMatchMode(EnumMatchMode enumMatchMode);

    /**
     * 枚举自定义匹配值：目标枚举常量的字段名（如 "code"），
     * 非空时枚举转换按该字段值匹配而非名称/序号；默认空字符串表示未配置
     */
    String enumValue();

    ResolveConfig setEnumValue(String enumValue);

    boolean failFast();

    ResolveConfig enableFailFast();

    boolean validationEnable();

    ResolveConfig enableValidation();

    ResolveConfig disableValidation();

    ResolveConfig merge(BeanField beanField);

}
