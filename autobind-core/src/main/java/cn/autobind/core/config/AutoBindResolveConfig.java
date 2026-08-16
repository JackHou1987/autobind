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

    AutoBindResolveConfig setFormatter(Formatter formatter);

    boolean deepSeek();

    AutoBindResolveConfig enableDeepSeek();

    AutoBindResolveConfig merge(AutoBindField autoBindField);
}
