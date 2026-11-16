package cn.autobind.core.mapper.interceptor;

import cn.autobind.core.ResolveConfig;
import cn.autobind.core.TypeInfo;
import cn.autobind.core.bean.BeanClass;
import cn.autobind.core.bean.BeanField;
import cn.autobind.core.converter.ResolvableConverter;
import cn.autobind.core.utils.CastUtils;
import cn.autobind.core.utils.ClassUtils;
import net.bytebuddy.dynamic.scaffold.InstrumentedType;
import net.bytebuddy.implementation.Implementation;
import net.bytebuddy.implementation.bytecode.ByteCodeAppender;
import net.bytebuddy.jar.asm.Label;
import net.bytebuddy.jar.asm.MethodVisitor;
import net.bytebuddy.jar.asm.Opcodes;
import org.springframework.asm.Type;

import java.util.LinkedHashMap;
import java.util.Map;

/**
 * MapToBeanInterceptor
 *
 * @author jackhou1987
 * @version 1.0
 * @date 16/8/2026 下午3:58
 */
public class MapToBeanInterceptor implements Implementation {

    /**
     * bean在局部变量表的位置
     */
    private final int BEAN_SLOT_INDEX = 1;

    /**
     * result在局部变量表的位置
     */
    private final int RESULT_MAP_SLOT_INDEX = 3;

    /**
     * converter5在局部变量表的位置
     */
    private final int CONVERTER_SLOT_INDEX = 4;

    private final int VALUE_MAP_SLOT_INDEX = 2;


    private final BeanClass beanClass;

    private final String classDescriptor;

    private TypeInfo typeInfo;

    private ResolveConfig config;

    public MapToBeanInterceptor(Class<?> clazz, TypeInfo typeInfo, ResolveConfig config) {
        this.beanClass = BeanClass.forClass(clazz);
        this.classDescriptor = CastUtils.classNameToDescription(clazz);
        this.typeInfo = typeInfo;
        this.config = config;
    }

    public MapToBeanInterceptor(Class<?> clazz) {
        beanClass = BeanClass.forClass(clazz);
        classDescriptor = CastUtils.classNameToDescription(clazz);
    }

//    @Override
//    public ByteCodeAppender appender(Target target) {
//
//        return (mv, context, methodDescription) -> {
//            String thisType = methodDescription.getDeclaringType().asErasure().getInternalName();
//            Map<String, BeanField> beanFieldMap = beanClass.getAllFields();
//            if (MapUtils.isEmpty(beanFieldMap)) {
//                mv.visitInsn(Opcodes.RETURN);
//            }
//            this.createLinkedHashMap(mv);
//            mv.visitVarInsn(Opcodes.ASTORE, RESULT_MAP_SLOT_INDEX);
//            beanFieldMap.forEach((fieldName, beanField) -> {
//                TypeInfo fieldType = Types.getFieldType(beanField, typeInfo);
//                ResolveConfig resolveConfig = ResolveConfigs.create(config, beanField);
//                ResolvableConverter resolvableConverter = ResolvableConverters.getConverter(fieldType);
//                if (resolvableConverter == null) {
//                    return;
//                }
//                boolean deepSeek = CastUtils.deepSeek(resolveConfig);
//                loadCurrentInstance(mv);
//                loadStr(mv, beanField.getFieldName());
//                loadBeanMap(mv);
//                loadDeepSeek(mv, deepSeek);
//                invokeGetValueMethod(mv, thisType);
//                this.loadConverter(mv, resolvableConverter);
//                mv.visitInsn(Opcodes.SWAP);
//            });
//            mv.visitInsn(Opcodes.RETURN);
//            return new ByteCodeAppender.Size(6, 10);
//        };
//    }

