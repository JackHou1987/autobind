package cn.autobind.api;


import cn.autobind.core.AutoBindField.Formatter;
import cn.autobind.core.config.AutoBindResolveConfig;
import cn.autobind.core.converter.Converter;
import cn.autobind.core.config.ResolveConfigs;
import cn.autobind.core.validator.Validator;

import java.math.RoundingMode;

/**
 * @author houqq
 * @version 1.0.0
 * @description 流式构建器
 * @date 2026/01/12
 */
public final class AutoBindBuilder {

    private final AutoBindResolveConfig config;

    AutoBindBuilder() {
        this.config = ResolveConfigs.defaultConfig();
    }

    public AutoBindBuilder dateFormat(String dateFormat) {
        config.withDateFormat(dateFormat);
        return this;
    }

    public AutoBindBuilder scale(int scale) {
        config.withScale(scale);
        return this;
    }

    public AutoBindBuilder roundingMode(RoundingMode roundingMode) {
        config.withRoundingMode(roundingMode);
        return this;
    }

    public AutoBindBuilder deepSeek(boolean deepSeek) {
        if (deepSeek) {
            config.withDeepSeek();
        }
        return this;
    }

    public AutoBindBuilder customConverter(Class<? extends Converter<?, ?>> converterClass) {
        config.withCustomConverter(converterClass);
        return this;
    }

    public AutoBindBuilder defaultValue(String defaultValue) {
        config.withDefaultValue(defaultValue);
        return this;
    }

    public AutoBindBuilder charset(String charset) {
        config.withCharset(charset);
        return this;
    }

    public AutoBindBuilder decimalFormat(String decimalFormat) {
        config.withDecimalFormat(decimalFormat);
        return this;
    }

    public AutoBindBuilder validator(Validator validator) {
        config.withValidator(validator);
        return this;
    }

    public AutoBindBuilder formatter(Formatter formatter) {
        config.withFormatter(formatter);
        return this;
    }

    public <S, T> T convert(S source, Class<T> targetClass) {
        return AutoBind.convert(source, targetClass, config);
    }


    public void failFast(boolean failFast) {
        if (failFast) {
            config.withFailFast();
        }
    }
}
