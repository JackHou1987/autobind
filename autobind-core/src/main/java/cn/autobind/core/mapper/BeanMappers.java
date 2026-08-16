/**
 *
 */
package cn.autobind.core.mapper;

import cn.autobind.core.ResolveConfig;
import cn.autobind.core.TypeInfo;
import cn.autobind.core.mapper.interceptor.BeanToMapInterceptor;
import cn.autobind.core.utils.CastUtils;
import net.bytebuddy.ByteBuddy;
import net.bytebuddy.ClassFileVersion;
import net.bytebuddy.dynamic.loading.ClassLoadingStrategy;
import net.bytebuddy.matcher.ElementMatchers;

import java.util.HashMap;
import java.util.Map;
import java.util.UUID;


/**
 * BeanMappers
 * @author houqq
 * @date: 2025年11月10日
 */
public class BeanMappers {

    private static final Map<TypeInfo, BeanMapper<?>> BEAN_MAPPER = new HashMap<>();

    public static <T> BeanMapper<T> getMapper(Class<?> sourceClass, TypeInfo targetType, ResolveConfig config) {
        if (targetType == null) {
            throw new IllegalStateException("get mapper error, unkown type");
        }
        if (Map.class.isAssignableFrom(targetType.resolveOrObject())) {
            return CastUtils.castSafe(BEAN_MAPPER.computeIfAbsent(targetType, key -> {
                try {
                    Class<?> beanMapperClass = new ByteBuddy()
                            .with(ClassFileVersion.JAVA_V8)
                            .subclass(AbstractBeanMapper.class)
                            .name("cn.autobind.core.mapper.BeanMapper$" + UUID.randomUUID().toString().replace("-", ""))
                            .method(ElementMatchers.named("beanToMap"))
                            .intercept(new BeanToMapInterceptor(sourceClass))
                            .make()
                            .load(Thread.currentThread().getContextClassLoader(),
                                    ClassLoadingStrategy.Default.INJECTION).getLoaded();
                    return CastUtils.castSafe(beanMapperClass.getDeclaredConstructor().newInstance());
                } catch (Throwable e) {
                    e.printStackTrace();
                    throw new IllegalStateException(e);
                }
            }));
        } else {
            BeanMapper<?> beanMapper = new DefaultBeanMapper<T>(targetType);
            beanMapper.setConfig(config);
            return CastUtils.castSafe(beanMapper);
        }
    }
}
