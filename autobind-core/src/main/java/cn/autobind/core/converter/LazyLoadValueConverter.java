/**
 *
 */
package cn.autobind.core.converter;

import java.util.Optional;

import cn.autobind.core.*;
import cn.autobind.core.config.ResolveConfigs;
import cn.autobind.core.exception.AutoBindException;
import cn.autobind.core.mapper.DefaultResult;
import cn.autobind.core.generater.Generaters;
import cn.autobind.core.utils.CastUtils;
import cn.autobind.core.utils.TypeUtils;

/**
 * 当生成的map、collection或者java bean对象时不立即转换其中值，等待第一次使用时进行转换
 * @author houqq
 * @date: 2025年8月13日
 */
public class LazyLoadValueConverter implements ResolvableConverter {

    public static LazyLoadValueConverter instance = new LazyLoadValueConverter();

    private LazyLoadValueConverter() {

    }

    @Override
    public <T> Result<T> convert(Object source, TypeInfo targetType, ResolveConfig config) {
        ResolveConfig resoveConfigs = Optional.ofNullable(config).orElse(ResolveConfigs.defaultConfig());
        if (!(resoveConfigs instanceof AutoBindResolveConfig)) {
            throw new AutoBindException("unsupport type");
        }
        AutoBindResolveConfig resoveConfig = (AutoBindResolveConfig) resoveConfigs;
        DefaultResult<Object> defaultResult = new DefaultResult<>();
        if (TypeUtils.isMapClass(targetType.resolve())) {
            Object proxy = Generaters.lazyLoadProxyGenerater(targetType.resolve(), () -> {
                try {
                    Result<T> result = MapConverter.instance.convert(source, targetType, resoveConfig.enableLazyMode());
                    defaultResult.setResultMsg(result.resultMsg());
                    return result.instance();
                } catch (Exception e) {
                    throw new IllegalStateException(e);
                }
            }).generate();
            defaultResult.setInstance(proxy);
            return CastUtils.castSafe(defaultResult);
        } else if (TypeUtils.isCollectionClass(targetType.resolve())) {
            Object proxy = Generaters.lazyLoadProxyGenerater(targetType.resolve(), () -> {
                try {
                    Result<T> result = CollectionConverter.instance.convert(source, targetType, resoveConfig.enableLazyMode());
                    defaultResult.setResultMsg(result.resultMsg());
                    return result.instance();
                } catch (Exception e) {
                    throw new IllegalStateException(e);
                }
            }).generate();
            defaultResult.setInstance(proxy);
            return CastUtils.castSafe(defaultResult);
        } else if (TypeUtils.isJavaBeanClass(targetType.resolve())) {
            Object proxy = Generaters.lazyLoadProxyGenerater(targetType.resolve(), () -> {
                try {
                    Result<T> result = JavaBeanConverter.instance.convert(source, targetType, resoveConfig.enableLazyMode());
                    defaultResult.setResultMsg(result.resultMsg());
                    return result.instance();
                } catch (Exception e) {
                    throw new IllegalStateException(e);
                }
            }).generate();
            defaultResult.setInstance(proxy);
            return CastUtils.castSafe(defaultResult);
        } else {
            throw new AutoBindException("unsupport type");
        }

    }

}
