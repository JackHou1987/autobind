package cn.autobind.core.config;


import cn.autobind.core.converter.Converter;
import cn.autobind.core.ResolveConfig;
import cn.autobind.core.validator.Validator;

import java.math.RoundingMode;
import java.util.Optional;

/**
 * @author houqq
 * @version 1.0.0
 * @description
 * @date 2026/03/31
 */
public abstract class AbstractResolveConfig implements ResolveConfig {

    private int scale;

    private String dateFormat;

    private String decimalFormat;

    private RoundingMode roundingMode;

    private String defaultValue;

    private String charset;

    /**
     * 全局校验器
     */
    private Validator validator;

    /**
     * 是否快速失败 throws Exception
     */
    private boolean failFast;

    private boolean validationEnable;

    private Converter<?, ?> customConverter;

    /**
     * 枚举转换匹配模式，默认 NAME
     */
    private EnumMatchMode enumMatchMode;

    /**
     * 枚举自定义匹配值（目标枚举常量字段名），空字符串表示未配置
     */
    private String enumValue;

    public AbstractResolveConfig() {
        validationEnable = false;
        enumMatchMode = EnumMatchMode.NAME;
        enumValue = "";
    }

    public AbstractResolveConfig(ResolveConfig resolveConfig) {
        ResolveConfig config = Optional.ofNullable(resolveConfig).orElse(ResolveConfigs.defaultConfig());
        this.dateFormat = config.dateFormat();
        this.roundingMode = config.roundingMode();
        this.scale = config.scale();
        this.defaultValue = config.defaultValue();
        this.decimalFormat = config.decimalFormat();
        this.validator = config.validator();
        this.charset = config.charset();
        this.failFast = config.failFast();
        this.validationEnable = config.validationEnable();
        this.customConverter = config.customConverter();
        this.enumMatchMode = config.enumMatchMode() != null ? config.enumMatchMode() : EnumMatchMode.NAME;
        this.enumValue = config.enumValue() != null ? config.enumValue() : "";
    }

    @Override
    public int scale() {
        return scale;
    }

    @Override
    public ResolveConfig setScale(int scale) {
        this.scale = scale;
        return this;
    }

    @Override
    public String dateFormat() {
        return dateFormat;
    }

    @Override
    public ResolveConfig setDateFormat(String dateFormat) {
        this.dateFormat = dateFormat;
        return this;
    }

    @Override
    public String decimalFormat() {
        return decimalFormat;
    }

    @Override
    public ResolveConfig setDecimalFormat(String decimalFormat) {
        this.decimalFormat = decimalFormat;
        return this;
    }

    @Override
    public RoundingMode roundingMode() {
        return roundingMode;
    }

    @Override
    public ResolveConfig setRoundingMode(RoundingMode roundingMode) {
        this.roundingMode = roundingMode;
        return this;
    }

    @Override
    public String defaultValue() {
        return defaultValue;
    }

    @Override
    public ResolveConfig setDefaultValue(String defaultValue) {
        this.defaultValue = defaultValue;
        return this;
    }

    @Override
    public String charset() {
        return charset;
    }

    @Override
    public ResolveConfig setCharset(String charset) {
        this.charset = charset;
        return this;
    }

    @Override
    public Validator validator() {
        return validator;
    }

    @Override
    public ResolveConfig setValidator(Validator validator) {
        this.validator = validator;
        return this;
    }

    @Override
    public boolean failFast() {
        return failFast;
    }

    @Override
    public ResolveConfig enableFailFast() {
        this.failFast = true;
        return this;
    }

    @Override
    public boolean validationEnable() {
        return validationEnable;
    }

    @Override
    public ResolveConfig enableValidation() {
        this.validationEnable = true;
        return this;
    }

    @Override
    public ResolveConfig disableValidation() {
        this.validationEnable = false;
        return this;
    }

    @Override
    public Converter<?, ?> customConverter() {
        return customConverter;
    }

    @Override
    public ResolveConfig setCustomConverter(Class<?> converterClass) {
        if (converterClass != null && converterClass != Void.class) {
            try {
                this.customConverter = (Converter<?, ?>) converterClass.newInstance();
            } catch (Exception e) {
                throw new IllegalStateException("create custom converter error");
            }
        }
        return this;
    }

    @Override
    public EnumMatchMode enumMatchMode() {
        return enumMatchMode;
    }

    @Override
    public ResolveConfig setEnumMatchMode(EnumMatchMode enumMatchMode) {
        this.enumMatchMode = enumMatchMode != null ? enumMatchMode : EnumMatchMode.NAME;
        return this;
    }

    @Override
    public String enumValue() {
        return enumValue;
    }

    @Override
    public ResolveConfig setEnumValue(String enumValue) {
        this.enumValue = enumValue != null ? enumValue : "";
        return this;
    }
}
