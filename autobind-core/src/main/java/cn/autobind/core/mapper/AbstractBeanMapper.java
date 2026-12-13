package cn.autobind.core.mapper;

import java.math.RoundingMode;
import java.util.*;
import java.util.concurrent.ConcurrentHashMap;

import cn.autobind.core.bean.BeanField;
import cn.autobind.core.config.ResolveConfigs;
import cn.autobind.core.converter.ResolvableConverter;
import cn.autobind.core.converter.ResolvableConverters;
import cn.autobind.core.bean.BeanClass;
import cn.autobind.core.exception.AutoBindException;
import cn.autobind.core.result.Result;
import cn.autobind.core.type.Types;
import cn.autobind.core.*;
import cn.autobind.core.utils.*;
import cn.autobind.core.validator.BeanValidator;
import cn.autobind.core.validator.Validator;

import cn.autobind.core.utils.StringUtils;


/**
 * @Description: TODO
 * @author houqq
 * @date: 2025年11月5日
 *
 */
public abstract class AbstractBeanMapper<T> implements BeanMapper<T> {

    protected BeanClass beanClass;

    protected T target;

    protected TypeInfo beanType;

    protected ResolveConfig config = ResolveConfigs.defaultConfig();

    /**
     * 类级缓存：source 字段是否携带格式化类注解（dateFormat/scale/decimalFormat），
     * 无注解 bean 零成本跳过渲染遍历（bean→map 热点路径每调用都会过渲染入口）
     */
    private static final Map<Class<?>, Boolean> FORMAT_ANNOTATION_CACHE = new ConcurrentHashMap<>();

    /**
     * 字段级转换计划：字段类型、合并后的配置、转换器等均为静态信息，
     * 在 mapper 生命周期内只解析一次，跨转换调用复用，避免每次转换重复做
     * 泛型解析、配置合并与转换器查找
     */
    public static final class FieldPlan {

        public final String mapKey;

        public final BeanField beanField;

        public final String valueKey;

        public final TypeInfo fieldType;

        public final ResolveConfig fieldConfig;

        public final boolean deepSeek;

        public final ResolvableConverter converter;

        private FieldPlan(String mapKey, BeanField beanField, String valueKey, TypeInfo fieldType,
                          ResolveConfig fieldConfig, boolean deepSeek, ResolvableConverter converter) {
            this.mapKey = mapKey;
            this.beanField = beanField;
            this.valueKey = valueKey;
            this.fieldType = fieldType;
            this.fieldConfig = fieldConfig;
            this.deepSeek = deepSeek;
            this.converter = converter;
        }
    }

    private static final FieldPlan[] NO_FIELD_PLANS = new FieldPlan[0];

    private volatile FieldPlan[] fieldPlans;

    private volatile ResolveConfig planConfig;

    public AbstractBeanMapper(TypeInfo beanType) {
        init(beanType);
    }

    private void init(TypeInfo beanType) {
        if (beanType == null) {
            throw new IllegalArgumentException("targetType cannot be null");
        }
        Class<?> targetClazz = beanType.resolveOrObject();
        if (!TypeUtils.isMapClass(targetClazz) && !TypeUtils.isJavaBeanClass(targetClazz)) {
            throw new IllegalStateException("targetType must be a map or a bean class");
        }
        this.beanType = beanType;
        try {
            if (TypeUtils.isJavaBeanClass(targetClazz)) {
                try {
                    this.target = CastUtils.castSafe(targetClazz.newInstance());
                } catch (Exception e) {
                    throw new RuntimeException(e);
                }
                this.beanClass = BeanClass.forClass(targetClazz);
            } else {
                this.target = CastUtils.castSafe(TypeUtils.createMap(targetClazz));
            }
        } catch (Exception e) {
            throw new AutoBindException(e);
        }
    }

    public AbstractBeanMapper() {
    }

    /**
     * source bean → 中间 map 的 mapper 实例缓存（按 sourceClass 复用）：
     * 中间 map 的（源类、Map、本 mapper 配置）组合在生命周期内恒定，
     * 缓存后热路径不再经过 getMapper 的 cacheKey 拼接与指纹计算
     */
    private volatile BeanMapper<?> sourceToMapMapper;

    private volatile Class<?> sourceToMapMapperClass;

