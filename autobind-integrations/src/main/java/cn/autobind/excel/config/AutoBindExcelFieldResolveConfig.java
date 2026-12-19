package cn.autobind.excel.config;

import cn.autobind.core.bean.BeanField;
import cn.autobind.core.ResolveConfig;
import cn.autobind.core.config.AbstractResolveConfig;
import cn.autobind.core.utils.CastUtils;
import cn.autobind.excel.AutoBindExcelField;

/**
 * @author houqq
 * @version 1.0.0
 * @description
 * @date 2026/04/01
 */
public class AutoBindExcelFieldResolveConfig extends AbstractResolveConfig {

    public AutoBindExcelFieldResolveConfig() {
    }

    public AutoBindExcelFieldResolveConfig(ResolveConfig resolveConfig) {
        super(resolveConfig);
    }

    @Override
    public ResolveConfig merge(BeanField beanField) {
        AutoBindExcelFieldResolveConfig config = new AutoBindExcelFieldResolveConfig(this);
        AutoBindExcelField autoBind = CastUtils.getBeanFieldAnnotation(beanField, AutoBindExcelField.class);
        if (autoBind != null) {
            config.withDateFormat(autoBind.dateFormat());
            config.withScale(autoBind.scale());
            config.withCharset(autoBind.charset());
            config.withRoundingMode(autoBind.roundingMode());
            config.withDefaultValue(autoBind.defaultValue());
            config.withDecimalFormat(autoBind.decimalFormat());
            config.withCustomConverter(autoBind.customConverter());
        }
        return config;
    }
}
