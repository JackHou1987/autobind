package cn.autobind.core.generater;

import java.lang.reflect.Constructor;
import java.lang.reflect.Field;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

import cn.autobind.core.*;
import cn.autobind.core.config.ResolveConfig;
import cn.autobind.core.type.BeanFieldWrapper;
import cn.autobind.core.type.BeanFieldNode;
import cn.autobind.core.utils.CastUtils;
import cn.autobind.core.type.BeanClassWrapper;
import cn.autobind.core.utils.TypeUtils;
import javassist.*;
import org.apache.commons.collections4.MapUtils;

import com.google.common.base.Strings;
import org.springframework.util.CollectionUtils;


/**
 * @ClassName: MapperGenerator
 * @Description: TODO
 * @author houqq
 * @date: 2025年11月5日
 *
 */
public class BeanMapperGenerater implements Generater<BeanMapper<?>> {

    // key -> java bean class value -> mapper
    private static Map<Class<?>, BeanMapper<?>> toMapCache = new ConcurrentHashMap<>();

    // outerkey -> target class inner key -> source class
    private static Map<Class<?>, Map<Class<?>, BeanMapper<?>>> toJavaBeanMapperCache = new ConcurrentHashMap<>();

    private final TypeWrapper targetType;

    private final ResolveConfig config;

    private final Class<?> sourceClass;

    private BeanClassWrapper beanClassWrapper;

    public BeanMapperGenerater(Class<?> sourceClass, TypeWrapper targetType, ResolveConfig config) {
        if (sourceClass == null) {
            throw new IllegalStateException("source class can not be null");
        }
        if (!TypeUtils.isMapClass(sourceClass) && !TypeUtils.isJavaBeanClass(sourceClass)) {
            throw new IllegalStateException("source class must be bean or map");
        }
        if (targetType == null || targetType.resolve() == null) {
            throw new IllegalStateException("target type can not be null");
        }
        this.sourceClass = sourceClass;
        this.targetType = targetType;
        this.config = config;
        if (TypeUtils.isJavaBeanClass(targetType.resolve())) {
            this.beanClassWrapper = BeanClassWrapper.forClass(targetType.resolve());
        }
    }

    @Override
    public BeanMapper<?> generate() {
        Class<?> targetClass = targetType.resolveOrObject();
        if (TypeUtils.isMapClass(targetClass)) {
            if (!TypeUtils.isJavaBeanClass(sourceClass)) {
                throw new UnsupportedOperationException("unsupport source type");
            }
            return toMapCache.computeIfAbsent(sourceClass, (key) -> {
                try {
                    ClassPool pool = ClassPool.getDefault();
                    // 生成导入
                    generateImportsStub(pool);
                    CtClass ctClass = generateBeanToMapMapperClass(pool, sourceClass);
                    generateConstructStub(pool, ctClass);
                    generateBeanToMapMethodStub(ctClass);
                    Class<?> mapperClass = ctClass.toClass();
                    Constructor<?> constructor = mapperClass.getConstructor(Object.class, Map.class, ResolveConfig.class);
                    return (BeanMapper<?>) constructor.newInstance(TypeUtils.createMap(targetClass), new HashMap<>(), config);
                } catch (Exception e) {
                    return null;
                }
            });
        } else if (TypeUtils.isJavaBeanClass(targetClass)) {
            if (!TypeUtils.isMapClass(sourceClass) && !TypeUtils.isJavaBeanClass(sourceClass)) {
                throw new UnsupportedOperationException("unsupport source type");
            }
            Map<Class<?>, BeanMapper<?>> resovlerMap = toJavaBeanMapperCache.computeIfAbsent(targetClass, (key) -> new ConcurrentHashMap<>());
            return resovlerMap.computeIfAbsent(sourceClass, (key) -> {
                try {
                    // 启用Javassist的模块兼容模式
                    ClassPool pool = ClassPool.getDefault();
                    // 生成导入
                    generateImportsStub(pool);
                    // 生成类
                    CtClass ctClass = generateToBeanMapperClass(pool, sourceClass, targetClass);
                    generateConstructStub(pool, ctClass);
                    if (TypeUtils.isMapClass(sourceClass)) {
                        generateMapToBeanMethodStub(ctClass);
                    } else {
                        generateBeanToBeanMethodStub(ctClass);
                    }
                    Class<?> mapperClass = ctClass.toClass();
                    Constructor<?> constructor = mapperClass.getConstructor(Object.class, Map.class, ResolveConfig.class);
                    return (BeanMapper<?>) constructor.newInstance(targetType.resolveOrThrow().newInstance(), targetType.resolveVariableContext(), config);
                } catch (Exception e) {
                    e.printStackTrace();
                    return null;
                }
            });
        } else {
            throw new UnsupportedOperationException("unsupport target type");
        }
    }

