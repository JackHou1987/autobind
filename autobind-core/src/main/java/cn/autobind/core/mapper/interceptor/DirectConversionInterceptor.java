package cn.autobind.core.mapper.interceptor;

import cn.autobind.core.AutoBindField;
import cn.autobind.core.TypeInfo;
import cn.autobind.core.bean.BeanClass;
import cn.autobind.core.bean.BeanField;
import cn.autobind.core.converter.ResolvableConverter;
import cn.autobind.core.converter.ResolvableConverters;
import cn.autobind.core.type.Types;
import cn.autobind.core.utils.CastUtils;
import cn.autobind.core.utils.ClassUtils;
import cn.autobind.core.utils.Constants;
import cn.autobind.core.utils.StringUtils;
import net.bytebuddy.dynamic.scaffold.InstrumentedType;
import net.bytebuddy.implementation.Implementation;
import net.bytebuddy.implementation.bytecode.ByteCodeAppender;
import net.bytebuddy.jar.asm.Label;
import net.bytebuddy.jar.asm.MethodVisitor;
import net.bytebuddy.jar.asm.Opcodes;
import org.objectweb.asm.Type;

import java.lang.reflect.Method;
import java.math.RoundingMode;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * Bean→Bean 直接转换字节码拦截器。
 *
 * <p>对满足直接生成前置条件的（源类、目标类、配置）组合，生成直线式 beanToBean 字节码：
 * 直接构造目标实例（无反射）→ 源字段 getter 读取 → 缓存的字段计划中转换器转换 → setter 写入，
 * 绕过中间 Map 构建、valueMap 二次传递、每次调用的反射实例化与校验器构造开销。</p>
 *
 * <p>前置条件门控由 BeanMappers#canGenerateDirectMapper 负责，不满足时走原有
 * beanToMap→toBean4Map→bind 路径；validator 参数非 null 时本实现运行时回退父类原实现，
 * 保证校验语义不丢失；字段类型不匹配或转换失败的行为与原路径一致
 * （失败记录首个错误信息、类型不符跳过写入、无转换器字段跳过）。</p>
 *
 * @author houqq
 * @version 1.0.0
 */
public class DirectConversionInterceptor implements Implementation {

    /**
     * 局部变量表槽位规划（beanToBean(Object source, Validator validator）：
     * 0=this 1=source 2=validator 3=src 4=target 5=plans 6=value 7=result 8=error
     */
    private static final int SRC_SLOT = 3;
    private static final int TARGET_SLOT = 4;
    private static final int PLANS_SLOT = 5;
    private static final int VALUE_SLOT = 6;
    private static final int RESULT_SLOT = 7;
    private static final int ERROR_SLOT = 8;

    private static final int MAX_STACK = 6;
    private static final int MAX_LOCALS = 9;

    private static final String ABSTRACT_MAPPER_DESC = "cn/autobind/core/mapper/AbstractBeanMapper";
    private static final String FIELD_PLAN_DESC = "cn/autobind/core/mapper/AbstractBeanMapper$FieldPlan";
    private static final String CONVERTER_DESC = "cn/autobind/core/converter/ResolvableConverter";
    private static final String TYPE_INFO_DESC = "cn/autobind/core/TypeInfo";
    private static final String RESOLVE_CONFIG_DESC = "cn/autobind/core/ResolveConfig";
    private static final String RESULT_DESC = "cn/autobind/core/result/Result";
    private static final String RESULT_TYPE_DESC = "L" + RESULT_DESC + ";";
    private static final String DEFAULT_RESULT_DESC = "cn/autobind/core/result/DefaultResult";
    private static final String VALIDATOR_DESC = "cn/autobind/core/validator/Validator";

