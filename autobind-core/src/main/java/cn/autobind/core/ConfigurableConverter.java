package cn.autobind.core;

import cn.autobind.core.config.ResolveConfig;

import java.io.UnsupportedEncodingException;

/**
 * @author houqq
 * @version 1.0.0
 * @description
 * @date 2026/01/12
 */
@FunctionalInterface
public interface ConfigurableConverter<S, T> {

    T convert(S source, ResolveConfig config) throws UnsupportedEncodingException;

}