    private CtClass generateBeanToMapMapperClass(ClassPool pool, Class<?> sourceClass) throws Exception {
        CtClass cls = pool.makeClass(CastUtils.formatWithNoNewLine("cn.autobind.converter.BeanToMap$%s$Map", sourceClass.getName()));
        cls.setSuperclass(pool.get("cn.autobind.core.mapper.AbstractBeanMapper"));
        return cls;
    }

    private CtClass generateToBeanMapperClass(ClassPool pool, Class<?> sourceClass, Class<?> targetClass) throws Exception {
        CtClass cls = pool.makeClass(CastUtils.formatWithNoNewLine("cn.autobind.converter.MapToBean$%s$%s", sourceClass.getName(), targetClass.getName()));
        cls.setSuperclass(pool.get("cn.autobind.core.mapper.AbstractBeanMapper"));
        return cls;
    }


    private void generateConstructStub(ClassPool pool, CtClass cls) throws Exception {
        CtConstructor constructor = new CtConstructor(new CtClass[] {pool.get("java.lang.Object"), pool.get("java.util.Map"), pool.get("cn.autobind.core.config.ResolveConfig")}, cls);
        constructor.setBody(generateConstructBodyStub());
        cls.addConstructor(constructor);
    }

    private String generateConstructBodyStub() {
        return CastUtils.format("{") +
                CastUtils.formatAndIndent2("super($1, $2, $3);") +
                CastUtils.format("}");
    }

    private void generateBeanToBeanMethodStub(CtClass ctClass) {
        Map<String, BeanFieldWrapper> fieldNameMap = beanClassWrapper.getAllFields();
        generateToBean4BeanMethodStub(ctClass, fieldNameMap);
        generateBeanToBeanMethodBodyStub(ctClass);
    }

    private void generateBeanToBeanMethodBodyStub(CtClass ctClass) {
        generateMethod(CastUtils.format("public Result beanToBean(Object source, Validator validator) {") +
                CastUtils.formatAndIndent2("toBean4Bean(source, validator);") +
                CastUtils.formatAndIndent2("return super.validate();") +
                CastUtils.format("}"), ctClass);
    }

    private List<String> generateGatValue4BeanMethodStub(CtClass ctClass, Map<String, BeanFieldWrapper> fieldNameMap) {
        BeanClassWrapper sourceBeanClass = BeanClassWrapper.forClass(sourceClass);
        List<String> methodBody = new ArrayList<>();
        fieldNameMap.forEach((fieldName, targetField) -> {
            if (Strings.isNullOrEmpty(fieldName)) {
                throw new IllegalStateException("method name or var name can not be null");
            }
            BeanFieldNode beanFieldNode = sourceBeanClass.findFieldNodeByFieldName(targetField.getRecvFieldName(), config);
            if (beanFieldNode == null || beanFieldNode.getCurrent() == null) {
                Map<String, BeanFieldWrapper> mapFields = sourceBeanClass.getMapFields();
                Map<String, BeanFieldWrapper> objectFields = sourceBeanClass.getObjectFields();
                methodBody.add(generateMapFieldNodeInvokeStub(fieldName, mapFields, objectFields));
            } else {
                methodBody.add(generateBeanFieldNodeInvokeStub(fieldName, beanFieldNode));
            }
        });
        return methodBody;
    }

