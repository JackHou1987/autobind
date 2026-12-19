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

    public AbstractResolveConfig() {
        validationEnable = false;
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
    }

    @Override
    public int scale() {
        return scale;
    }

    @Override
    public ResolveConfig withScale(int scale) {
        this.scale = scale;
        return this;
    }

    @Override
    public String dateFormat() {
        return dateFormat;
    }

    @Override
    public ResolveConfig withDateFormat(String dateFormat) {
        this.dateFormat = dateFormat;
        return this;
    }

    @Override
    public String decimalFormat() {
        return decimalFormat;
    }

    @Override
    public ResolveConfig withDecimalFormat(String decimalFormat) {
        this.decimalFormat = decimalFormat;
        return this;
    }

    @Override
    public RoundingMode roundingMode() {
        return roundingMode;
    }

    @Override
    public ResolveConfig withRoundingMode(RoundingMode roundingMode) {
        this.roundingMode = roundingMode;
        return this;
    }

    @Override
    public String defaultValue() {
        return defaultValue;
    }

    @Override
    public ResolveConfig withDefaultValue(String defaultValue) {
        this.defaultValue = defaultValue;
        return this;
    }

    @Override
    public String charset() {
        return charset;
    }

    @Override
    public ResolveConfig withCharset(String charset) {
        this.charset = charset;
        return this;
    }

    @Override
    public Validator validator() {
        return validator;
    }

    @Override
    public ResolveConfig withValidator(Validator validator) {
        this.validator = validator;
        return this;
    }

    @Override
    public boolean failFast() {
        return failFast;
    }

    @Override
    public ResolveConfig withFailFast() {
        this.failFast = true;
        return this;
    }

    @Override
    public boolean validationEnable() {
        return validationEnable;
    }

    @Override
    public ResolveConfig withValidation() {
        this.validationEnable = true;
        return this;
    }

    @Override
    public ResolveConfig withoutValidation() {
        this.validationEnable = false;
        return this;
    }

    @Override
    public Converter<?, ?> customConverter() {
        return customConverter;
    }

    @Override
    public ResolveConfig withCustomConverter(Class<?> converterClass) {
        if (converterClass != null && converterClass != Void.class) {
            try {
                this.customConverter = (Converter<?, ?>) converterClass.newInstance();
            } catch (Exception e) {
                throw new IllegalStateException("create custom converter error");
            }
        }
        return this;
    }
}