    private static final String BEAN_TO_BEAN_DESC = "(Ljava/lang/Object;L" + VALIDATOR_DESC + ";)" + RESULT_TYPE_DESC;
    private static final String CONVERT_DESC = "(Ljava/lang/Object;L" + TYPE_INFO_DESC + ";L" + RESOLVE_CONFIG_DESC + ";)" + RESULT_TYPE_DESC;
    private static final String CONVERTER_FIELD_DESC = "L" + CONVERTER_DESC + ";";
    private static final String TYPE_INFO_FIELD_DESC = "L" + TYPE_INFO_DESC + ";";
    private static final String RESOLVE_CONFIG_FIELD_DESC = "L" + RESOLVE_CONFIG_DESC + ";";

    private final String sourceDescriptor;
    private final String targetDescriptor;

    /**
     * source 显示名 → 读方法：目标字段按 valueKey 定位源字段
     */
    private final Map<String, Method> getterByValueKey;

    /**
     * 逐字段直线发射数据，顺序与 AbstractBeanMapper#buildFieldPlans 迭代一致
     */
    private final List<FieldEmission> fieldEmissions;

    public DirectConversionInterceptor(Class<?> sourceClass, TypeInfo targetTypeInfo) {
        if (sourceClass == null || targetTypeInfo == null) {
            throw new IllegalArgumentException("sourceClass and targetTypeInfo must not be null");
        }
        Class<?> targetClass = targetTypeInfo.resolveOrObject();
        this.sourceDescriptor = CastUtils.classNameToDescription(sourceClass);
        this.targetDescriptor = CastUtils.classNameToDescription(targetClass);
        this.getterByValueKey = buildGetterMap(sourceClass);
        this.fieldEmissions = buildEmissions(targetClass, targetTypeInfo, sourceClass);
    }

    private Map<String, Method> buildGetterMap(Class<?> sourceClass) {
        Map<String, Method> getterMap = new LinkedHashMap<>();
        for (BeanField beanField : BeanClass.forClass(sourceClass).getAllFields().values()) {
            getterMap.put(beanField.getFieldName(), beanField.getReadMethod());
        }
        return getterMap;
    }

    private List<FieldEmission> buildEmissions(Class<?> targetClass, TypeInfo targetTypeInfo, Class<?> sourceClass) {
        List<FieldEmission> emissions = new ArrayList<>();
        Map<String, BeanField> fieldsMap = BeanClass.forClass(targetClass).getAllFields();
        // source 字段按显示名索引，供目标字段按 valueKey 匹配（渲染信息从 source 注解读取）
        Map<String, BeanField> sourceFieldByName = new LinkedHashMap<>();
        for (BeanField beanField : BeanClass.forClass(sourceClass).getAllFields().values()) {
            sourceFieldByName.put(beanField.getFieldName(), beanField);
        }
        int index = 0;
        for (Map.Entry<String, BeanField> entry : fieldsMap.entrySet()) {
            BeanField targetField = entry.getValue();
            int planIndex = index++;
            // 无可用转换器的字段：原 toBean4Map 跳过该字段，直接路径同样不发射代码
            if (ResolvableConverters.getConverter(Types.getFieldType(targetField, targetTypeInfo)) == null) {
                continue;
            }
            BeanField sourceField = sourceFieldByName.get(targetField.getFieldName());
            emissions.add(new FieldEmission(planIndex, targetField, sourceField, getterByValueKey));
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
            emitBeanToBean(mv);
            return new ByteCodeAppender.Size(MAX_STACK, MAX_LOCALS);
        };
    }

