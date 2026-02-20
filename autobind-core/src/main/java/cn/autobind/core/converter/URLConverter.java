package cn.autobind.core.converter;


import cn.autobind.core.Converter;
import cn.autobind.core.ConverterType;
import cn.autobind.core.config.ResolveConfig;
import com.google.common.base.Strings;

import java.net.URLDecoder;
import java.net.URLEncoder;
import java.util.Optional;

/**
 * @author houqq
 * @version 1.0.0
 * @description
 * @date 2026/02/17
 */
public class URLConverter implements Converter<String, String> {

    private final ResolveConfig resolveConfig;

    public URLConverter(ResolveConfig resolveConfig) {
        this.resolveConfig = Optional.ofNullable(resolveConfig).orElse(ResolveConfig.defaultConfig());
    }

    @Override
    public String convert(String source) {
        try {
            if (Strings.isNullOrEmpty(source)) {
                return null;
            } else if (resolveConfig.converterType() == ConverterType.URL_ENCODE) {
                return URLEncoder.encode(source, resolveConfig.charset());
            } else if (resolveConfig.converterType() == ConverterType.URL_DECODE) {
                return URLDecoder.decode(source, resolveConfig.charset());
            } else {
                return null;
            }
        } catch (Exception e) {
            return source;
        }
    }
}
