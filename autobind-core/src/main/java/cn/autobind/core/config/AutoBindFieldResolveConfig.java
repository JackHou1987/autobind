package cn.autobind.core.config;

import cn.autobind.core.*;
import cn.autobind.core.AutoBindField.Formatter;
import cn.autobind.core.bean.BeanField;
import cn.autobind.core.converter.Converter;
import cn.autobind.core.utils.CastUtils;
import cn.autobind.core.utils.StringUtils;

import java.util.Optional;

/**
 * @author houqq
 * @version 1.0.0
 * @description
 * @date 2026/03/30
 */
public class AutoBindFieldResolveConfig extends AbstractResolveConfig implements AutoBindResolveConfig {

    private Converter<?, ?> customConverter;

    private Formatter formatter;

    private boolean deepSeek;

    public AutoBindFieldResolveConfig() {

    }

    public AutoBindFieldResolveConfig(ResolveConfig resolveConfig) {
        super(resolveConfig);
        ResolveConfig config = Optional.ofNullable(resolveConfig).orElse(ResolveConfigs.defaultConfig());
        if (config instanceof AutoBindFieldResolveConfig) {
            AutoBindFieldResolveConfig autoBindFieldResolveConfig = (AutoBindFieldResolveConfig) config;
            this.customConverter = autoBindFieldResolveConfig.customConverter();
            this.deepSeek = autoBindFieldResolveConfig.deepSeek();
            this.formatter = autoBindFieldResolveConfig.formatter();
        }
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

    @Override
    public Formatter formatter() {
        return formatter;
    }

    @Override
    public AutoBindResolveConfig withFormatter(Formatter formatter) {
        this.formatter = formatter;
        return this;
    }

    @Override
    public boolean deepSeek() {
        return deepSeek;
    }

    @Override
    public AutoBindResolveConfig withDeepSeek() {
        this.deepSeek = true;
        return this;
    }

    @Override
    public AutoBindResolveConfig merge(AutoBindField autoBind) {
        AutoBindResolveConfig config = new AutoBindFieldResolveConfig(this);
        if (autoBind != null) {
            boolean deepSeek = config.deepSeek() && autoBind.deepSeek();
            if (!StringUtils.isNullOrEmpty(autoBind.fieldName()) && autoBind.fieldName().contains(".")) {
                deepSeek = false;
            }
            if (deepSeek) {
                config.withDeepSeek();
            }
            config.withDateFormat(autoBind.dateFormat());
            config.withScale(autoBind.scale());
            config.withCharset(autoBind.charset());
            config.withRoundingMode(autoBind.roundingMode());
            config.withDefaultValue(autoBind.defaultValue());
            config.withDecimalFormat(autoBind.decimalFormat());
            config.withCustomConverter(autoBind.customConverter());
            config.withFormatter(autoBind.formatter());
        }
        return config;
    }

    @Override
    public ResolveConfig merge(BeanField beanField) {
        AutoBindResolveConfig config = new AutoBindFieldResolveConfig(this);
        AutoBindField autoBind = CastUtils.getBeanFieldAnnotation(beanField, AutoBindField.class);
        if (autoBind != null) {
            boolean deepSeek = config.deepSeek() && autoBind.deepSeek();
            if (!StringUtils.isNullOrEmpty(autoBind.fieldName()) && autoBind.fieldName().contains(".")) {
                deepSeek = false;
            }
            if (deepSeek) {
                config.withDeepSeek();
            }
            config.withDateFormat(autoBind.dateFormat());
            config.withScale(autoBind.scale());
            config.withCharset(autoBind.charset());
            config.withRoundingMode(autoBind.roundingMode());
            config.withDefaultValue(autoBind.defaultValue());
            config.withDecimalFormat(autoBind.decimalFormat());
            config.withCustomConverter(autoBind.customConverter());
            config.withFormatter(autoBind.formatter());
        }
        return config;
    }


}
