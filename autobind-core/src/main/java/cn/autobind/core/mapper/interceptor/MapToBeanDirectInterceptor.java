package cn.autobind.core.mapper.interceptor;

import cn.autobind.core.bean.BeanClass;
import cn.autobind.core.bean.BeanField;
import cn.autobind.core.converter.ResolvableConverters;
import cn.autobind.core.type.Types;
import cn.autobind.core.utils.CastUtils;
import cn.autobind.core.utils.ClassUtils;
import net.bytebuddy.dynamic.scaffold.InstrumentedType;
import net.bytebuddy.implementation.Implementation;
import net.bytebuddy.implementation.bytecode.ByteCodeAppender;
import net.bytebuddy.jar.asm.Label;
import net.bytebuddy.jar.asm.MethodVisitor;
import net.bytebuddy.jar.asm.Opcodes;
import org.objectweb.asm.Type;

import java.lang.reflect.Method;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;

/**
 * Map→Bean 直接转换字节码拦截器。
 *
 * <p>对满足直接生成前置条件的（Map 源、目标类、配置）组合，生成直线式 mapToBean 字节码：
 * 直接构造目标实例（缓存构造器语义由 getFieldPlans 计划外置）→ map.get(valueKey) 读取 →
 * 缓存的字段计划中转换器转换 → 类型匹配检查 → setter 写入，
 * 绕过 BeanValidator 构造、LinkedHashMap valueMap 二次传递、循环内逐字段校验器登记
 * 与每次调用的反射实例化开销。</p>
 *
 * <p>前置条件门控由 BeanMappers#canGenerateDirectMapToBean 负责（Map 源、目标为 JavaBean、
 * 无 deepSeek/校验/全局校验器、无 "." 路径字段），不满足时走原有
 * newTarget→toBean4Map→bind 路径；validator 参数非 null 或 map 为 null 时本实现运行时
 * 回退父类原实现，保证校验与空值语义不丢失；转换失败记录首个错误信息、类型不符跳过写入，
 * 行为与原路径一致。</p>
 *
 * @author houqq
 * @version 1.0.0
 */
public class MapToBeanDirectInterceptor implements Implementation {

    /**
     * 局部变量表槽位规划（mapToBean(Map source, Validator validator)）：
     * 0=this 1=map 2=validator 3=target 4=plans 5=value 6=result 7=error
     */
    private static final int MAP_SLOT = 1;
    private static final int VALIDATOR_SLOT = 2;
    private static final int TARGET_SLOT = 3;
    private static final int PLANS_SLOT = 4;
    private static final int VALUE_SLOT = 5;
    private static final int RESULT_SLOT = 6;
    private static final int ERROR_SLOT = 7;

    private static final int MAX_STACK = 6;
    private static final int MAX_LOCALS = 8;

    private static final String ABSTRACT_MAPPER_DESC = "cn/autobind/core/mapper/AbstractBeanMapper";
    private static final String FIELD_PLAN_DESC = "cn/autobind/core/mapper/AbstractBeanMapper$FieldPlan";
    private static final String CONVERTER_DESC = "cn/autobind/core/converter/ResolvableConverter";
    private static final String TYPE_INFO_DESC = "cn/autobind/core/TypeInfo";
    private static final String RESOLVE_CONFIG_DESC = "cn/autobind/core/ResolveConfig";
    private static final String RESULT_DESC = "cn/autobind/core/result/Result";
    private static final String RESULT_TYPE_DESC = "L" + RESULT_DESC + ";";
    private static final String DEFAULT_RESULT_DESC = "cn/autobind/core/result/DefaultResult";
    private static final String VALIDATOR_DESC = "cn/autobind/core/validator/Validator";

