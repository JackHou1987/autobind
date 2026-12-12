package cn.autobind.api;


import cn.autobind.core.config.AutoBindResolveConfig;
import cn.autobind.core.config.EnumMatchMode;
import cn.autobind.core.converter.Converter;
import cn.autobind.core.config.ResolveConfigs;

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
        config.setDateFormat(dateFormat);
        return this;
    }

    public AutoBindBuilder scale(int scale) {
        config.setScale(scale);
        return this;
    }

    public AutoBindBuilder roundingMode(RoundingMode roundingMode) {
        config.setRoundingMode(roundingMode);
        return this;
    }

    public AutoBindBuilder deepSeek(boolean deepSeek) {
        if (deepSeek) {
            config.enableDeepSeek();
        }
        return this;
    }

    public AutoBindBuilder enumMatchMode(EnumMatchMode enumMatchMode) {
        config.setEnumMatchMode(enumMatchMode);
        return this;
    }

    public AutoBindBuilder enumValue(String enumValue) {
        config.setEnumValue(enumValue);
        return this;
    }

    public AutoBindBuilder customConverter(Class<? extends Converter<?, ?>> converterClass) {
        config.setCustomConverter(converterClass);
        return this;
    }

    public <S, T> T convert(S source, Class<T> targetClass) {
        return AutoBind.convert(source, targetClass, config);
    }


    public void failFast(boolean failFast) {
        if (failFast) {
            config.enableFailFast();
        }
    }
}
