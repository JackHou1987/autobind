package cn.autobind.core.mapper.interceptor;

import cn.autobind.core.bean.BeanClass;
import cn.autobind.core.bean.BeanField;
import cn.autobind.core.utils.CastUtils;
import net.bytebuddy.dynamic.scaffold.InstrumentedType;
import net.bytebuddy.implementation.Implementation;
import net.bytebuddy.implementation.bytecode.ByteCodeAppender;
import net.bytebuddy.jar.asm.Label;
import net.bytebuddy.jar.asm.MethodVisitor;
import net.bytebuddy.jar.asm.Opcodes;
import org.apache.commons.collections4.MapUtils;
import org.springframework.asm.Type;

import java.util.*;


/**
 * BeanToMapInterceptor
 *
 * @author jackhou1987
 * @version 1.0
 * @date 1/8/2026 上午9:43
 */
public class BeanToMapInterceptor implements Implementation {

    private final Class<?> sourceClass;

    /**
     * 结果map在局部变量表的位置
     */
    private final int RESULT_MAP_SOLT_INDEX = 3;

    /**
     * bean对象在局部变量表的位置
     */
    private final int BEAN_SLOT_INDEX = 2;

    private final BeanClass beanClass;

    private static final ThreadLocal<Map<Class<?>, BeanClass>> VISITED = ThreadLocal.withInitial(IdentityHashMap::new);

    private final String sourceClassDesriptor;

    public BeanToMapInterceptor(Class<?> sourceClass) {
        this.sourceClass = sourceClass;
        this.beanClass = BeanClass.forClass(sourceClass);
        sourceClassDesriptor = CastUtils.classNameToDescription(sourceClass);
    }

    @Override
    public ByteCodeAppender appender(Target implementationTarget) {

        return (mv, implementationContext, instrumentedMethod) -> {
            mv.visitVarInsn(Opcodes.ALOAD, 1);
            Label notNullLabel = new Label();
            mv.visitJumpInsn(Opcodes.IFNONNULL, notNullLabel);
            // 创建空map返回
            createEmptyMap(mv);
            // 返回
            mv.visitInsn(Opcodes.ARETURN);
            // 非null标签
            mv.visitLabel(notNullLabel);
            mv.visitFrame(Opcodes.F_SAME, 0, null, 0, null);
            // 加载source
            mv.visitVarInsn(Opcodes.ALOAD, 1);
            mv.visitTypeInsn(Opcodes.CHECKCAST, sourceClassDesriptor);
            // source存储到局部变量表
            mv.visitVarInsn(Opcodes.ASTORE, BEAN_SLOT_INDEX);
            createHashMap(mv);
            // 存储resultmap至局部变量表
            mv.visitVarInsn(Opcodes.ASTORE, RESULT_MAP_SOLT_INDEX);
            List<Object> locals = new ArrayList<>();
            String descriptor = implementationTarget.getInstrumentedType().getInternalName();
            locals.add(descriptor);
            locals.add(CastUtils.classNameToDescription(Object.class));
            locals.add(sourceClassDesriptor);
            locals.add(CastUtils.classNameToDescription(HashMap.class));
            beanFieldToMap(mv, beanClass, sourceClassDesriptor, BEAN_SLOT_INDEX, RESULT_MAP_SOLT_INDEX, locals, new ArrayList<>());
            mv.visitVarInsn(Opcodes.ALOAD, RESULT_MAP_SOLT_INDEX);
            mv.visitInsn(Opcodes.ARETURN);
            int maxLocals = 5;
            int maxDepth = calculateMaxDepth(beanClass);
            maxLocals += maxDepth * 2;  // 每个嵌套层级需要 2 个额外槽位
            mv.visitMaxs(6, Math.max(maxLocals, 16));
            return new ByteCodeAppender.Size(6, maxLocals);
        };
    }