    private Map<String, Object> getAndConvertSourceMap(Object source) {
        Class<?> sourceClass = source.getClass();
        BeanMapper<?> mapper = this.sourceToMapMapper;
        if (mapper == null || this.sourceToMapMapperClass != sourceClass) {
            mapper = BeanMappers.getMapper(sourceClass, Types.getType(Map.class), config);
            this.sourceToMapMapper = mapper;
            this.sourceToMapMapperClass = sourceClass;
        }
        BeanMapper<Object> typedMapper = CastUtils.castSafe(mapper);
        return typedMapper.beanToMap(source);
    }

    @Override
    public Result<T> beanToBean(Object source, Validator validator) {
        T target = newTarget();
        BeanValidator<T> beanValidator = new BeanValidator<>(this, target);
        Map<String, Object> sourceMap = getAndConvertSourceMap(source);
        // source 侧 @AutoBindField 格式化属性在字段级转换前渲染到中间 map；
        // config 传 null 仅按注解渲染：全局格式化属性由目标侧类型感知转换处理，避免 Date→Date 丢毫秒
        renderSourceFieldAnnotations(source, sourceMap, null);
        toBean4Map(target, sourceMap, validator, beanValidator);
        return beanValidator.validate();
    }

    @Override
    public Map<String, Object> beanToMap(T source) {
        if (source == null) {
            return Collections.emptyMap();
        } else {
            return getAndConvertSourceMap(source);
        }
    }

    @Override
    public Result<T> mapToBean(Map<String, Object> map, Validator validator) {
        T target = newTarget();
        BeanValidator<T> beanValidator = new BeanValidator<>(this, target);
        toBean4Map(target, map, validator, beanValidator);
        return beanValidator.validate();
    }

    protected void toBean4Map(T target, Map<String, Object> beanMap, Validator validator, BeanValidator<T> beanValidator) {
        FieldPlan[] fieldPlans = getFieldPlans();
        if (fieldPlans.length == 0) {
            return;
        }
        LinkedHashMap<String, Object> valueMap = new LinkedHashMap<>();
        for (FieldPlan fieldPlan : fieldPlans) {
            BeanField beanField = fieldPlan.beanField;
            beanValidator.addConditionValidator(beanField);
            if (fieldPlan.converter == null) {
                continue;
            }
            // 去beanMap中找到字段名称为key的值
            Object fieldValue = getValue(fieldPlan.valueKey, beanMap, fieldPlan.deepSeek);
            // 依据字段类型找到对应的converter并将值进行转换
            Result<Object> result = fieldPlan.converter.convert(fieldValue, fieldPlan.fieldType, fieldPlan.fieldConfig);
            if (!result.success()) {
                reportFieldConvertError(beanValidator, result.resultMsg(), beanField.getFieldName());
            }
            valueMap.put(fieldPlan.mapKey, result.instance());
        }
        // 新增全局校验器
        beanValidator.addGlobalValidator(validator);
        bind(target, valueMap);
    }

    /**
     * 获取字段级转换计划，setConfig 更换配置后自动重建。
     * protected 供直接转换的生成子类复用
     */
    protected FieldPlan[] getFieldPlans() {
        ResolveConfig currentConfig = this.config;
        FieldPlan[] plans = this.fieldPlans;
        if (plans == null || currentConfig != this.planConfig) {
            synchronized (this) {
                plans = this.fieldPlans;
                if (plans == null || currentConfig != this.planConfig) {
                    plans = buildFieldPlans(currentConfig);
                    this.planConfig = currentConfig;
                    this.fieldPlans = plans;
                }
            }
        }
        return plans;
    }

    /**
     * 每个字段一次性解析字段类型、合并配置、转换器、deepSeek 等静态信息
     */
    private FieldPlan[] buildFieldPlans(ResolveConfig config) {
        Map<String, BeanField> fieldNameMap = beanClass.getAllFields();
        if ((fieldNameMap == null || fieldNameMap.isEmpty())) {
            return NO_FIELD_PLANS;
        }
        List<FieldPlan> fieldPlans = new ArrayList<>(fieldNameMap.size());
        for (Map.Entry<String, BeanField> entry : fieldNameMap.entrySet()) {
            BeanField beanField = entry.getValue();
            TypeInfo fieldType = Types.getFieldType(beanField, beanType);
            ResolveConfig fieldConfig = ResolveConfigs.create(config, beanField);
            ResolvableConverter converter = ResolvableConverters.getConverter(fieldType);
            fieldPlans.add(new FieldPlan(entry.getKey(), beanField, beanField.getFieldName(),
                    fieldType, fieldConfig, CastUtils.deepSeek(fieldConfig), converter));
        }
        return fieldPlans.toArray(new FieldPlan[0]);
    }