    private void emitBeanToBean(MethodVisitor mv) {
        // validator 参数非 null：回退父类原实现，保留完整校验语义
        Label directLabel = new Label();
        mv.visitVarInsn(Opcodes.ALOAD, 2);
        mv.visitJumpInsn(Opcodes.IFNULL, directLabel);
        mv.visitVarInsn(Opcodes.ALOAD, 0);
        mv.visitVarInsn(Opcodes.ALOAD, 1);
        mv.visitVarInsn(Opcodes.ALOAD, 2);
        mv.visitMethodInsn(Opcodes.INVOKESPECIAL, ABSTRACT_MAPPER_DESC, "beanToBean", BEAN_TO_BEAN_DESC, false);
        mv.visitInsn(Opcodes.ARETURN);
        mv.visitLabel(directLabel);

        // 直接构造目标实例（无反射），源对象转型缓存，加载字段转换计划
        mv.visitTypeInsn(Opcodes.NEW, targetDescriptor);
        mv.visitInsn(Opcodes.DUP);
        mv.visitMethodInsn(Opcodes.INVOKESPECIAL, targetDescriptor, "<init>", "()V", false);
        mv.visitVarInsn(Opcodes.ASTORE, TARGET_SLOT);
        mv.visitVarInsn(Opcodes.ALOAD, 1);
        mv.visitTypeInsn(Opcodes.CHECKCAST, sourceDescriptor);
        mv.visitVarInsn(Opcodes.ASTORE, SRC_SLOT);
        mv.visitVarInsn(Opcodes.ALOAD, 0);
        mv.visitMethodInsn(Opcodes.INVOKEVIRTUAL, ABSTRACT_MAPPER_DESC, "getFieldPlans",
                "()[L" + FIELD_PLAN_DESC + ";", false);
        mv.visitVarInsn(Opcodes.ASTORE, PLANS_SLOT);
        mv.visitInsn(Opcodes.ACONST_NULL);
        mv.visitVarInsn(Opcodes.ASTORE, ERROR_SLOT);

        for (FieldEmission emission : fieldEmissions) {
            emitField(mv, emission);
        }

        // 尾声：按是否捕获到首个字段错误组装 Result
        Label successLabel = new Label();
        mv.visitVarInsn(Opcodes.ALOAD, ERROR_SLOT);
        mv.visitJumpInsn(Opcodes.IFNULL, successLabel);
        mv.visitVarInsn(Opcodes.ALOAD, TARGET_SLOT);
        mv.visitVarInsn(Opcodes.ALOAD, ERROR_SLOT);
        // errorResult/successResult 的声明返回类型均为 Result（非 DefaultResult），描述符必须用 Result
        mv.visitMethodInsn(Opcodes.INVOKESTATIC, DEFAULT_RESULT_DESC, "errorResult",
                "(Ljava/lang/Object;Ljava/lang/String;)" + RESULT_TYPE_DESC, false);
        mv.visitInsn(Opcodes.ARETURN);
        mv.visitLabel(successLabel);
        mv.visitVarInsn(Opcodes.ALOAD, TARGET_SLOT);
        mv.visitMethodInsn(Opcodes.INVOKESTATIC, DEFAULT_RESULT_DESC, "successResult",
                "(Ljava/lang/Object;)" + RESULT_TYPE_DESC, false);
        mv.visitInsn(Opcodes.ARETURN);
    }

