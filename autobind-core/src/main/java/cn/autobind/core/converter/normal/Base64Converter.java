package cn.autobind.core.converter.normal;


import cn.autobind.core.config.AutoBindResolveConfig;
import cn.autobind.core.ResolveConfig;
import cn.autobind.core.config.ResolveConfigs;
import cn.autobind.core.AutoBindField.Formatter;
import cn.autobind.core.converter.Converter;
import cn.autobind.core.utils.StringUtils;

import java.nio.charset.Charset;
import java.nio.charset.StandardCharsets;
import java.util.Base64;
import java.util.Optional;

/**
 * @author houqq
 * @version 1.0.0
 * @description
 * @date 2026/02/03
 */
public class Base64Converter implements Converter<String, String> {

    private final ResolveConfig resolveConfig;

    public Base64Converter(ResolveConfig resolveConfig) {
        this.resolveConfig = Optional.ofNullable(resolveConfig).orElse(ResolveConfigs.defaultConfig());
    }

    @Override
    public String convert(String source) {
        if (StringUtils.isNullOrEmpty(source)) {
            return null;
        }
        try {
            Charset charset;
            if (StringUtils.isNullOrEmpty(resolveConfig.charset())) {
                charset = StandardCharsets.UTF_8;
            } else {
                charset = Charset.forName(resolveConfig.charset());
            }
            if (!(resolveConfig instanceof AutoBindResolveConfig)) {
                return null;
            }
            AutoBindResolveConfig autoBindResolveConfig = (AutoBindResolveConfig) resolveConfig;
            if (autoBindResolveConfig.formatter() == Formatter.BASE64_ENCODE) {
                return Base64.getEncoder().encodeToString(source.getBytes(charset));
            } else if (autoBindResolveConfig.formatter() == Formatter.BASE64_ENCODE_URL) {
                return Base64.getUrlEncoder().encodeToString(source.getBytes(charset));
            } else if (autoBindResolveConfig.formatter() == Formatter.BASE64_DECODE) {
                return new String(Base64.getDecoder().decode(source), charset);
            } else if (autoBindResolveConfig.formatter() == Formatter.BASE64_DECODE_URL) {
                return new String(Base64.getUrlDecoder().decode(source), charset);
            } else if (autoBindResolveConfig.formatter() == Formatter.BASE64_DECODE_MIME) {
                byte[] bytes = Base64.getMimeDecoder().decode(source);
                return new String(bytes, resolveConfig.charset());
            } else if (autoBindResolveConfig.formatter() == Formatter.BASE64_ENCODE_MIME) {
                return Base64.getMimeEncoder().encodeToString(source.getBytes(Charset.forName(resolveConfig.charset())));
            } else {
                return source;
            }
        } catch (Exception e) {
            return null;
        }
    }
}
