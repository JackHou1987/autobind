package cn.autobind.core.config;

import cn.autobind.core.AutoBindField;
import cn.autobind.core.AutoBindField.Formatter;
import cn.autobind.core.ResolveConfig;

/**
 * @author houqq
 * @version 1.0.0
 * @description
 * @date 2026/04/01
 */
public interface AutoBindResolveConfig extends ResolveConfig {

    Formatter formatter();

    AutoBindResolveConfig withFormatter(Formatter formatter);

    boolean deepSeek();

    AutoBindResolveConfig withDeepSeek();

    AutoBindResolveConfig merge(AutoBindField autoBindField);
}