    private void emitField(MethodVisitor mv, FieldEmission emission) {
        // 读取源值：getter 调用（基本类型返回自动装箱）；source 无匹配字段时为 null
        Method readMethod = emission.readMethod;
        if (readMethod != null) {
            mv.visitVarInsn(Opcodes.ALOAD, SRC_SLOT);
            mv.visitMethodInsn(Opcodes.INVOKEVIRTUAL, sourceDescriptor,
                    readMethod.getName(), Type.getMethodDescriptor(readMethod), false);
            if (emission.readReturnType.isPrimitive()) {
                boxPrimitive(mv, emission.readReturnType);
            }
        } else {
            mv.visitInsn(Opcodes.ACONST_NULL);
        }
        mv.visitVarInsn(Opcodes.ASTORE, VALUE_SLOT);

        // source 侧格式化渲染（与 renderSourceFieldAnnotations 规则一致）：
        // DATE_FORMAT: 非默认 dateFormat + Date 值 → formatDate；SCALE: scale>0 + Number → setNumberScale；
        // DECIMAL_FORMAT: decimalFormat + Number → decimalFormat
        if (emission.renderKind != RenderKind.NONE) {
            Label renderDoneLabel = new Label();
            // null 检查：值为 null 时跳过渲染
            mv.visitVarInsn(Opcodes.ALOAD, VALUE_SLOT);
            mv.visitJumpInsn(Opcodes.IFNULL, renderDoneLabel);
            if (emission.renderKind == RenderKind.DATE_FORMAT) {
                // Date 类型检查 + formatDate
                mv.visitVarInsn(Opcodes.ALOAD, VALUE_SLOT);
                mv.visitTypeInsn(Opcodes.INSTANCEOF, "java/util/Date");
                mv.visitJumpInsn(Opcodes.IFEQ, renderDoneLabel);
                mv.visitVarInsn(Opcodes.ALOAD, VALUE_SLOT);
                mv.visitLdcInsn(emission.renderPattern);
                mv.visitMethodInsn(Opcodes.INVOKESTATIC, "cn/autobind/core/utils/CastUtils", "formatDate",
                        "(Ljava/lang/Object;Ljava/lang/String;)Ljava/lang/Object;", false);
                mv.visitVarInsn(Opcodes.ASTORE, VALUE_SLOT);
            } else if (emission.renderKind == RenderKind.SCALE) {
                // Number 类型检查 + setNumberScale
                mv.visitVarInsn(Opcodes.ALOAD, VALUE_SLOT);
                mv.visitTypeInsn(Opcodes.INSTANCEOF, "java/lang/Number");
                mv.visitJumpInsn(Opcodes.IFEQ, renderDoneLabel);
                mv.visitVarInsn(Opcodes.ALOAD, VALUE_SLOT);
                mv.visitLdcInsn(Integer.valueOf(emission.renderScale));
                mv.visitFieldInsn(Opcodes.GETSTATIC, "java/math/RoundingMode",
                        emission.renderRoundingMode.name(), "Ljava/math/RoundingMode;");
                mv.visitMethodInsn(Opcodes.INVOKESTATIC, "cn/autobind/core/utils/CastUtils", "setNumberScale",
                        "(Ljava/lang/Object;ILjava/math/RoundingMode;)Ljava/lang/Object;", false);
                mv.visitVarInsn(Opcodes.ASTORE, VALUE_SLOT);
            } else {
                // DECIMAL_FORMAT: Number 类型检查 + decimalFormat
                mv.visitVarInsn(Opcodes.ALOAD, VALUE_SLOT);
                mv.visitTypeInsn(Opcodes.INSTANCEOF, "java/lang/Number");
                mv.visitJumpInsn(Opcodes.IFEQ, renderDoneLabel);
                mv.visitVarInsn(Opcodes.ALOAD, VALUE_SLOT);
                mv.visitTypeInsn(Opcodes.CHECKCAST, "java/lang/Number");
                mv.visitLdcInsn(emission.renderPattern);
                mv.visitMethodInsn(Opcodes.INVOKESTATIC, "cn/autobind/core/utils/CastUtils", "decimalFormat",
                        "(Ljava/lang/Number;Ljava/lang/String;)Ljava/lang/String;", false);
                mv.visitVarInsn(Opcodes.ASTORE, VALUE_SLOT);
            }
            mv.visitLabel(renderDoneLabel);
        }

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
     * 基本类型返回值装箱，与 BeanToMapInterceptor 的处理一致
     */
    private void boxPrimitive(MethodVisitor mv, Class<?> returnType) {
        if (returnType == int.class) {
            mv.visitMethodInsn(Opcodes.INVOKESTATIC, "java/lang/Integer", "valueOf", "(I)Ljava/lang/Integer;", false);
        } else if (returnType == long.class) {
            mv.visitMethodInsn(Opcodes.INVOKESTATIC, "java/lang/Long", "valueOf", "(J)Ljava/lang/Long;", false);
        } else if (returnType == double.class) {
            mv.visitMethodInsn(Opcodes.INVOKESTATIC, "java/lang/Double", "valueOf", "(D)Ljava/lang/Double;", false);
        } else if (returnType == float.class) {
            mv.visitMethodInsn(Opcodes.INVOKESTATIC, "java/lang/Float", "valueOf", "(F)Ljava/lang/Float;", false);
        } else if (returnType == boolean.class) {
            mv.visitMethodInsn(Opcodes.INVOKESTATIC, "java/lang/Boolean", "valueOf", "(Z)Ljava/lang/Boolean;", false);
        } else if (returnType == char.class) {
            mv.visitMethodInsn(Opcodes.INVOKESTATIC, "java/lang/Character", "valueOf", "(C)Ljava/lang/Character;", false);
        } else if (returnType == byte.class) {
            mv.visitMethodInsn(Opcodes.INVOKESTATIC, "java/lang/Byte", "valueOf", "(B)Ljava/lang/Byte;", false);
        } else if (returnType == short.class) {
            mv.visitMethodInsn(Opcodes.INVOKESTATIC, "java/lang/Short", "valueOf", "(S)Ljava/lang/Short;", false);
        }
    }

    /**
     * 单字段发射数据（生成期解析，运行期只读）
     */
    private static final class FieldEmission {

        private final int planIndex;

        private final String valueKey;

        private final Method readMethod;

        private final Class<?> readReturnType;

        private final Method writeMethod;

        private final Class<?> fieldType;

        /**
         * source 侧渲染类型：NONE（无格式化）/ DATE_FORMAT / SCALE / DECIMAL_FORMAT
         * 与 renderSourceFieldAnnotations 的渲染规则一致
         */
        private final RenderKind renderKind;

        private final String renderPattern;

        private final int renderScale;

        private final RoundingMode renderRoundingMode;

        private FieldEmission(int planIndex, BeanField targetField, BeanField sourceField,
                             Map<String, Method> getterByValueKey) {
            this.planIndex = planIndex;
            this.valueKey = targetField.getFieldName();
            this.readMethod = getterByValueKey.get(this.valueKey);
            this.readReturnType = this.readMethod != null ? this.readMethod.getReturnType() : null;
            this.writeMethod = targetField.getWriteMethod();
            this.fieldType = targetField.getType();
            // source 侧渲染信息：与 renderSourceFieldAnnotations 规则一致
            if (sourceField != null && sourceField.getFieldAnnotation() instanceof AutoBindField) {
                AutoBindField af = (AutoBindField) sourceField.getFieldAnnotation();
                String dateFormat = af.dateFormat();
                if (!Constants.DEFAULT_DATE_FORMAT.equals(dateFormat)) {
                    this.renderKind = RenderKind.DATE_FORMAT;
                    this.renderPattern = dateFormat;
                    this.renderScale = 0;
                    this.renderRoundingMode = null;
                } else if (af.scale() > 0) {
                    this.renderKind = RenderKind.SCALE;
                    this.renderPattern = null;
                    this.renderScale = af.scale();
                    this.renderRoundingMode = af.roundingMode();
                } else if (!StringUtils.isNullOrEmpty(af.decimalFormat())) {
                    this.renderKind = RenderKind.DECIMAL_FORMAT;
                    this.renderPattern = af.decimalFormat();
                    this.renderScale = 0;
                    this.renderRoundingMode = null;
                } else {
                    this.renderKind = RenderKind.NONE;
                    this.renderPattern = null;
                    this.renderScale = 0;
                    this.renderRoundingMode = null;
                }
            } else {
                this.renderKind = RenderKind.NONE;
                this.renderPattern = null;
                this.renderScale = 0;
                this.renderRoundingMode = null;
            }
        }
    }

    private enum RenderKind {
        NONE, DATE_FORMAT, SCALE, DECIMAL_FORMAT
    }
}