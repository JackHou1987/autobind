package cn.autobind.excel.config;

import cn.autobind.core.AutoBindField;
import cn.autobind.core.BeanField;
import cn.autobind.core.ResolveConfig;
import cn.autobind.core.config.AbstractResolveConfig;
import cn.autobind.core.config.AutoBindFieldResolveConfig;
import cn.autobind.core.config.ResolveConfigs;
import cn.autobind.core.utils.CastUtils;
import cn.autobind.excel.AutoBindExcelField;
import com.google.common.base.Strings;

import java.util.Optional;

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
            config.setDateFormat(autoBind.dateFormat());
            config.setScale(autoBind.scale());
            config.setCharset(autoBind.charset());
            config.setRoundingMode(autoBind.roundingMode());
            config.setDefaultValue(autoBind.defaultValue());
            config.setDecimalFormat(autoBind.decimalFormat());
            config.setCustomConverter(autoBind.customConverter());
        }
        return config;
    }
}
