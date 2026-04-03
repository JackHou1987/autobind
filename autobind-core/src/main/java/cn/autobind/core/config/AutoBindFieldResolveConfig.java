package cn.autobind.core.config;

import cn.autobind.core.*;
import cn.autobind.core.utils.CastUtils;
import com.google.common.base.Strings;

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

    private boolean lazyMode;

    public AutoBindFieldResolveConfig() {

    }

    public AutoBindFieldResolveConfig(ResolveConfig resolveConfig) {
        super(resolveConfig);
        ResolveConfig config = Optional.ofNullable(resolveConfig).orElse(ResolveConfigs.defaultConfig());
        if (config instanceof AutoBindFieldResolveConfig) {
            AutoBindFieldResolveConfig autoBindFieldResolveConfig = (AutoBindFieldResolveConfig) config;
            this.lazyMode = autoBindFieldResolveConfig.lazyMode();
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
    public Formatter formatter() {
        return formatter;
    }

    @Override
    public AutoBindResolveConfig setFormatter(Formatter formatter) {
        this.formatter = formatter;
        return this;
    }

    @Override
    public boolean deepSeek() {
        return deepSeek;
    }

    @Override
    public AutoBindResolveConfig enableDeepSeek() {
        this.deepSeek = true;
        return this;
    }

    @Override
    public boolean lazyMode() {
        return lazyMode;
    }

    @Override
    public AutoBindResolveConfig enableLazyMode() {
        this.lazyMode = true;
        return this;
    }

    @Override
    public ResolveConfig merge(BeanField beanField) {
        AutoBindResolveConfig config = new AutoBindFieldResolveConfig(this);
        AutoBindField autoBind = CastUtils.getBeanFieldAnnotation(beanField, AutoBindField.class);
        if (autoBind != null) {
            boolean deepSeek = config.deepSeek() && autoBind.deepSeek();
            if (!Strings.isNullOrEmpty(autoBind.recvFieldName()) && autoBind.recvFieldName().contains(".")) {
                deepSeek = false;
            }
            if (deepSeek) {
                config.enableDeepSeek();
            }
            config.setDateFormat(autoBind.dateFormat());
            config.setScale(autoBind.scale());
            config.setCharset(autoBind.charset());
            config.setRoundingMode(autoBind.roundingMode());
            config.setDefaultValue(autoBind.defaultValue());
            config.setDecimalFormat(autoBind.decimalFormat());
            config.setCustomConverter(autoBind.customConverter());
            config.setFormatter(autoBind.formatter());
            if (autoBind.lazyMode()) {
                config.enableLazyMode();
            }
        }
        return config;
    }
}