    public String generateBeanFieldNodeInvokeStub(String fieldName, BeanFieldNode beanFieldNode) {
        StringBuilder body = new StringBuilder();
        body.append(CastUtils.format("private Object %sValue(%s source) {", fieldName, TypeUtils.getCanonicalName(sourceClass)));
        if (beanFieldNode.getCurrent() == null) {
            body.append(CastUtils.formatAndIndent2("return null;"));
        } else {
            body.append(CastUtils.formatAndIndent2(beanFieldNode.generateInvokeStub("source")));
        }
        body.append(CastUtils.format("}"));
        return body.toString();
    }

    public String generateMapFieldNodeInvokeStub(String fieldName, Map<String, BeanFieldWrapper> mapFields,
                                                 Map<String, BeanFieldWrapper> objectFields) {
        StringBuilder body = new StringBuilder();
        body.append(CastUtils.format("private Object %sValue(%s source) {", fieldName, TypeUtils.getCanonicalName(sourceClass)));
        if (MapUtils.isEmpty(mapFields) && MapUtils.isEmpty(objectFields)) {
            body.append("return null;");
        } else if (!MapUtils.isEmpty(mapFields)) {
            body.append(doGenerateMapFieldNodeInvokeStub(mapFields));
        } else {
            body.append(doGenerateObjectFieldNodeInvokeStub(objectFields));
        }
        body.append(CastUtils.format("}"));
        return body.toString();
    }

    private String doGenerateMapFieldNodeInvokeStub(Map<String, BeanFieldWrapper> mapFields) {
        StringBuilder body = new StringBuilder();
        mapFields.forEach((fieldName, mapField) -> {
            body.append(CastUtils.formatAndIndent2("Object map_%s = super.getValue(\"%s\", source.%s(), true);",
                    fieldName,
                    fieldName,
                    mapField.getReadMethod().getName()));
            body.append(CastUtils.formatAndIndent2("if (map_%s != null) {", fieldName));
            body.append(CastUtils.formatAndIndent4("return map_%s;", fieldName));
            body.append(CastUtils.formatAndIndent2("}"));
        });
        return body.toString();
    }

    private String doGenerateObjectFieldNodeInvokeStub(Map<String, BeanFieldWrapper> objectFields) {
        StringBuilder body = new StringBuilder();
        objectFields.forEach((fieldName, obejctField) -> {
            body.append(CastUtils.formatAndIndent2("Object object_%s = source.%s();", fieldName, obejctField.getReadMethod().getName()));
            body.append(CastUtils.formatAndIndent2("if (object_%s != null && (object_%s instanceof Map)) {", fieldName, fieldName));
            body.append(CastUtils.formatAndIndent4("Object object_map_%s = super.getValue(\"%s\", (Map) object_%s, true);", fieldName, fieldName));
            body.append(CastUtils.formatAndIndent4("if (object_map_%s != null) {", fieldName));
            body.append(CastUtils.formatAndIndent6("return object_map_%s;", fieldName));
            body.append(CastUtils.formatAndIndent4("}"));
            body.append(CastUtils.formatAndIndent2("}"));
        });
        return body.toString();
    }

    /**
     * @Title: generateConvertMapToBeanStub
     * @Description: 生成将map转化为bean的代码桩
     * @param: CtClass
     * @param: TypeWrapper
     * @return: String
     */
    private void generateToBean4BeanMethodStub(CtClass ctClass, Map<String, BeanFieldWrapper> fieldNameMap) {
        List<String> methods = generateGatValue4BeanMethodStub(ctClass, fieldNameMap);
        if (!CollectionUtils.isEmpty(methods)) {
            methods.forEach(method -> generateMethod(method, ctClass));
        }
        generateMethod(generateBindMethodBodyStub(fieldNameMap), ctClass);
        generateMethod(generateToBean4BeanMethodBodyStub(fieldNameMap), ctClass);
    }