    /**
     * 无参构造器缓存：替代 Class.newInstance()（每次调用内部查找构造器且已标记弃用），
     * setAccessible 后缓存复用，目标实例创建为直线调用
     */
    private static final Map<Class<?>, java.lang.reflect.Constructor<?>> CONSTRUCTOR_CACHE = new ConcurrentHashMap<>();

    /**
     * 每次转换创建新的目标实例：
     * mapper 会被缓存复用，转换结果不能共享同一实例，
     * 否则集合/数组等多次转换时后一次会覆盖前一次的结果
     */
    private T newTarget() {
        try {
            Class<?> targetClass = beanType.resolveOrObject();
            java.lang.reflect.Constructor<?> constructor = CONSTRUCTOR_CACHE.computeIfAbsent(targetClass, cls -> {
                try {
                    java.lang.reflect.Constructor<?> declared = cls.getDeclaredConstructor();
                    declared.setAccessible(true);
                    return declared;
                } catch (Exception e) {
                    throw new AutoBindException(e);
                }
            });
            return CastUtils.castSafe(constructor.newInstance());
        } catch (AutoBindException e) {
            throw e;
        } catch (Exception e) {
            throw new AutoBindException(e);
        }
    }

    /**
     * 按 source 字段的格式化属性渲染中间 map 的值。
     * 注解声明对 source 与 target 字段均有效：target 侧由 toBean4Map 的配置合并处理，
     * source 侧的 fieldName 已由 beanToMap 生成代码体现。
     * 格式化类属性（dateFormat/scale/decimalFormat）在此按合并语义渲染：
     * 有注解的字段用注解值（合并即无条件覆盖，与 target 侧 create 一致）；
     * 无注解的字段在 config 非 null 时使用全局配置值（对齐 mapToBean 的合并行为）。
     * config 为 null 时仅按注解渲染（beanToBean 中间 map 场景：
     * 全局格式化属性由目标侧类型感知转换处理——String 目标会被正确格式化、
     * Date 目标直传；source 侧渲染是类型盲的，渲染会导致 Date→Date
     * 字符串往返丢失毫秒精度）。
     */
    public static void renderSourceFieldAnnotations(Object source, Map<String, Object> sourceMap, ResolveConfig config) {
        if (source == null || (sourceMap == null || sourceMap.isEmpty())) {
            return;
        }
        Class<?> sourceClass = source.getClass();
        // 类级缓存：无格式化注解的 bean 在全局也无格式化属性时零成本跳过渲染遍历
        Boolean classHasFormat = FORMAT_ANNOTATION_CACHE.computeIfAbsent(sourceClass, AbstractBeanMapper::hasFormatAnnotations);
        boolean configHasFormat = configHasFormatAttributes(config);
        if (!classHasFormat && !configHasFormat) {
            return;
        }
        BeanClass sourceBeanClass = BeanClass.forClass(sourceClass);
        for (BeanField beanField : sourceBeanClass.getAllFields().values()) {
            String key = beanField.getFieldName();
            Object value = sourceMap.get(key);
            if (value == null) {
                continue;
            }
            // 生效值：有注解字段用注解值（合并即无条件覆盖）；
            // 无注解字段用全局配置值（仅合并渲染模式）
            String dateFormat;
            int scale;
            String decimalFormat;
            RoundingMode roundingMode;
            Object fieldAnnotation = beanField.getFieldAnnotation();
            if (fieldAnnotation instanceof AutoBindField) {
                AutoBindField autoBindField = (AutoBindField) fieldAnnotation;
                dateFormat = autoBindField.dateFormat();
                scale = autoBindField.scale();
                decimalFormat = autoBindField.decimalFormat();
                roundingMode = autoBindField.roundingMode();
            } else {
                if (!configHasFormat) {
                    continue;
                }
                dateFormat = config.dateFormat();
                scale = config.scale();
                decimalFormat = config.decimalFormat();
                roundingMode = config.roundingMode();
            }
            // dateFormat 为空或与默认值相同时不渲染，
            // 避免 Date→Date 转换被多余地字符串往返而丢失毫秒精度
            if (!StringUtils.isNullOrEmpty(dateFormat) && !Constants.DEFAULT_DATE_FORMAT.equals(dateFormat) && value instanceof Date) {
                sourceMap.put(key, CastUtils.formatDate(value, dateFormat));
            } else if (scale > 0 && value instanceof Number) {
                sourceMap.put(key, CastUtils.setNumberScale(value, scale, roundingMode));
            } else if (!StringUtils.isNullOrEmpty(decimalFormat) && value instanceof Number) {
                sourceMap.put(key, CastUtils.decimalFormat((Number) value, decimalFormat));
            }
        }
    }

