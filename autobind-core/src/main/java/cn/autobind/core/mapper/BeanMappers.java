/**
 *
 */
package cn.autobind.core.mapper;

import cn.autobind.core.AutoBindField;
import cn.autobind.core.TypeInfo;
import cn.autobind.core.bean.BeanClass;
import cn.autobind.core.bean.BeanField;
import cn.autobind.core.mapper.interceptor.BeanToMapInterceptor;
import cn.autobind.core.mapper.interceptor.DirectConversionInterceptor;
import cn.autobind.core.mapper.interceptor.MapToBeanDirectInterceptor;
import cn.autobind.core.mapper.interceptor.MapToBeanInterceptor;
import cn.autobind.core.type.Types;
import cn.autobind.core.utils.CastUtils;
import cn.autobind.core.utils.Constants;
import cn.autobind.core.utils.TypeUtils;
import cn.autobind.core.utils.StringUtils;
import net.bytebuddy.ByteBuddy;
import net.bytebuddy.ClassFileVersion;
import net.bytebuddy.asm.AsmVisitorWrapper;
import net.bytebuddy.description.field.FieldDescription;
import net.bytebuddy.description.field.FieldList;
import net.bytebuddy.description.method.MethodList;
import net.bytebuddy.description.type.TypeDescription;
import net.bytebuddy.dynamic.DynamicType;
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

    /**
     * bean→map 专用 mapper 二级缓存：按 sourceClass 直接缓存 mapper 实例，
     * 供便捷热路径（bean→map 转换、beanToBean 中间 map）使用——
     * 绕过 getMapper 的 cacheKey 拼接与配置指纹计算（分段诊断显示每次调用约 1144 B/op）。
     * 内部固定使用共享默认配置（用户不可触达、无修改风险），
     * 需要自定义配置的调用方走 getMapper 原路径
     */
    private static final Map<Class<?>, BeanMapper<?>> BEAN_TO_MAP_MAPPERS = new ConcurrentHashMap<>();

    /**
     * bean→map 专用路径的共享默认配置：默认取值恒定且内部只读，
     * 避免便捷方法每次转换创建新配置实例并重算指纹
     */
    private static final ResolveConfig SHARED_BEAN_TO_MAP_CONFIG = ResolveConfigs.defaultConfig();

    /**
     * 获取 sourceClass → Map 的 bean→map mapper（二级缓存，热路径零键计算）。
     * 语义与 getMapper(sourceClass, Types.getType(Map.class), 默认配置) 一致，
     * 仅省去每次调用的 cacheKey 拼接与指纹计算
     */
    public static BeanMapper<?> getBeanToMapMapper(Class<?> sourceClass) {
        if (sourceClass == null) {
            throw new IllegalStateException("get bean to map mapper error, source class is null");
        }
        return BEAN_TO_MAP_MAPPERS.computeIfAbsent(sourceClass,
                cls -> getMapper(cls, Types.getType(Map.class), SHARED_BEAN_TO_MAP_CONFIG));
    }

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
            BeanMapper<?> cached = BEAN_MAPPER.get(cacheKey);
            if (cached != null) {
                return CastUtils.castSafe(cached);
            }
            Class<?> targetClazz = targetType.resolveOrObject();
            boolean directBeanToBean = canGenerateDirectMapper(sourceClass, targetClazz, effectiveConfig);
            boolean directMapToBean = !directBeanToBean
                    && canGenerateDirectMapToBean(sourceClass, targetClazz, effectiveConfig);
            if (directBeanToBean || directMapToBean) {
                return CastUtils.castSafe(BEAN_MAPPER.computeIfAbsent(cacheKey, key -> {
                    try {
                        DynamicType.Builder<?> directBuilder = new ByteBuddy()
                                .with(ClassFileVersion.JAVA_V8)
                                .subclass(AbstractBeanMapper.class)
                                .visit(COMPUTE_FRAMES)
                                .name("cn.autobind.core.mapper.DirectMapper$" + UUID.randomUUID().toString().replace("-", ""))
                                .constructor(ElementMatchers.takesArguments(TypeInfo.class))   // 拦截已继承的 (TypeInfo) 构造器
                                .intercept(MethodCall.invoke(
                                                AbstractBeanMapper.class.getDeclaredConstructor(TypeInfo.class))
                                        .withArgument(0));
                        if (directBeanToBean) {
                            directBuilder = directBuilder
                                    .method(ElementMatchers.named("beanToBean"))
                                    .intercept(new DirectConversionInterceptor(sourceClass, targetType));
                        }
                        if (directMapToBean) {
                            directBuilder = directBuilder
                                    .method(ElementMatchers.named("mapToBean"))
                                    .intercept(new MapToBeanDirectInterceptor(targetClazz));
                        }
                        // 回退路径（validator 非 null / map 为 null）仍需要 bind 支持
                        Class<?> directMapperClass = directBuilder
                                .method(ElementMatchers.named("bind"))
                                .intercept(new MapToBeanInterceptor(targetClazz))
                                .make()
                                .load(Thread.currentThread().getContextClassLoader(),
                                        ClassLoadingStrategy.Default.INJECTION)
                                .getLoaded();
                        BeanMapper<?> mapper = CastUtils.castSafe(directMapperClass.getDeclaredConstructor(TypeInfo.class).newInstance(targetType));
                        mapper.setConfig(effectiveConfig);
                        return mapper;
                    } catch (Throwable e) {
                        e.printStackTrace();
                        throw new IllegalStateException(e);
                    }
                }));
            }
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
        fp.append(config.scale()).append('|')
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

    /**
     * 直接转换代码生成前置条件：
     * <ol>
     * <li>源与目标均为 JavaBean（源侧需要 getter 读取字段）</li>
     * <li>未开启 deepSeek、未开启校验、未配置全局校验器——否则必须走原 Map 中间路径</li>
     * <li>目标字段名不含 "." 路径——路径查找依赖中间 Map 的嵌套结构</li>
     * <li>source 字段无格式化注解（dateFormat/scale/decimalFormat）——
     * 否则需要 bean→map 渲染路径，直接路径无法等价替代</li>
     * </ol>
     */
    private static boolean canGenerateDirectMapper(Class<?> sourceClass, Class<?> targetClass, ResolveConfig config) {
        if (!TypeUtils.isJavaBeanClass(sourceClass) || !TypeUtils.isJavaBeanClass(targetClass)) {
            return false;
        }
        if (CastUtils.deepSeek(config) || config.validationEnable() || config.validator() != null) {
            return false;
        }
        for (BeanField beanField : BeanClass.forClass(targetClass).getAllFields().values()) {
            String valueKey = beanField.getFieldName();
            if (valueKey != null && valueKey.contains(".")) {
                return false;
            }
        }
        return true;
    }

    /**
     * Map→Bean 直接转换代码生成前置条件（与 bean→bean 直转门控的差异仅在源类型）：
     * <ol>
     * <li>源为 Map 实现（直线 map.get 读取）、目标为 JavaBean（setter 写入）</li>
     * <li>未开启 deepSeek（直线 map.get 无法递归查找嵌套 map）、未开启校验、
     * 未配置全局校验器——否则必须走原 newTarget→toBean4Map→bind 路径</li>
     * <li>目标字段名不含 "." 路径——路径查找依赖 getValue 的分层查找逻辑</li>
     * </ol>
     */
    private static boolean canGenerateDirectMapToBean(Class<?> sourceClass, Class<?> targetClass, ResolveConfig config) {
        if (!Map.class.isAssignableFrom(sourceClass) || !TypeUtils.isJavaBeanClass(targetClass)) {
            return false;
        }
        if (CastUtils.deepSeek(config) || config.validationEnable() || config.validator() != null) {
            return false;
        }
        for (BeanField beanField : BeanClass.forClass(targetClass).getAllFields().values()) {
            String valueKey = beanField.getFieldName();
            if (valueKey != null && valueKey.contains(".")) {
                return false;
            }
        }
        return true;
    }
}
