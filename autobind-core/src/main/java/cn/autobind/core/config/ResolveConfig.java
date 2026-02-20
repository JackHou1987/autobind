package cn.autobind.core.config;

import cn.autobind.core.*;
import cn.autobind.core.utils.CastUtils;
import com.google.common.base.Strings;

import java.math.RoundingMode;
import java.util.Optional;


/**
 * 运行时配置，分为全局配置和单字段配置,当两者都有时,局部配置会覆盖全局配置
 * @author houqq
 * @date: 2025年7月4日
 * @see AutoBindField
 * @see ResolveConfig#merge
 */
public class ResolveConfig {

    private boolean fastMode;

    private int scale;

    private String format;

    private String decimalFormat;

    private RoundingMode roundingMode;

    private String defaultValue;

    private String charset;

    private Converter<?, ?> customConverter;

    private ConverterType converterType;

    /**
     * 全局校验器
     */
    private Validator validator;

    private boolean deepSeek;

    /**
     * 是否快速失败 throws Exception
     */
    private boolean failFast;

    private boolean validationDisable;

    private boolean lazyMode;

    public static ResolveConfig defaultConfig() {
        return new ResolveConfig();
    }

    private ResolveConfig() {
    }

    private ResolveConfig(ResolveConfig origin) {
        ResolveConfig config = Optional.ofNullable(origin).orElse(ResolveConfig.defaultConfig());
        this.fastMode = config.fastMode;
        this.lazyMode = config.lazyMode;
        this.format = config.format;
        this.roundingMode = config.roundingMode;
        this.scale = config.scale;
        this.defaultValue = config.defaultValue;
        this.decimalFormat = config.decimalFormat;
        this.validator = config.validator;
        this.customConverter = config.customConverter;
        this.charset = config.charset;
        this.deepSeek = config.deepSeek;
        this.failFast = config.failFast;
        this.validationDisable = config.validationDisable;
        this.converterType = config.converterType;
    }

    public <S, T> Converter<S, T> getCustomConverter() {
        return CastUtils.castSafe(this.customConverter);
    }

    public ResolveConfig customConverter(Class<?> cls) {
        if (cls != null && cls != Void.class) {
            try {
                this.customConverter = (Converter<?, ?>) cls.newInstance();
            } catch (Exception e) {
                throw new IllegalStateException("create custom converter error");
            }
        }
        return this;
    }

    /**
     * 配置合并
     * @param: 全局配置
     * @param: 局部配置
     * @return: 合并后的配置
     */
    public static ResolveConfig merge(ResolveConfig config, AutoBindField autoBind) {
        ResolveConfig resolveConfig = ResolveConfig.create(config);
        if (autoBind != null) {
            boolean deepSeek = resolveConfig.deepSeek && autoBind.deepSeek();
            if (!Strings.isNullOrEmpty(autoBind.recvFieldName()) && autoBind.recvFieldName().contains(".")) {
                deepSeek = false;
            }
            return resolveConfig.format(autoBind.format())
                    .scale(autoBind.scale())
                    .deepSeek(deepSeek)
                    .charset(autoBind.charset())
                    .roundingMode(autoBind.roundingMode())
                    .defaultValue(autoBind.defaultValue())
                    .decimalFormat(autoBind.decimalFormat())
                    .customConverter(autoBind.customConverter())
                    .converterType(autoBind.converterType())
                    .lazyMode(autoBind.lazyMode());
        } else {
            return resolveConfig;
        }
    }

    public static ResolveConfig create() {
        return new ResolveConfig(ResolveConfig.defaultConfig());
    }

    public static ResolveConfig create(ResolveConfig config) {
        return new ResolveConfig(config);
    }

    public boolean fastMode() {
        return fastMode;
    }

    public ResolveConfig fastMode(boolean fastMode) {
        this.fastMode = fastMode;
        return this;
    }

    public boolean lazyMode() {
        return lazyMode;
    }

    public ResolveConfig lazyMode(boolean lazyMode) {
        this.lazyMode = lazyMode;
        return this;
    }

    public boolean deepSeek() {
        return deepSeek;
    }

    public ResolveConfig deepSeek(boolean deepSeek) {
        this.deepSeek = deepSeek;
        return this;
    }

    public int scale() {
        return scale;
    }

    public ResolveConfig scale(int scale) {
        this.scale = scale;
        return this;
    }

    public ConverterType converterType() {
        return converterType;
    }

    public ResolveConfig converterType(ConverterType converterType) {
        this.converterType = converterType;
        return this;
    }

    public String format() {
        return format;
    }

    public ResolveConfig format(String format) {
        this.format = format;
        return this;
    }

    public String decimalFormat() {
        return decimalFormat;
    }

    public ResolveConfig decimalFormat(String decimalFormat) {
        this.decimalFormat = decimalFormat;
        return this;
    }

    public RoundingMode roundingMode() {
        return roundingMode;
    }

    public ResolveConfig roundingMode(RoundingMode roundingMode) {
        this.roundingMode = roundingMode;
        return this;
    }

    public String charset() {
        return charset;
    }

    public ResolveConfig charset(String charset) {
        this.charset = charset;
        return this;
    }

    public String defaultValue() {
        return this.defaultValue;
    }

    public ResolveConfig defaultValue(String defaultValue) {
        this.defaultValue = defaultValue;
        return this;
    }

    public Validator validator() {
        return this.validator;
    }

    public ResolveConfig validator(Validator validator) {
        this.validator = validator;
        return this;
    }

    public boolean failFast() {
        return failFast;
    }

    public ResolveConfig failFast(boolean failFast) {
        this.failFast = failFast;
        return this;
    }

    public boolean validationDisable() {
        return validationDisable;
    }

    public ResolveConfig validationDisable(boolean validationDisable) {
        this.validationDisable = validationDisable;
        return this;
    }
}
