package cn.autobind.core.writer;

import java.lang.reflect.Modifier;

/**
 * @author houqq
 * @version 1.0.0
 * @description
 * @date 2026/04/18
 */
public interface ClassWriter {

    MethodWriter addMethod(Modifier[] modifiers, String methodName, Class<?> returnType, Class<?>[] parameterTypes, Class<?>[] exceptionTypes);

    MethodWriter addMethod(Modifier[] modifiers, String methodName, Class<?> returnType, Class<?>[] parameterTypes);

    MethodWriter addMethod(Modifier[] modifiers, String methodName, Class<?> returnType);

    FieldWriter addField(Modifier[] modifiers, Class<?> fieldType, String fieldName);

}
