package cn.autobind.core.config;

import cn.autobind.core.*;
import cn.autobind.core.BeanField;
import cn.autobind.core.utils.CastUtils;
import com.google.common.base.Strings;

import java.math.RoundingMode;
import java.util.Optional;


/**
 * 运行时配置，分为全局配置和单字段配置,当两者都有时,局部配置会覆盖全局配置
 * @author houqq
 * @date: 2025年7月4日
 * @see AutoBindField
 * @see DefaultResolveConfig#merge
 */
public class DefaultResolveConfig {

    private boolean fastMode;

    private int scale;

    private String dateFormat;

    private String decimalFormat;

    private RoundingMode roundingMode;

    private String defaultValue;

    private String charset;

    private Converter<?, ?> customConverter;

    private Formatter formatter;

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

    public static DefaultResolveConfig defaultConfig() {
        return new DefaultResolveConfig();
    }

    private DefaultResolveConfig() {
    }

    private DefaultResolveConfig(DefaultResolveConfig origin) {
        DefaultResolveConfig config = Optional.ofNullable(origin).orElse(DefaultResolveConfig.defaultConfig());
        this.fastMode = config.fastMode;
        this.lazyMode = config.lazyMode;
        this.dateFormat = config.dateFormat;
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
        this.formatter = config.formatter;
    }

    public <S, T> Converter<S, T> getCustomConverter() {
        return CastUtils.castSafe(this.customConverter);
    }

    public DefaultResolveConfig customConverter(Class<?> cls) {
        if (cls != null && cls != Void.class) {
            try {
                this.customConverter = (Converter<?, ?>) cls.newInstance();
            } catch (Exception e) {
                throw new IllegalStateException("create custom converter error");
            }
        }
        return this;
    }

    public static DefaultResolveConfig merge(DefaultResolveConfig config, BeanField beanField) {
        DefaultResolveConfig resolveConfig = DefaultResolveConfig.create(config);
        AutoBindField autoBind = CastUtils.getBeanFieldAnnotation(beanField, AutoBindField.class);
        if (autoBind != null) {
            boolean deepSeek = resolveConfig.deepSeek && autoBind.deepSeek();
            if (!Strings.isNullOrEmpty(autoBind.recvFieldName()) && autoBind.recvFieldName().contains(".")) {
                deepSeek = false;
            }
            return resolveConfig.dateFormat(autoBind.dateFormat())
                    .scale(autoBind.scale())
                    .deepSeek(deepSeek)
                    .charset(autoBind.charset())
                    .roundingMode(autoBind.roundingMode())
                    .defaultValue(autoBind.defaultValue())
                    .decimalFormat(autoBind.decimalFormat())
                    .customConverter(autoBind.customConverter())
                    .formatter(autoBind.formatter())
                    .lazyMode(autoBind.lazyMode());
        } else {
            return resolveConfig;
        }
    }

    public static DefaultResolveConfig create() {
        return new DefaultResolveConfig(DefaultResolveConfig.defaultConfig());
    }

    public static DefaultResolveConfig create(DefaultResolveConfig config) {
        return new DefaultResolveConfig(config);
    }

    public boolean fastMode() {
        return fastMode;
    }

    public DefaultResolveConfig fastMode(boolean fastMode) {
        this.fastMode = fastMode;
        return this;
    }

    public boolean lazyMode() {
        return lazyMode;
    }

    public DefaultResolveConfig lazyMode(boolean lazyMode) {
        this.lazyMode = lazyMode;
        return this;
    }

    public boolean deepSeek() {
        return deepSeek;
    }

    public DefaultResolveConfig deepSeek(boolean deepSeek) {
        this.deepSeek = deepSeek;
        return this;
    }

    public int scale() {
        return scale;
    }

    public DefaultResolveConfig scale(int scale) {
        this.scale = scale;
        return this;
    }

    public Formatter formatter() {
        return formatter;
    }

    public DefaultResolveConfig formatter(Formatter formatter) {
        this.formatter = formatter;
        return this;
    }

    public String dateFormat() {
        return dateFormat;
    }

    public DefaultResolveConfig dateFormat(String format) {
        this.dateFormat = format;
        return this;
    }

    public String decimalFormat() {
        return decimalFormat;
    }

    public DefaultResolveConfig decimalFormat(String decimalFormat) {
        this.decimalFormat = decimalFormat;
        return this;
    }

    public RoundingMode roundingMode() {
        return roundingMode;
    }

    public DefaultResolveConfig roundingMode(RoundingMode roundingMode) {
        this.roundingMode = roundingMode;
        return this;
    }

    public String charset() {
        return charset;
    }

    public DefaultResolveConfig charset(String charset) {
        this.charset = charset;
        return this;
    }

    public String defaultValue() {
        return this.defaultValue;
    }

    public DefaultResolveConfig defaultValue(String defaultValue) {
        this.defaultValue = defaultValue;
        return this;
    }

    public Validator validator() {
        return this.validator;
    }

    public DefaultResolveConfig validator(Validator validator) {
        this.validator = validator;
        return this;
    }

    public boolean failFast() {
        return failFast;
    }

    public DefaultResolveConfig failFast(boolean failFast) {
        this.failFast = failFast;
        return this;
    }

    public boolean validationDisable() {
        return validationDisable;
    }

    public DefaultResolveConfig validationDisable(boolean validationDisable) {
        this.validationDisable = validationDisable;
        return this;
    }
}