    private static final String MAP_TO_BEAN_DESC =
            "(Ljava/util/Map;L" + VALIDATOR_DESC + ";)" + RESULT_TYPE_DESC;
    private static final String CONVERT_DESC =
            "(Ljava/lang/Object;L" + TYPE_INFO_DESC + ";L" + RESOLVE_CONFIG_DESC + ";)" + RESULT_TYPE_DESC;
    private static final String CONVERTER_FIELD_DESC = "L" + CONVERTER_DESC + ";";
    private static final String TYPE_INFO_FIELD_DESC = "L" + TYPE_INFO_DESC + ";";
    private static final String RESOLVE_CONFIG_FIELD_DESC = "L" + RESOLVE_CONFIG_DESC + ";";

    private final String targetDescriptor;

    /**
     * 逐字段直线发射数据，顺序与 AbstractBeanMapper#buildFieldPlans 迭代一致
     */
    private final List<FieldEmission> fieldEmissions;

    public MapToBeanDirectInterceptor(Class<?> targetClass) {
        if (targetClass == null) {
            throw new IllegalArgumentException("targetClass must not be null");
        }
        this.targetDescriptor = CastUtils.classNameToDescription(targetClass);
        this.fieldEmissions = buildEmissions(targetClass);
    }

    private List<FieldEmission> buildEmissions(Class<?> targetClass) {
        List<FieldEmission> emissions = new ArrayList<>();
        Map<String, BeanField> fieldsMap = BeanClass.forClass(targetClass).getAllFields();
        int index = 0;
        for (Map.Entry<String, BeanField> entry : fieldsMap.entrySet()) {
            BeanField targetField = entry.getValue();
            int planIndex = index++;
            Method writeMethod = targetField.getWriteMethod();
            // 无写入方法的字段无法完成绑定；无转换器的字段原 toBean4Map 同样跳过，均不发射代码
            if (writeMethod == null
                    || ResolvableConverters.getConverter(
                    Types.getFieldType(targetField, Types.getType(targetClass))) == null) {
                continue;
            }
            emissions.add(new FieldEmission(planIndex, targetField, writeMethod));
        }
        return emissions;
    }

    @Override
    public InstrumentedType prepare(InstrumentedType instrumentedType) {
        return instrumentedType;
    }

    @Override
    public ByteCodeAppender appender(Target implementationTarget) {
        return (mv, context, instrumentedMethod) -> {
            emitMapToBean(mv);
            return new ByteCodeAppender.Size(MAX_STACK, MAX_LOCALS);
        };
    }

    private void emitMapToBean(MethodVisitor mv) {
        // validator 非 null 或 map 为 null：回退父类原实现，保留完整校验与空值语义
        Label directLabel = new Label();
        Label checkNullMapLabel = new Label();
        mv.visitVarInsn(Opcodes.ALOAD, VALIDATOR_SLOT);
        mv.visitJumpInsn(Opcodes.IFNULL, checkNullMapLabel);
        fallback(mv);
        mv.visitLabel(checkNullMapLabel);
        mv.visitVarInsn(Opcodes.ALOAD, MAP_SLOT);
        mv.visitJumpInsn(Opcodes.IFNONNULL, directLabel);
        fallback(mv);
        mv.visitLabel(directLabel);

        // 直接构造目标实例（无反射），加载字段转换计划
        mv.visitTypeInsn(Opcodes.NEW, targetDescriptor);
        mv.visitInsn(Opcodes.DUP);
        mv.visitMethodInsn(Opcodes.INVOKESPECIAL, targetDescriptor, "<init>", "()V", false);
        mv.visitVarInsn(Opcodes.ASTORE, TARGET_SLOT);
        mv.visitVarInsn(Opcodes.ALOAD, 0);
        mv.visitMethodInsn(Opcodes.INVOKEVIRTUAL, ABSTRACT_MAPPER_DESC, "getFieldPlans",
                "()[L" + FIELD_PLAN_DESC + ";", false);
        mv.visitVarInsn(Opcodes.ASTORE, PLANS_SLOT);
        mv.visitInsn(Opcodes.ACONST_NULL);
        mv.visitVarInsn(Opcodes.ASTORE, ERROR_SLOT);

        for (FieldEmission emission : fieldEmissions) {
            emitField(mv, emission);
        }

        // 尾声：按是否捕获到首个字段错误组装 Result（与 BeanValidator.validate 语义一致：
        // 原路径收集全部错误但只返回首个）
        Label successLabel = new Label();
        mv.visitVarInsn(Opcodes.ALOAD, ERROR_SLOT);
        mv.visitJumpInsn(Opcodes.IFNULL, successLabel);
        mv.visitVarInsn(Opcodes.ALOAD, TARGET_SLOT);
        mv.visitVarInsn(Opcodes.ALOAD, ERROR_SLOT);
        mv.visitMethodInsn(Opcodes.INVOKESTATIC, DEFAULT_RESULT_DESC, "errorResult",
                "(Ljava/lang/Object;Ljava/lang/String;)" + RESULT_TYPE_DESC, false);
        mv.visitInsn(Opcodes.ARETURN);
        mv.visitLabel(successLabel);
        mv.visitVarInsn(Opcodes.ALOAD, TARGET_SLOT);
        mv.visitMethodInsn(Opcodes.INVOKESTATIC, DEFAULT_RESULT_DESC, "successResult",
                "(Ljava/lang/Object;)" + RESULT_TYPE_DESC, false);
        mv.visitInsn(Opcodes.ARETURN);
    }

