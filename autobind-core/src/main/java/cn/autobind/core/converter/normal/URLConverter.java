package cn.autobind.core.converter.normal;


import cn.autobind.core.config.AutoBindResolveConfig;
import cn.autobind.core.ResolveConfig;
import cn.autobind.core.config.ResolveConfigs;
import cn.autobind.core.AutoBindField.Formatter;
import cn.autobind.core.converter.Converter;
import cn.autobind.core.utils.StringUtils;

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
        this.resolveConfig = Optional.ofNullable(resolveConfig).orElse(ResolveConfigs.defaultConfig());
    }

    @Override
    public String convert(String source) {
        try {
            if (StringUtils.isNullOrEmpty(source)) {
                return null;
            }
            if (!(resolveConfig instanceof AutoBindResolveConfig)) {
                return source;
            }
            AutoBindResolveConfig autoBindResolveConfig = (AutoBindResolveConfig) resolveConfig;
            if (autoBindResolveConfig.formatter() == Formatter.URL_ENCODE) {
                return URLEncoder.encode(source, resolveConfig.charset());
            } else if (autoBindResolveConfig.formatter() == Formatter.URL_DECODE) {
                return URLDecoder.decode(source, resolveConfig.charset());
            } else {
                return source;
            }
        } catch (Exception e) {
            return source;
        }
    }
}