    /**
     * @Title: generateFindValueMethod
     * @Description: 从source java bean中找到字段值
     * @param: source java bean class
     * @param: 从source java bean class搜索相应字段的field chain
     * @param: 目标字段类型(目标java bean字段class,如果目标为map,则为空)
     * @param: 目标字段名称
     * @return: 代码桩
     */
    private String generateToBean4BeanMethodBodyStub(Map<String, BeanFieldWrapper> fieldNameMap) {
        StringBuilder body = new StringBuilder();
        // 如果chain node为空,且目标字段为java bean，则将source java bean转为map返回
        body.append(CastUtils.format("private void toBean4Bean(Object source, Validator validator) {"));
        body.append(CastUtils.formatAndIndent2("if (source != null && !(source instanceof %s)) {", TypeUtils.getCanonicalName(sourceClass)));
        body.append(CastUtils.formatAndIndent4("throw new IllegalStateException(\"param class is not an instance of source\");"));
        body.append(CastUtils.formatAndIndent2("}"));
        body.append(CastUtils.formatAndIndent2("%s object = (%s) source;", TypeUtils.getCanonicalName(sourceClass), TypeUtils.getCanonicalName(sourceClass)));
        body.append(CastUtils.formatAndIndent2("EvaluationContext context = new StandardEvaluationContext(getTarget());"));
        body.append(CastUtils.formatAndIndent4("ExpressionParser parser = new SpelExpressionParser();"));
        fieldNameMap.forEach((fieldName, beanField) -> {
            Field field = beanField.getField();
            AutoBindField autoBind = beanField.getAutoBind();
            // 新增condition校验器
            String conditionContent = generateConditionValidatorStub(autoBind, field);
            if (!Strings.isNullOrEmpty(conditionContent)) {
                body.append(CastUtils.formatAndIndent2(conditionContent));
            }
            body.append(CastUtils.formatAndIndent2("BeanFieldWrapper %s_fieldWrapper = BeanClassWrapper.forClass(%s).getField(\"%s\");", fieldName, TypeUtils.getCanonicalNameWithSuffix(this.beanClassWrapper.getBeanCls()), fieldName));
            body.append(CastUtils.formatAndIndent2("FieldTypeWrapper %s_typeWrapper = TypeWrappers.getFieldType(%s_fieldWrapper.getField(), getTarget().getClass(), super.variableContext);", fieldName, fieldName));
            body.append(CastUtils.formatAndIndent2("ResolvableConverter %s_resolver = ResolvableConverters.getConverter(%s_typeWrapper);", fieldName, fieldName));
            body.append(CastUtils.formatAndIndent2("fieldEditors.put(\"%s\", new FieldEditor(this.%sValue(object), new BeanFieldConverter(this, %s_fieldWrapper.getField(), %s_fieldWrapper.getAutoBind(), %s_typeWrapper, %s_resolver)));",
                    fieldName, fieldName, fieldName, fieldName, fieldName, fieldName));
        });
        body.append(CastUtils.formatAndIndent2("super.addGlobalValidator(validator);"));
        body.append(CastUtils.formatAndIndent2("bind();"));
        body.append(CastUtils.format("}"));
        return body.toString();
    }

