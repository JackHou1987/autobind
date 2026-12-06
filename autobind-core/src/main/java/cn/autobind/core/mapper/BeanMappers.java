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
        String cacheKey = cacheKey(sourceClass, targetType);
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
                    return CastUtils.castSafe(beanMapperClass.getDeclaredConstructor().newInstance());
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
                    return CastUtils.castSafe(beanMapperClass.getDeclaredConstructor(TypeInfo.class).newInstance(targetType));
                } catch (Throwable e) {
                    e.printStackTrace();
                    throw new IllegalStateException(e);
                }
            }));
        }
    }

    private static String cacheKey(Class<?> sourceClass, TypeInfo targetType) {
        return sourceClass.getName() + "_" + targetType.toString();
    }
}