    /**
     * bean对象转为map
     * @param mv MethodVisitor
     * @param beanClass bean对象class
     * @param parentBeanSlot bean对象在局部变量表索引
     * @param parentMapSlot 结果map在局部变量表索引
     */
    private void beanFieldToMap(MethodVisitor mv, BeanClass beanClass, String beanDescriptor, int parentBeanSlot,
                                int parentMapSlot, List<Object> parentLocals, List<Object> parentStacks) {
        if (VISITED.get().containsKey(beanClass.getActualClass())) {
            return;
        } else {
            VISITED.get().put(beanClass.getActualClass(), beanClass);
        }
        Map<String, BeanField> beanFieldMap = beanClass.getAllFields();
        // 对象无字段，跳过
        if (MapUtils.isEmpty(beanFieldMap)) {
            return;
        }
        // 动态槽位分配
        int childBeanSlot = parentMapSlot + 1;
        int childMapSlot = childBeanSlot + 1;
        List<Object> childLocals = new ArrayList<>(parentLocals);
        List<Object> childStacks = new ArrayList<>(parentStacks);
        Set<Map.Entry<String, BeanField>> entrys = beanFieldMap.entrySet();
        for (Map.Entry<String, BeanField> entry : entrys) {
            BeanField beanField = entry.getValue();
            // 字段为bean类型
            if (beanField.beanType()) {
                // 初始化child bean槽位
                mv.visitInsn(Opcodes.ACONST_NULL);
                mv.visitVarInsn(Opcodes.ASTORE, childBeanSlot);
                // 创建child map
                createHashMap(mv);
                // 将child map放入局部变量表nextMapSlot的位置
                mv.visitVarInsn(Opcodes.ASTORE, childMapSlot);
                childLocals.add(CastUtils.classNameToDescription(beanField.getType()));
                childLocals.add(CastUtils.classNameToDescription(HashMap.class));
                // 加载parent bean
                loadBean(mv, parentBeanSlot);
                Label nullLabel = new Label();
                // null分支栈数组
                List<Object> nullableChildStacks = new ArrayList<>(childStacks);
                // 非null分支栈数组
                List<Object> nonNullableChildStacks = new ArrayList<>(parentStacks);
                // null分支局部变量表数组
                List<Object> childNullableLocals = new ArrayList<>(childLocals);
                // 非null分支局部变量表数组
                List<Object> childNonNullableLocals = new ArrayList<>(childLocals);
                mv.visitJumpInsn(Opcodes.IFNULL, nullLabel);
                // 将resultmap放入栈顶
                mv.visitVarInsn(Opcodes.ALOAD, parentMapSlot);
                childStacks.add(CastUtils.classNameToDescription(HashMap.class));
                // 字段名称放入栈顶
                mv.visitLdcInsn(beanField.getFieldName());
                childStacks.add(CastUtils.classNameToDescription(String.class));
                // 加载child map，此时栈顶到栈底 parent map -> bean field name -> child map
                mv.visitVarInsn(Opcodes.ALOAD, childMapSlot);
                invokeHashMapPut(mv);
                // 弹出map旧值
                mv.visitInsn(Opcodes.POP);
                // 加载parent bean
                loadBean(mv, parentBeanSlot);
                invokeGetter(mv, beanDescriptor, beanField);
                // 将bean value放入nextBeanSlot
                mv.visitVarInsn(Opcodes.ASTORE, childBeanSlot);
                // 递归执行map转换
                beanFieldToMap(mv, BeanClass.forClass(beanField.getType()), CastUtils.classNameToDescription(beanField.getType()),
                        childBeanSlot, childMapSlot, childNonNullableLocals, parentStacks);
                Label endLabel = new Label();
                mv.visitJumpInsn(Opcodes.GOTO, endLabel);
                // parent bean 为null
                mv.visitLabel(nullLabel);
                // 完整栈帧
                mv.visitFrame(Opcodes.F_FULL, childNullableLocals.size(),
                        childNullableLocals.toArray(),
                        nullableChildStacks.size(),
                        nullableChildStacks.toArray()
                );
                // 将resultmap放入栈顶
                mv.visitVarInsn(Opcodes.ALOAD, parentMapSlot);
                // 字段名称放入栈顶
                mv.visitLdcInsn(beanField.getFieldName());
                // 加载child map
                mv.visitVarInsn(Opcodes.ALOAD, childMapSlot);
                invokeHashMapPut(mv);
                // 弹出旧值
                mv.visitInsn(Opcodes.POP);
                mv.visitLabel(endLabel);
                mv.visitFrame(Opcodes.F_FULL, childNonNullableLocals.size(),
                        childNonNullableLocals.toArray(),
                        nonNullableChildStacks.size(),
                        nonNullableChildStacks.toArray()
                );
            } else {
                Class<?> returnType = beanField.getReadMethod().getReturnType();
                // 加载result map
                mv.visitVarInsn(Opcodes.ALOAD, parentMapSlot);
                // 加载字段名
                mv.visitLdcInsn(beanField.getFieldName());
                // 加载bean到栈顶
                loadBean(mv, parentBeanSlot);
                // 调用get方法，返回值会放到栈顶，此时栈顶到栈底 value -> key -> map
                invokeGetter(mv, beanDescriptor, beanField);
                if (returnType.isPrimitive()) {
                    // 处理基本类型
                    processPrimitiveType(mv, returnType);
                    // 此时栈顶到栈底顺序 value -> fieldName -> result map
                    invokeHashMapPut(mv);
                    // 旧值出栈
                    mv.visitInsn(Opcodes.POP);
                } else {
                    invokeHashMapPut(mv);
                    // 旧值出栈
                    mv.visitInsn(Opcodes.POP);
                }
            }
        }
    }