    @Override
    public ByteCodeAppender appender(Target target) {

        return (mv, context, methodDescription) -> {
            String thisType = methodDescription.getDeclaringType().asErasure().getInternalName();
            Map<String, BeanField> beanFieldMap = beanClass.getAllFields();
            beanFieldMap.forEach((fieldName, value) -> {
                if (value.getType().isPrimitive()) {
                    Class<?> fieldType = value.getType();
                    Class<?> wrapper = ClassUtils.wrapperOf(fieldType);
                    String wrapperInternalName = CastUtils.classNameToDescription(wrapper);
                    String valueMethod = ClassUtils.valueOfMethodName(fieldType);
                    // 加载value map
                    mv.visitVarInsn(Opcodes.ALOAD, VALUE_MAP_SLOT_INDEX);
                    // 字段名称放入栈顶
                    mv.visitLdcInsn(fieldName);
                    invokeMapGetter(mv);
                    Label endlabel = new Label();
                    mv.visitInsn(Opcodes.DUP);
                    mv.visitTypeInsn(Opcodes.INSTANCEOF, wrapperInternalName);
                    mv.visitJumpInsn(Opcodes.IFEQ, endlabel);
                    mv.visitVarInsn(Opcodes.ALOAD, BEAN_SLOT_INDEX);
                    mv.visitTypeInsn(Opcodes.CHECKCAST, classDescriptor);
                    mv.visitInsn(Opcodes.SWAP);
                    mv.visitTypeInsn(Opcodes.CHECKCAST, wrapperInternalName);
                    mv.visitMethodInsn(Opcodes.INVOKEVIRTUAL, wrapperInternalName,
                            valueMethod, "()" + Type.getDescriptor(fieldType), false);
                    invokeSetter(mv, classDescriptor, value);
                    Label doneLabel = new Label();
                    mv.visitJumpInsn(Opcodes.GOTO, doneLabel);
                    mv.visitLabel(endlabel);
                    mv.visitInsn(Opcodes.POP);
                    mv.visitLabel(doneLabel);
                } else {
                    // 加载value map
                    mv.visitVarInsn(Opcodes.ALOAD, VALUE_MAP_SLOT_INDEX);
                    // 字段名称放入栈顶
                    mv.visitLdcInsn(fieldName);
                    invokeMapGetter(mv);
                    Label endlabel = new Label();
                    mv.visitInsn(Opcodes.DUP);
                    mv.visitTypeInsn(Opcodes.INSTANCEOF, CastUtils.classNameToDescription(value.getType()));
                    mv.visitJumpInsn(Opcodes.IFEQ, endlabel);
                    mv.visitVarInsn(Opcodes.ALOAD, BEAN_SLOT_INDEX);
                    mv.visitTypeInsn(Opcodes.CHECKCAST, classDescriptor);
                    mv.visitInsn(Opcodes.SWAP);
                    mv.visitTypeInsn(Opcodes.CHECKCAST, CastUtils.classNameToDescription(value.getType()));
                    invokeSetter(mv, classDescriptor, value);
                    Label doneLabel = new Label();
                    mv.visitJumpInsn(Opcodes.GOTO, doneLabel);
                    mv.visitLabel(endlabel);
                    mv.visitInsn(Opcodes.POP);
                    mv.visitLabel(doneLabel);
                }

            });
            mv.visitInsn(Opcodes.RETURN);
            return new ByteCodeAppender.Size(6, 10);
        };
    }

    private void loadDeepSeek(MethodVisitor mv, boolean deepSeek) {
        if (deepSeek) {
            mv.visitInsn(Opcodes.ICONST_1);
        } else {
            mv.visitInsn(Opcodes.ICONST_0);
        }
    }

    private void loadConverter(MethodVisitor mv, ResolvableConverter resolvableConverter) {
        mv.visitFieldInsn(Opcodes.GETSTATIC,
                CastUtils.classNameToDescription(resolvableConverter.getClass()),
                "instance",                       // 字段名
                Type.getDescriptor(resolvableConverter.getClass())             // 字段描述符
        );
    }

    private void storeConverter(MethodVisitor mv, ResolvableConverter resolvableConverter) {
        mv.visitVarInsn(Opcodes.ASTORE, CONVERTER_SLOT_INDEX);
    }

    private void invokeGetValueMethod(MethodVisitor mv, String owner) {
        mv.visitMethodInsn(Opcodes.INVOKESPECIAL, owner, "getValue",
                "(Ljava/lang/String;Ljava/util/Map;Z)Ljava/lang/Object;",
                false                             // 不是接口方法
        );
    }

    private void loadCurrentInstance(MethodVisitor mv) {
        mv.visitVarInsn(Opcodes.ALOAD, 0);
    }

    private void loadStr(MethodVisitor mv, String value) {
        mv.visitLdcInsn(value);
    }

    private void loadBeanMap(MethodVisitor mv) {
        mv.visitVarInsn(Opcodes.ALOAD, 1);
    }

    @Override
    public InstrumentedType prepare(InstrumentedType instrumentedType) {
        return instrumentedType;
    }

    /**
     * 调用set方法
     * @param mv MethodVisitor
     */
    private void invokeSetter(MethodVisitor mv, String classDescription, BeanField field) {
        mv.visitMethodInsn(Opcodes.INVOKEVIRTUAL,
                classDescription,
                field.getWriteMethod().getName(),
                Type.getMethodDescriptor(field.getWriteMethod()),
                false
        );
    }

    private void invokeMapGetter(MethodVisitor mv) {
        mv.visitMethodInsn(Opcodes.INVOKEVIRTUAL,
                CastUtils.classNameToDescription(LinkedHashMap.class),
                "get",
                "(Ljava/lang/Object;)Ljava/lang/Object;",
                false
        );
    }

    private void createLinkedHashMap(MethodVisitor mv) {
        mv.visitTypeInsn(Opcodes.NEW, "java/util/LinkedHashMap");
        mv.visitInsn(Opcodes.DUP);
        mv.visitMethodInsn(Opcodes.INVOKESPECIAL, "java/util/LinkedHashMap", "<init>", "()V", false);
    }
}