    private void generateBeanToMapMethodStub(CtClass ctClass) {
        generateMethod(generateBeanToMapMethodBodyStub(sourceClass), ctClass);
        generateMethod(generateBeanToMapMethodBodyStub(), ctClass);
    }
    private String generateBeanToMapMethodBodyStub(Class<?> beanClass) {
        StringBuilder body = new StringBuilder();
        Map<String, BeanFieldWrapper> fields = BeanClassWrapper.forClass(beanClass).getAllFields();
        if (MapUtils.isEmpty(fields)) {
            return body.toString();
        } else {
            body.append(CastUtils.format("private Map do%sBeanToMap(%s source) {", "", TypeUtils.getCanonicalName(beanClass)));
            body.append(CastUtils.formatAndIndent2("if (source == null) {"));
            body.append(CastUtils.formatAndIndent4("return new HashMap();"));
            body.append(CastUtils.formatAndIndent2("}"));
            body.append(CastUtils.formatAndIndent2("Map map = new HashMap();"));
            fields.forEach((fieldName, field) -> {
                Class<?> fieldType = field.getFieldType();
                if (TypeUtils.isCollectionClass(fieldType)
                        || TypeUtils.isMapClass(fieldType)
                        || TypeUtils.isArrayClass(fieldType)) {
                    String[] sendFieldNames = CastUtils.getSendFieldNames(field.getAutoBind(), field.getField());
                    if (sendFieldNames != null) {
                        for (String sendFieldName : sendFieldNames) {
                            body.append(CastUtils.formatAndIndent2("map.put(\"%s\", source.%s());", sendFieldName,
                                    field.getReadMethod().getName()));
                        }
                    }
                } else if (TypeUtils.isJavaBeanClass(fieldType)) {
                    String[] sendFieldNames = CastUtils.getSendFieldNames(field.getAutoBind(), field.getField());
                    if (sendFieldNames != null) {
                        for (String sendFieldName : sendFieldNames) {
                            body.append(CastUtils.formatAndIndent2("map.put(\"%s\", BeanMappers.getBeanMapper(%s, TypeWrappers.getType(Map.class), getConfig()).beanToMap(source.%s()));", sendFieldName,
                                    TypeUtils.getCanonicalNameWithSuffix(fieldType), field.getReadMethod().getName()));
                        }
                    }
                } else {
                    if (fieldType.isPrimitive()) {
                        body.append(CastUtils.formatAndIndent4("%s %s_value = CastUtils.toWrap%sValue(source.%s());", TypeUtils.getPrimitiveClassWrapName(fieldType),
                                fieldName, TypeUtils.getPrimitiveClassWrapName(fieldType), field.getReadMethod().getName()));
                    } else {
                        body.append(CastUtils.formatAndIndent4("%s %s_value = source.%s();", TypeUtils.getCanonicalName(fieldType), fieldName, field.getReadMethod().getName()));
                    }
                    AutoBindField autoBind = field.getAutoBind();
                    if (autoBind != null) {
                        if (!Strings.isNullOrEmpty(autoBind.defaultValue())) {
                            body.append(CastUtils.formatAndIndent4("if (%s_value == null) {", fieldName));
                            body.append(CastUtils.formatAndIndent6("%s_value = CastUtils.convert(%s_value, %s);", fieldName, fieldName, TypeUtils.getCanonicalNameWithSuffix(fieldType)));
                            body.append(CastUtils.formatAndIndent4("}"));
                        }
                        body.append(CastUtils.formatAndIndent4("%s_value = CastUtils.setNumberScale(%s_value, %s, %s);", fieldName, fieldName,
                                autoBind.scale(), CastUtils.getRoundingModeStr(autoBind.roundingMode())));
                        body.append(CastUtils.formatAndIndent4("%s_value = CastUtils.formatDate(%s_value, \"%s\");", fieldName, fieldName, autoBind.format()));
                        String[] sendFieldNames = CastUtils.getSendFieldNames(field.getAutoBind(), field.getField());
                        if (sendFieldNames != null) {
                            for (String sendFieldName : sendFieldNames) {
                                body.append(CastUtils.formatAndIndent4("map.put(\"%s\", %s_value);", sendFieldName, fieldName));
                            }
                        }
                    } else {
                        String[] sendFieldNames = CastUtils.getSendFieldNames(field.getAutoBind(), field.getField());
                        if (sendFieldNames != null) {
                            for (String sendFieldName : sendFieldNames) {
                                body.append(CastUtils.formatAndIndent4("map.put(\"%s\", %s_value);", sendFieldName, fieldName));
                            }
                        }
                    }
                }
            });
            body.append(CastUtils.formatAndIndent2("return map;"));
            body.append(CastUtils.format("}"));
            return body.toString();
        }
    }

    private String generateBeanToMapMethodBodyStub() {
        StringBuilder body = new StringBuilder();
        body.append(CastUtils.format("public Map beanToMap(Object bean) {"));
        body.append(CastUtils.formatAndIndent2("return doBeanToMap((%s) bean);", TypeUtils.getCanonicalName(sourceClass)));
        body.append(CastUtils.format("}"));
        return body.toString();
    }
    private void generateMapToBeanMethodStub(CtClass ctClass) {
        generateToBean4MapMethodStub(ctClass);
        generateMethod(generateMapToBeanMethodBodyStub(), ctClass);
    }

