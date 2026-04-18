package cn.autobind.core.converter;


import cn.autobind.core.ResolveConfig;

/**
 * @author houqq
 * @version 1.0.0
 * @description
 * @date 2026/01/12
 */
@FunctionalInterface
public interface ConfigurableConverter<S, T> {

    T convert(S source, ResolveConfig config);

}
