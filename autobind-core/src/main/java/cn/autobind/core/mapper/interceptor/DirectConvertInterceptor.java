package cn.autobind.core.mapper.interceptor;

import cn.autobind.core.TypeInfo;
import cn.autobind.core.bean.BeanClass;
import cn.autobind.core.bean.BeanField;
import cn.autobind.core.utils.CastUtils;
import net.bytebuddy.description.method.MethodDescription;
import net.bytebuddy.dynamic.scaffold.InstrumentedType;
import net.bytebuddy.implementation.Implementation;
import net.bytebuddy.implementation.bytecode.ByteCodeAppender;
import net.bytebuddy.jar.asm.MethodVisitor;

import java.util.Map;

/**
 * DirectConvertInterceptor
 *
 * @author jackhou1987
 * @version 1.0
 * @date 2026/11/14 14:32
 */
public class DirectConvertInterceptor implements Implementation {

    private final BeanClass sourceClass;

    private final BeanClass targetClass;

    public DirectConvertInterceptor(Class<?> sourceClass, TypeInfo targetType) {
        this.sourceClass = BeanClass.forClass(sourceClass);
        this.targetClass = BeanClass.forClass(targetType.resolveOrObject());
    }


    @Override
    public ByteCodeAppender appender(Target implementationTarget) {
        return (methodVisitor, implementationContext, instrumentedMethod) -> {
            Map<String, BeanField> beanFieldMap = targetClass.getAllFields();
            beanFieldMap.forEach((methodName, beanField) -> {
                
            });
            return null;
        };
    }

    @Override
    public InstrumentedType prepare(InstrumentedType instrumentedType) {
        return instrumentedType;
    }
}
