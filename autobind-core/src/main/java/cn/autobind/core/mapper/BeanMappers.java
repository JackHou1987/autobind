/**
 *
 */
package cn.autobind.core.mapper;

import cn.autobind.core.TypeInfo;
import cn.autobind.core.mapper.interceptor.BeanToMapInterceptor;
import cn.autobind.core.mapper.interceptor.MapToBeanInterceptor;
import cn.autobind.core.utils.CastUtils;
import net.bytebuddy.ByteBuddy;
import net.bytebuddy.ClassFileVersion;
import net.bytebuddy.asm.AsmVisitorWrapper;
import net.bytebuddy.description.field.FieldDescription;
import net.bytebuddy.description.field.FieldList;
import net.bytebuddy.description.method.MethodList;
import net.bytebuddy.description.type.TypeDescription;
import net.bytebuddy.dynamic.loading.ClassLoadingStrategy;
import net.bytebuddy.implementation.Implementation;
import net.bytebuddy.implementation.MethodCall;
import net.bytebuddy.jar.asm.ClassVisitor;
import net.bytebuddy.jar.asm.ClassWriter;
import net.bytebuddy.matcher.ElementMatchers;
import net.bytebuddy.pool.TypePool;

import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

import cn.autobind.core.ResolveConfig;
import cn.autobind.core.config.AutoBindResolveConfig;
import cn.autobind.core.config.ResolveConfigs;


/**
 * BeanMappers
 * @author houqq
 * @date: 2025年11月10日
 */
public class BeanMappers {

    private static final Map<String, BeanMapper<?>> BEAN_MAPPER = new ConcurrentHashMap<>();

    private static final AsmVisitorWrapper COMPUTE_FRAMES = new AsmVisitorWrapper.AbstractBase() {
        @Override
        public int mergeWriter(int flags) {
            return flags | ClassWriter.COMPUTE_FRAMES;
        }

        @Override
        public ClassVisitor wrap(TypeDescription instrumentedType,
                                 ClassVisitor classVisitor,
                                 Implementation.Context implementationContext,
                                 TypePool typePool,
                                 FieldList<FieldDescription.InDefinedShape> fields,
                                 MethodList<?> methods,
                                 int writerFlags,
                                 int readerFlags) {
            return classVisitor; // 不做额外转换，仅借 mergeWriter 注入标志
        }
    };

    public static <T> BeanMapper<T> getMapper(Class<?> sourceClass, TypeInfo targetType, ResolveConfig config) {
        if (targetType == null) {
            throw new IllegalStateException("get mapper error, unkown type");
        }
        ResolveConfig effectiveConfig = config != null ? config : ResolveConfigs.defaultConfig();
        String cacheKey = cacheKey(sourceClass, targetType, effectiveConfig);
        if (Map.class.isAssignableFrom(targetType.resolveOrObject())) {
            return CastUtils.castSafe(BEAN_MAPPER.computeIfAbsent(cacheKey, key -> {
                try {
                    Class<?> beanMapperClass = new ByteBuddy()
                            .with(ClassFileVersion.JAVA_V8)
                            .subclass(AbstractBeanMapper.class)
                            .visit(COMPUTE_FRAMES)
                            .name("cn.autobind.core.mapper.BeanMapper$" + UUID.randomUUID().toString().replace("-", ""))
                            .method(ElementMatchers.named("beanToMap"))
                            .intercept(new BeanToMapInterceptor(sourceClass))
                            .make()
                            .load(Thread.currentThread().getContextClassLoader(),
                                    ClassLoadingStrategy.Default.INJECTION).getLoaded();
                    BeanMapper<?> mapper = CastUtils.castSafe(beanMapperClass.getDeclaredConstructor().newInstance());
                    mapper.setConfig(effectiveConfig);
                    return mapper;
                } catch (Throwable e) {
                    e.printStackTrace();
                    throw new IllegalStateException(e);
                }
            }));
        } else {
            return CastUtils.castSafe(BEAN_MAPPER.computeIfAbsent(cacheKey, key -> {
                try {
                    Class<?> beanMapperClass = new ByteBuddy()
                            .with(ClassFileVersion.JAVA_V8)
                            .subclass(AbstractBeanMapper.class)
                            .visit(COMPUTE_FRAMES)
                            .name("cn.autobind.core.mapper.MapToBeanMapper" +
                                    UUID.randomUUID().toString().replace("-", ""))
                            .constructor(ElementMatchers.takesArguments(TypeInfo.class))   // 拦截已继承的 (TypeInfo) 构造器
                            .intercept(MethodCall.invoke(
                                            AbstractBeanMapper.class.getDeclaredConstructor(TypeInfo.class))
                                    .withArgument(0))
                            .method(ElementMatchers.named("bind"))
                            .intercept(new MapToBeanInterceptor(targetType.resolveOrObject()))
                            .make()
                            .load(Thread.currentThread().getContextClassLoader(),
                                    ClassLoadingStrategy.Default.INJECTION).getLoaded();
                    BeanMapper<?> mapper = CastUtils.castSafe(beanMapperClass.getDeclaredConstructor(TypeInfo.class).newInstance(targetType));
                    mapper.setConfig(effectiveConfig);
                    return mapper;
                } catch (Throwable e) {
                    e.printStackTrace();
                    throw new IllegalStateException(e);
                }
            }));
        }
    }

    private static String cacheKey(Class<?> sourceClass, TypeInfo targetType, ResolveConfig config) {
        return sourceClass.getName() + "_" + targetType + "_" + configFingerprint(config);
    }

    /**
     * 按配置的有效取值生成指纹，作为 mapper 缓存键的一部分：
     * 相同（源类、目标类型、配置取值）只生成并缓存一个 mapper；
     * 配置取值不同时生成新 mapper 并注入配置，
     * 确保 deepSeek/dateFormat/scale 等全局配置能传导进字段级转换
     */
    private static String configFingerprint(ResolveConfig config) {
        if (config == null) {
            return "null";
        }
        StringBuilder fp = new StringBuilder(64);
        fp.append(config.fastMode()).append('|')
                .append(config.scale()).append('|')
                .append(config.dateFormat()).append('|')
                .append(config.decimalFormat()).append('|')
                .append(config.roundingMode()).append('|')
                .append(config.defaultValue()).append('|')
                .append(config.charset()).append('|')
                .append(config.failFast()).append('|')
                .append(config.validationEnable()).append('|')
                .append(config.customConverter() == null ? "null" : config.customConverter().getClass().getName()).append('|')
                .append(config.validator() == null ? "null" : String.valueOf(System.identityHashCode(config.validator())));
        if (config instanceof AutoBindResolveConfig) {
            AutoBindResolveConfig autoBindConfig = (AutoBindResolveConfig) config;
            fp.append('|').append(autoBindConfig.deepSeek()).append('|')
                    .append(autoBindConfig.formatter());
        }
        return fp.toString();
    }
}