    /**
     * 全局配置是否携带格式化类属性（dateFormat/scale/decimalFormat）
     */
    private static boolean configHasFormatAttributes(ResolveConfig config) {
        if (config == null) {
            return false;
        }
        String dateFormat = config.dateFormat();
        return (!StringUtils.isNullOrEmpty(dateFormat) && !Constants.DEFAULT_DATE_FORMAT.equals(dateFormat)
                || config.scale() > 0
                || !StringUtils.isNullOrEmpty(config.decimalFormat()));
    }

    /**
     * 类中是否存在携带格式化类注解的字段，判定条件与渲染遍历一致
     */
    private static boolean hasFormatAnnotations(Class<?> sourceClass) {
        for (BeanField beanField : BeanClass.forClass(sourceClass).getAllFields().values()) {
            Object fieldAnnotation = beanField.getFieldAnnotation();
            if (fieldAnnotation instanceof AutoBindField) {
                AutoBindField autoBindField = (AutoBindField) fieldAnnotation;
                if (!Constants.DEFAULT_DATE_FORMAT.equals(autoBindField.dateFormat())
                        || autoBindField.scale() > 0
                        || !StringUtils.isNullOrEmpty(autoBindField.decimalFormat())) {
                    return true;
                }
            }
        }
        return false;
    }

    protected void bind(Object bean, LinkedHashMap<String, Object> valueMap) {
    }


    protected Object getValue(String keyName, Map<String, Object> source, boolean deepSeek) {
        if (StringUtils.isNullOrEmpty(keyName) || (source == null || source.isEmpty())) {
            return null;
        }
        if (keyName.contains(".")) {
            String[] keyNames = keyName.split("\\.");
            Map<String, Object> searchSource = source;
            Object value = null;
            for (int i = 0; i < keyNames.length; i++) {
                if (i == keyNames.length - 1) {
                    value = searchSource.get(keyNames[i]);
                } else {
                    Object object = searchSource.get(keyNames[i]);
                    if (!(object instanceof Map)) {
                        return null;
                    }
                    searchSource = CastUtils.castSafe(object);
                }
            }
            return value;
        } else {
            return doGetValue(keyName, source, deepSeek);
        }
    }

    /**
     * 从source map中找到keyName对应的value
     * @param keyName keyName
     * @param source source
     * @param deepSeek deepSeek
     * @return value
     */
    private Object doGetValue(String keyName, Map<String, Object> source, boolean deepSeek) {
        if (source.get(keyName) != null) {
            return source.get(keyName);
        }
        if (!deepSeek) {
            return null;
        }
        Set<Map.Entry<String, Object>> entries = source.entrySet();
        // map中找不到字段名则递归查找嵌套map中字段名称
        for (Map.Entry<String, Object> entry : entries) {
            Object value = entry.getValue();
            if (value instanceof Map) {
                Object fieldValue = doGetValue(keyName, CastUtils.castSafe(value), deepSeek);
                if (fieldValue != null) {
                    return fieldValue;
                }
            }
        }
        return null;
    }

    /**
     * @Title: buildFieldErrorMsg
     * @Description: 构建字段错误消息，格式与原校验收集一致，
     * 供原校验路径与直接转换生成代码共用
     */
    public static String buildFieldErrorMsg(String resultMsg, String fieldName) {
        if (StringUtils.isNullOrEmpty(resultMsg)) {
            return fieldName + ".bind error";
        }
        return fieldName + "." + resultMsg;
    }

    /**
     * @Title: reportFieldConvertError
     * @Description: 记录字段转换错误
     * @param: 本次调用的校验器、错误信息、对应字段
     */
    private void reportFieldConvertError(BeanValidator<T> beanValidator, String resultMsg, String fieldName) {
        if (StringUtils.isNullOrEmpty(fieldName)) {
            return;
        }
        beanValidator.addGlobalValidator((t, errors) -> errors.collectError(fieldName, buildFieldErrorMsg(resultMsg, fieldName)));
    }

    @Override
    public ResolveConfig getConfig() {
        return config;
    }

    @Override
    public T getTarget() {
        return target;
    }

    @Override
    public void setConfig(ResolveConfig config) {
        if (config == null) {
            return;
        }
        this.config = config;
    }

    @Override
    public Result<T> map(Object source) {
        throw new UnsupportedOperationException("unsupport exception");
    }

}