    @Override
    public InstrumentedType prepare(InstrumentedType instrumentedType) {
        return instrumentedType;
    }

    /**
     * 调用get方法
     * @param mv MethodVisitor
     */
    private void invokeGetter(MethodVisitor mv, String classDescription, BeanField field) {
        mv.visitMethodInsn(Opcodes.INVOKEVIRTUAL,
                classDescription,
                field.getReadMethod().getName(),
                Type.getMethodDescriptor(field.getReadMethod()),
                false
        );
    }

    private void loadBean(MethodVisitor mv, int beanSlotIndex) {
        // 加载bean对象到栈顶
        mv.visitVarInsn(Opcodes.ALOAD, beanSlotIndex);
    }

    private void createHashMap(MethodVisitor mv) {
        mv.visitTypeInsn(Opcodes.NEW, "java/util/HashMap");
        mv.visitInsn(Opcodes.DUP);
        // 此时栈顶到栈底 map -> fieldname -> result map
        mv.visitMethodInsn(Opcodes.INVOKESPECIAL, "java/util/HashMap", "<init>", "()V", false);
    }

    private void createEmptyMap(MethodVisitor mv) {
        mv.visitMethodInsn(
                Opcodes.INVOKESTATIC,
                "java/util/Collections",
                "emptyMap",
                "()Ljava/util/Map;",
                false
        );
    }

    /**
     * 处理基本类型返回值
     */
    private void processPrimitiveType(MethodVisitor mv, Class<?> returnType) {
        // 装箱
        if (returnType == int.class) {
            mv.visitMethodInsn(
                    Opcodes.INVOKESTATIC,
                    "java/lang/Integer",
                    "valueOf",
                    "(I)Ljava/lang/Integer;",
                    false
            );
        } else if (returnType == long.class) {
            mv.visitMethodInsn(
                    Opcodes.INVOKESTATIC,
                    "java/lang/Long",
                    "valueOf",
                    "(J)Ljava/lang/Long;",
                    false
            );
        } else if (returnType == double.class) {
            mv.visitMethodInsn(
                    Opcodes.INVOKESTATIC,
                    "java/lang/Double",
                    "valueOf",
                    "(D)Ljava/lang/Double;",
                    false
            );
        } else if (returnType == float.class) {
            mv.visitMethodInsn(
                    Opcodes.INVOKESTATIC,
                    "java/lang/Float",
                    "valueOf",
                    "(F)Ljava/lang/Float;",
                    false
            );
        } else if (returnType == boolean.class) {
            mv.visitMethodInsn(
                    Opcodes.INVOKESTATIC,
                    "java/lang/Boolean",
                    "valueOf",
                    "(Z)Ljava/lang/Boolean;",
                    false
            );
        } else if (returnType == char.class) {
            mv.visitMethodInsn(
                    Opcodes.INVOKESTATIC,
                    "java/lang/Character",
                    "valueOf",
                    "(C)Ljava/lang/Character;",
                    false
            );
        } else if (returnType == byte.class) {
            mv.visitMethodInsn(
                    Opcodes.INVOKESTATIC,
                    "java/lang/Byte",
                    "valueOf",
                    "(B)Ljava/lang/Byte;",
                    false
            );
        } else if (returnType == short.class) {
            mv.visitMethodInsn(
                    Opcodes.INVOKESTATIC,
                    "java/lang/Short",
                    "valueOf",
                    "(S)Ljava/lang/Short;",
                    false
            );
        }
    }

    /**
     * 调用put方法
     * @param mv MethodVisitor
     */
    private void invokeHashMapPut(MethodVisitor mv) {
        mv.visitMethodInsn(Opcodes.INVOKEVIRTUAL, "java/util/HashMap",
                "put", "(Ljava/lang/Object;Ljava/lang/Object;)Ljava/lang/Object;", false);
    }

    private int calculateMaxDepth(BeanClass beanClass) {
        int maxDepth = 0;
        for (BeanField field : beanClass.getAllFields().values()) {
            if (field.beanType()) {
                int depth = calculateMaxDepth(BeanClass.forClass(field.getType())) + 1;
                maxDepth = Math.max(maxDepth, depth);
            }
        }
        return maxDepth;
    }
}
