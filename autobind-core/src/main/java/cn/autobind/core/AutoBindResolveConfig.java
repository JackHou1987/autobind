package cn.autobind.core;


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

    boolean lazyMode();

    AutoBindResolveConfig enableLazyMode();
}