    private void fallback(MethodVisitor mv) {
        mv.visitVarInsn(Opcodes.ALOAD, 0);
        mv.visitVarInsn(Opcodes.ALOAD, MAP_SLOT);
        mv.visitVarInsn(Opcodes.ALOAD, VALIDATOR_SLOT);
        mv.visitMethodInsn(Opcodes.INVOKESPECIAL, ABSTRACT_MAPPER_DESC, "mapToBean", MAP_TO_BEAN_DESC, false);
        mv.visitInsn(Opcodes.ARETURN);
    }

    private void emitField(MethodVisitor mv, FieldEmission emission) {
        // 读取源值：map.get(valueKey)（门控已排除 deepSeek 与 "." 路径字段）
        mv.visitVarInsn(Opcodes.ALOAD, MAP_SLOT);
        mv.visitLdcInsn(emission.valueKey);
        mv.visitMethodInsn(Opcodes.INVOKEINTERFACE, "java/util/Map",
                "get", "(Ljava/lang/Object;)Ljava/lang/Object;", true);
        mv.visitVarInsn(Opcodes.ASTORE, VALUE_SLOT);

        // 转换：converter/fieldType/fieldConfig 均来自缓存的字段计划
        Label errorLabel = new Label();
        Label writeLabel = new Label();
        loadPlanMember(mv, emission.planIndex, "converter", CONVERTER_FIELD_DESC);
        mv.visitVarInsn(Opcodes.ALOAD, VALUE_SLOT);
        loadPlanMember(mv, emission.planIndex, "fieldType", TYPE_INFO_FIELD_DESC);
        loadPlanMember(mv, emission.planIndex, "fieldConfig", RESOLVE_CONFIG_FIELD_DESC);
        mv.visitMethodInsn(Opcodes.INVOKEINTERFACE, CONVERTER_DESC, "convert", CONVERT_DESC, true);
        mv.visitVarInsn(Opcodes.ASTORE, RESULT_SLOT);

        // 捕获首个字段错误（消息格式与原校验收集一致）
        mv.visitVarInsn(Opcodes.ALOAD, RESULT_SLOT);
        mv.visitMethodInsn(Opcodes.INVOKEINTERFACE, RESULT_DESC, "success", "()Z", true);
        mv.visitJumpInsn(Opcodes.IFEQ, errorLabel);
        mv.visitJumpInsn(Opcodes.GOTO, writeLabel);
        mv.visitLabel(errorLabel);
        mv.visitVarInsn(Opcodes.ALOAD, ERROR_SLOT);
        mv.visitJumpInsn(Opcodes.IFNONNULL, writeLabel);
        mv.visitVarInsn(Opcodes.ALOAD, RESULT_SLOT);
        mv.visitMethodInsn(Opcodes.INVOKEINTERFACE, RESULT_DESC, "resultMsg", "()Ljava/lang/String;", true);
        mv.visitLdcInsn(emission.valueKey);
        mv.visitMethodInsn(Opcodes.INVOKESTATIC, ABSTRACT_MAPPER_DESC, "buildFieldErrorMsg",
                "(Ljava/lang/String;Ljava/lang/String;)Ljava/lang/String;", false);
        mv.visitVarInsn(Opcodes.ASTORE, ERROR_SLOT);
        mv.visitLabel(writeLabel);

        // 写入目标字段：类型匹配才 setter，基本类型自动拆箱，不匹配跳过（与原 bind 语义一致）
        mv.visitVarInsn(Opcodes.ALOAD, RESULT_SLOT);
        mv.visitMethodInsn(Opcodes.INVOKEINTERFACE, RESULT_DESC, "instance", "()Ljava/lang/Object;", true);
        mv.visitVarInsn(Opcodes.ASTORE, VALUE_SLOT);
        Class<?> fieldType = emission.fieldType;
        boolean primitive = fieldType.isPrimitive();
        String typeDesc = primitive
                ? CastUtils.classNameToDescription(ClassUtils.wrapperOf(fieldType))
                : CastUtils.classNameToDescription(fieldType);
        Label skipLabel = new Label();
        Label doneLabel = new Label();
        mv.visitVarInsn(Opcodes.ALOAD, VALUE_SLOT);
        mv.visitInsn(Opcodes.DUP);
        mv.visitTypeInsn(Opcodes.INSTANCEOF, typeDesc);
        mv.visitJumpInsn(Opcodes.IFEQ, skipLabel);
        mv.visitVarInsn(Opcodes.ALOAD, TARGET_SLOT);
        mv.visitInsn(Opcodes.SWAP);
        mv.visitTypeInsn(Opcodes.CHECKCAST, typeDesc);
        if (primitive) {
            mv.visitMethodInsn(Opcodes.INVOKEVIRTUAL, typeDesc,
                    ClassUtils.valueOfMethodName(fieldType),
                    "()" + Type.getDescriptor(fieldType), false);
        }
        mv.visitMethodInsn(Opcodes.INVOKEVIRTUAL, targetDescriptor,
                emission.writeMethod.getName(), Type.getMethodDescriptor(emission.writeMethod), false);
        mv.visitJumpInsn(Opcodes.GOTO, doneLabel);
        mv.visitLabel(skipLabel);
        mv.visitInsn(Opcodes.POP);
        mv.visitLabel(doneLabel);
    }

    private void loadPlanMember(MethodVisitor mv, int planIndex, String fieldName, String fieldDesc) {
        mv.visitVarInsn(Opcodes.ALOAD, PLANS_SLOT);
        mv.visitLdcInsn(Integer.valueOf(planIndex));
        mv.visitInsn(Opcodes.AALOAD);
        mv.visitFieldInsn(Opcodes.GETFIELD, FIELD_PLAN_DESC, fieldName, fieldDesc);
    }

    /**
     * 单字段发射数据（生成期解析，运行期只读）
     */
    private static final class FieldEmission {

        private final int planIndex;

        private final String valueKey;

        private final Method writeMethod;

        private final Class<?> fieldType;

        private FieldEmission(int planIndex, BeanField targetField, Method writeMethod) {
            this.planIndex = planIndex;
            this.valueKey = targetField.getFieldName();
            this.writeMethod = writeMethod;
            this.fieldType = targetField.getType();
        }
    }
}