    private String generateMapToBeanMethodBodyStub() {
        StringBuilder body = new StringBuilder();
        body.append(CastUtils.format("public Result mapToBean(Map map, Validator validator) {"));
        body.append(CastUtils.formatAndIndent2("toBean4Map(map, validator);"));
        body.append(CastUtils.formatAndIndent2("return super.validate();"));
        body.append(CastUtils.format("}"));
        return body.toString();
    }

    /**
     * @Title: generateConvertMapToBeanStub
     * @Description: 生成将map转化为bean的代码桩
     * @param: CtClass
     * @param: TypeWrapper
     * @return: String
     */
    private void generateToBean4MapMethodStub(CtClass ctClass) {
        Map<String, BeanFieldWrapper> wrappers = beanClassWrapper.getAllFields();
        generateMethod(generateBindMethodBodyStub(wrappers), ctClass);
        generateMethod(generateToBean4MapMethodBodyStub(wrappers), ctClass);
    }

    /**
     * @Title: generateFindValueMethod
     * @Description: 从source java bean中找到字段值
     * @param: source java bean class
     * @param: 从source java bean class搜索相应字段的field chain
     * @param: 目标字段类型(目标java bean字段class,如果目标为map,则为空)
     * @param: 目标字段名称
     * @return: 代码桩
     */
    private String generateToBean4MapMethodBodyStub(Map<String, BeanFieldWrapper> fieldNameMap) {
        StringBuilder body = new StringBuilder();
        body.append(CastUtils.format("protected void toBean4Map(Map map, Validator validator) {"));
        body.append(CastUtils.formatAndIndent2("EvaluationContext context = new StandardEvaluationContext(getTarget());"));
        fieldNameMap.forEach((fieldName, beanField) -> {
            Field field = beanField.getField();
            AutoBindField autoBind = beanField.getAutoBind();
            // 新增condition校验器
            String validateBody = generateConditionValidatorStub(autoBind, field);
            if (!Strings.isNullOrEmpty(validateBody)) {
                body.append(CastUtils.formatAndIndent2(validateBody));
            }
            body.append(CastUtils.formatAndIndent2("BeanFieldWrapper %s_fieldWrapper = BeanClassWrapper.forClass(%s).getField(\"%s\");", fieldName, TypeUtils.getCanonicalNameWithSuffix(this.beanClassWrapper.getBeanCls()), fieldName));
            body.append(CastUtils.formatAndIndent2("FieldTypeWrapper %s_typeWrapper = TypeWrappers.getFieldType(%s_fieldWrapper.getField(), target.getClass(), super.variableContext);", fieldName, fieldName));
            body.append(CastUtils.formatAndIndent2("ResolvableConverter %s_resolver = ResolvableConverters.getConverter(%s_typeWrapper);", fieldName, fieldName));
            body.append(CastUtils.formatAndIndent2("fieldEditors.put(\"%s\", new FieldEditor(super.getValue(\"%s\", map, ResolveConfig.merge(config, %s_fieldWrapper.getAutoBind()).deepSeek()), new BeanFieldConverter(this, %s_fieldWrapper.getField(), %s_fieldWrapper.getAutoBind(), %s_typeWrapper, %s_resolver)));",
                    fieldName, CastUtils.getRecvFieldName(autoBind, field), fieldName, fieldName, fieldName, fieldName, fieldName));
        });
        body.append(CastUtils.formatAndIndent2("super.addGlobalValidator(validator);"));
        body.append(CastUtils.formatAndIndent2("bind();"));
        body.append(CastUtils.format("}"));
        return body.toString();
    }


    /**
     * @param autoBind
     * @param field
     * @return {@link String }
     * @description 添加基于字段的EL表达式校验器
     */
    private String generateConditionValidatorStub(AutoBindField autoBind, Field field) {
        if (config.validationDisable() || autoBind == null || Strings.isNullOrEmpty(autoBind.condition())) {
            return null;
        }
        StringBuilder body = new StringBuilder();
        body.append(CastUtils.formatAndIndent2("super.addValidator(new FieldConditionValidator(context, new SpelExpressionParser(), \"%s\", \"%s\", \"%s\"));", field.getName(), autoBind.condition(), autoBind.errorMsg()));
        return body.toString();

    }

