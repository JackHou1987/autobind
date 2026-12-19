package cn.autobind.core.converter.resolvable;


import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.io.InputStream;

import cn.autobind.core.ResolveConfig;
import cn.autobind.core.TypeInfo;
import cn.autobind.core.converter.AbstractResolvableConverter;
import cn.autobind.core.result.DefaultResult;
import cn.autobind.core.result.Result;
import cn.autobind.core.utils.CastUtils;
import cn.autobind.core.utils.ClassUtils;
import cn.autobind.core.utils.TypeUtils;


/**
 * Class 字节内容转换器：Class 源 → byte[]/Byte[] 目标，读取该类的 .class 字节内容。
 * <p>语义边界（仅针对 Class 源 + byte[]/Byte[] 目标场景）：</p>
 * <ol>
 * <li>资源路径由 {@link ClassUtils#classResourcePath} 派生（getName() 包分隔符 '.' → '/'，
 * 嵌套类 '$' 保留），经 ClassLoader.getResourceAsStream 读取；
 * 源类 ClassLoader 为 null（bootstrap 加载）回退系统 ClassLoader，再回退上下文 ClassLoader</li>
 * <li>资源不可读（资源缺失、IO 异常）返回 error Result，failFast 语义由基类统一处理</li>
 * <li>Byte[] 目标逐元素装箱；byte[] 目标直接返回字节数组</li>
 * </ol>
 * <p>非 Class 源的 byte[]/Byte[] 目标回退 {@link ArrayConverter} 既有数组语义（元素逐个转换），
 * 保持其他源类型的行为不变。</p>
 *
 * @author houqq
 * @version 1.0.0
 */
public class ClassBytesConverter extends AbstractResolvableConverter {

    public static ClassBytesConverter instance = new ClassBytesConverter();

    private ClassBytesConverter() {
    }

    @Override
    protected <T> Result<T> doConvert(Object source, TypeInfo targetType, ResolveConfig config) {
        if (source == null) {
            return DefaultResult.successResult();
        }
        if (!(source instanceof Class)) {
            // 非 Class 源：回退 ArrayConverter 既有数组语义（元素逐个转换），
            // 保持 byte[]/Byte[] 目标对其他源类型的行为不变
            Result<T> fallback = CastUtils.castSafe(
                    ArrayConverter.instance.convert(source, targetType, config));
            return fallback;
        }
        Class<?> sourceClass = (Class<?>) source;
        String resourcePath = ClassUtils.classResourcePath(sourceClass);
        if (resourcePath == null) {
            return DefaultResult.errorResult("can not resolve class resource path: " + sourceClass.getName());
        }
        try {
            byte[] bytes = readClassBytes(sourceClass, resourcePath);
            if (bytes == null) {
                return DefaultResult.errorResult("class resource not found: " + resourcePath);
            }
            Class<?> targetClass = targetType.resolve();
            if (targetClass == Byte[].class) {
                // Byte[] 目标：逐元素装箱（数组转换器语义下与 byte[] 等价的包装形态）
                Byte[] boxed = new Byte[bytes.length];
                for (int i = 0; i < bytes.length; i++) {
                    boxed[i] = bytes[i];
                }
                return DefaultResult.successResult(CastUtils.castSafe(boxed));
            }
            return DefaultResult.successResult(CastUtils.castSafe(bytes));
        } catch (IOException e) {
            return DefaultResult.errorResult("read class bytes failed: " + e.getMessage());
        }
    }

    /**
     * 读取 .class 资源字节：优先源类自己的 ClassLoader，
     * bootstrap 加载（getClassLoader() == null）回退系统 ClassLoader
     */
    private static byte[] readClassBytes(Class<?> sourceClass, String resourcePath) throws IOException {
        ClassLoader classLoader = sourceClass.getClassLoader();
        InputStream in = classLoader != null
                ? classLoader.getResourceAsStream(resourcePath)
                : ClassLoader.getSystemResourceAsStream(resourcePath);
        if (in == null) {
            // 回退：TypeUtils 上下文 ClassLoader（跨加载器场景兜底）
            in = TypeUtils.getClassLoader().getResourceAsStream(resourcePath);
        }
        if (in == null) {
            return null;
	}
        try (InputStream stream = in; ByteArrayOutputStream buffer = new ByteArrayOutputStream(1024)) {
            byte[] chunk = new byte[4096];
            int read;
            while ((read = stream.read(chunk)) != -1) {
                buffer.write(chunk, 0, read);
            }
            return buffer.toByteArray();
        }
    }
}