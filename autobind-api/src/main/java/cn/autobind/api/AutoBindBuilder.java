package cn.autobind.api;


import cn.autobind.core.Converter;
import cn.autobind.core.Result;
import cn.autobind.core.config.ResolveConfig;

import java.math.RoundingMode;
import java.util.List;

/**
 * @author houqq
 * @version 1.0.0
 * @description 流式构建器
 * @date 2026/01/12
 */
public final class AutoBindBuilder {

    private final ResolveConfig config;

    AutoBindBuilder() {
        this.config = ResolveConfig.defaultConfig();
    }

    public AutoBindBuilder dateFormat(String dateFormat) {
        config.format(dateFormat);
        return this;
    }

    public AutoBindBuilder scale(int scale) {
        config.scale(scale);
        return this;
    }

    public AutoBindBuilder roundingMode(RoundingMode roundingMode) {
        config.roundingMode(roundingMode);
        return this;
    }

    public AutoBindBuilder deepSeek(boolean deepSeek) {
        config.deepSeek(deepSeek);
        return this;
    }

    public AutoBindBuilder customConverter(Class<? extends Converter<?, ?>> converterClass) {
        config.customConverter(converterClass);
        return this;
    }

    public <S, T> Result<T> convert(S source, Class<T> targetClass) {
        return AutoBind.convert(source, targetClass, config);
    }

//    public <S, T> Result<List<T>> convertToList(S source) {
//        return AutoBind.convertToList(source, config);
//    }

    public void failFast(boolean failFast) {
        config.failFast(failFast);
    }

    public void fastMode(boolean fastMode) {
        config.fastMode(fastMode);
    }
}