    private String generateBindMethodBodyStub(Map<String, BeanFieldWrapper> fieldNameMap) {
        StringBuilder body = new StringBuilder();
        body.append(CastUtils.format("protected void bind() {"));
        fieldNameMap.forEach((fieldName, beanField) -> {
            body.append(CastUtils.formatAndIndent2("FieldEditor %s_editor = (FieldEditor) super.fieldEditors.get(\"%s\");", fieldName, fieldName));
            body.append(CastUtils.formatAndIndent2("if (%s_editor != null) {", fieldName));
            if (beanField.getFieldType().isPrimitive()) {
                body.append(CastUtils.formatAndIndent4("%s %s_value = CastUtils.toPrim%sValue((%s) %s_editor.convert());",
                        TypeUtils.getCanonicalName(beanField.getFieldType()),
                        fieldName,
                        TypeUtils.getPrimitiveClassWrapName(beanField.getFieldType()),
                        TypeUtils.getPrimitiveClassWrapName(beanField.getFieldType()),
                        fieldName));
            } else {
                body.append(CastUtils.formatAndIndent4("%s %s_value = (%s) %s_editor.convert();",
                        TypeUtils.getCanonicalName(beanField.getFieldType()),
                        fieldName,
                        TypeUtils.getCanonicalName(beanField.getFieldType()),
                        fieldName));
            }
            body.append(CastUtils.formatAndIndent4("%s targetObject = (%s) getTarget();",
                    TypeUtils.getCanonicalName(beanClassWrapper.getBeanCls()),
                    TypeUtils.getCanonicalName(beanClassWrapper.getBeanCls())));
            body.append(CastUtils.formatAndIndent4("targetObject.%s(%s_value);", beanField.getWriteMethod().getName(), fieldName));
            body.append(CastUtils.formatAndIndent2("}"));
        });
        body.append(CastUtils.format("}"));
        return body.toString();
    }

    private void generateMethod(String methodBody, CtClass ctClass) {
        if (Strings.isNullOrEmpty(methodBody)) {
            throw new IllegalStateException("method body is empty");
        }
        try {
            ctClass.addMethod(CtNewMethod.make(methodBody, ctClass));
        } catch (Exception e) {
            throw new IllegalStateException(e);
        }
    }

    private void generateImportsStub(ClassPool pool) {
        pool.importPackage("cn.autobind.core.type.BeanClassWrapper");
        pool.importPackage("cn.autobind.core.type.BeanFieldWrapper");
        pool.importPackage("cn.autobind.core.FieldTypeWrapper");
        pool.importPackage("cn.autobind.core.ResolvableConverter");
        pool.importPackage("cn.autobind.core.type.TypeWrappers");
        pool.importPackage("cn.autobind.core.mapper.FieldEditor");
        pool.importPackage("cn.autobind.core.config.ResolveConfig");
        pool.importPackage("cn.autobind.core.converter.ResolvableConverters");
        pool.importPackage("cn.autobind.core.FieldConverter");
        pool.importPackage("cn.autobind.core.converter.BeanFieldConverter");
        pool.importPackage("cn.autobind.core.Result");
        pool.importPackage("cn.autobind.core.utils.CastUtils");
        pool.importPackage("cn.autobind.core.BeanMapper");
        pool.importPackage("cn.autobind.core.mapper.BeanMappers");
        pool.importPackage("java.util.Map");
        pool.importPackage("java.util.HashMap");
        pool.importPackage("java.util.Objects");
        pool.importPackage("java.lang.reflect.Field");
        pool.importPackage("cn.autobind.core.Validator");
        pool.importPackage("cn.autobind.core.mapper.Validator");
        pool.importPackage("cn.autobind.core.mapper.FieldConditionValidator");
        pool.importPackage("cn.autobind.core.ValidationErrors");
        pool.importPackage("org.springframework.expression.EvaluationContext");
        pool.importPackage("org.springframework.expression.Expression");
        pool.importPackage("org.springframework.expression.ExpressionParser");
        pool.importPackage("org.springframework.expression.spel.standard.SpelExpressionParser");
        pool.importPackage("org.springframework.expression.spel.support.StandardEvaluationContext");
    }

}
