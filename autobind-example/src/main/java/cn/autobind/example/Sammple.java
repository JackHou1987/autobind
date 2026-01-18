package cn.autobind.example;//package cn.autobind.core.example;
//
//import cn.autobind.core.FieldTypeWrapper;
//import cn.autobind.core.ResolvableConverter;
//import cn.autobind.core.ValidationErrors;
//import cn.autobind.core.Validator;
//import cn.autobind.core.binder.AbstractBeanMapper;
//import cn.autobind.core.binder.FieldEditor;
//import cn.autobind.core.config.ResolveConfig;
//import cn.autobind.core.converter.BeanFieldConverter;
//import cn.autobind.core.converter.ResolvableConverters;
//import cn.autobind.core.type.TypeWrappers;
//import cn.autobind.core.type.BeanClassWrapper;
//import cn.autobind.core.type.BeanFieldWrapper;
//import org.springframework.expression.EvaluationContext;
//import org.springframework.expression.Expression;
//import org.springframework.expression.ExpressionParser;
//import org.springframework.expression.spel.standard.SpelExpressionParser;
//import org.springframework.expression.spel.support.StandardEvaluationContext;
//
//import java.util.Map;
//import java.util.Objects;
//
///**
// * 11
// *
// * @author jackhou1987
// * @version 1.0
// * @date 11/1/2026 下午1:51
// */
//public class Sammple extends AbstractBeanMapper {
//
//    public Sammple(Object target, Map variableContext, ResolveConfig config) {
//        super(target, variableContext, config);
//    }
//
//    private void toBean4Bean(Object source, Validator validator) {
//        if (source != null && !(source instanceof cn.autobind.core.example.Source)) {
//            throw new IllegalStateException("param class is not an instance of source");
//        }
//        cn.autobind.core.example.Source object = (cn.autobind.core.example.Source) source;
//        EvaluationContext context = new StandardEvaluationContext(getTarget());
//        BeanFieldWrapper src9_fieldWrapper = BeanClassWrapper.forClass(cn.autobind.core.example.Target.class).getField("src9");
//        FieldTypeWrapper src9_typeWrapper = TypeWrappers.getFieldType(src9_fieldWrapper.getField(), getTarget().getClass(), super.variableContext);
//        ResolvableConverter src9_resolver = ResolvableConverters.getConverter(src9_typeWrapper);
//        fieldEditors.put("src9", new FieldEditor(this.src9Value(object), new BeanFieldConverter(this, src9_fieldWrapper.getField(), src9_fieldWrapper.getAutoBind(), src9_typeWrapper, src9_resolver)));
//        BeanFieldWrapper src16_fieldWrapper = BeanClassWrapper.forClass(cn.autobind.core.example.Target.class).getField("src16");
//        FieldTypeWrapper src16_typeWrapper = TypeWrappers.getFieldType(src16_fieldWrapper.getField(), getTarget().getClass(), super.variableContext);
//        ResolvableConverter src16_resolver = ResolvableConverters.getConverter(src16_typeWrapper);
//        fieldEditors.put("src16", new FieldEditor(this.src16Value(object), new BeanFieldConverter(this, src16_fieldWrapper.getField(), src16_fieldWrapper.getAutoBind(), src16_typeWrapper, src16_resolver)));
//        BeanFieldWrapper src18_fieldWrapper = BeanClassWrapper.forClass(cn.autobind.core.example.Target.class).getField("src18");
//        FieldTypeWrapper src18_typeWrapper = TypeWrappers.getFieldType(src18_fieldWrapper.getField(), getTarget().getClass(), super.variableContext);
//        ResolvableConverter src18_resolver = ResolvableConverters.getConverter(src18_typeWrapper);
//        fieldEditors.put("src18", new FieldEditor(this.src18Value(object), new BeanFieldConverter(this, src18_fieldWrapper.getField(), src18_fieldWrapper.getAutoBind(), src18_typeWrapper, src18_resolver)));
//        BeanFieldWrapper src17_fieldWrapper = BeanClassWrapper.forClass(cn.autobind.core.example.Target.class).getField("src17");
//        FieldTypeWrapper src17_typeWrapper = TypeWrappers.getFieldType(src17_fieldWrapper.getField(), getTarget().getClass(), super.variableContext);
//        ResolvableConverter src17_resolver = ResolvableConverters.getConverter(src17_typeWrapper);
//        fieldEditors.put("src17", new FieldEditor(this.src17Value(object), new BeanFieldConverter(this, src17_fieldWrapper.getField(), src17_fieldWrapper.getAutoBind(), src17_typeWrapper, src17_resolver)));
//        BeanFieldWrapper src5_fieldWrapper = BeanClassWrapper.forClass(cn.autobind.core.example.Target.class).getField("src5");
//        FieldTypeWrapper src5_typeWrapper = TypeWrappers.getFieldType(src5_fieldWrapper.getField(), getTarget().getClass(), super.variableContext);
//        ResolvableConverter src5_resolver = ResolvableConverters.getConverter(src5_typeWrapper);
//        fieldEditors.put("src5", new FieldEditor(this.src5Value(object), new BeanFieldConverter(this, src5_fieldWrapper.getField(), src5_fieldWrapper.getAutoBind(), src5_typeWrapper, src5_resolver)));
//        BeanFieldWrapper src4_fieldWrapper = BeanClassWrapper.forClass(cn.autobind.core.example.Target.class).getField("src4");
//        FieldTypeWrapper src4_typeWrapper = TypeWrappers.getFieldType(src4_fieldWrapper.getField(), getTarget().getClass(), super.variableContext);
//        ResolvableConverter src4_resolver = ResolvableConverters.getConverter(src4_typeWrapper);
//        fieldEditors.put("src4", new FieldEditor(this.src4Value(object), new BeanFieldConverter(this, src4_fieldWrapper.getField(), src4_fieldWrapper.getAutoBind(), src4_typeWrapper, src4_resolver)));
//        BeanFieldWrapper src7_fieldWrapper = BeanClassWrapper.forClass(cn.autobind.core.example.Target.class).getField("src7");
//        FieldTypeWrapper src7_typeWrapper = TypeWrappers.getFieldType(src7_fieldWrapper.getField(), getTarget().getClass(), super.variableContext);
//        ResolvableConverter src7_resolver = ResolvableConverters.getConverter(src7_typeWrapper);
//        fieldEditors.put("src7", new FieldEditor(this.src7Value(object), new BeanFieldConverter(this, src7_fieldWrapper.getField(), src7_fieldWrapper.getAutoBind(), src7_typeWrapper, src7_resolver)));
//        BeanFieldWrapper src10_fieldWrapper = BeanClassWrapper.forClass(cn.autobind.core.example.Target.class).getField("src10");
//        FieldTypeWrapper src10_typeWrapper = TypeWrappers.getFieldType(src10_fieldWrapper.getField(), getTarget().getClass(), super.variableContext);
//        ResolvableConverter src10_resolver = ResolvableConverters.getConverter(src10_typeWrapper);
//        fieldEditors.put("src10", new FieldEditor(this.src10Value(object), new BeanFieldConverter(this, src10_fieldWrapper.getField(), src10_fieldWrapper.getAutoBind(), src10_typeWrapper, src10_resolver)));
//        BeanFieldWrapper src12_fieldWrapper = BeanClassWrapper.forClass(cn.autobind.core.example.Target.class).getField("src12");
//        FieldTypeWrapper src12_typeWrapper = TypeWrappers.getFieldType(src12_fieldWrapper.getField(), getTarget().getClass(), super.variableContext);
//        ResolvableConverter src12_resolver = ResolvableConverters.getConverter(src12_typeWrapper);
//        fieldEditors.put("src12", new FieldEditor(this.src12Value(object), new BeanFieldConverter(this, src12_fieldWrapper.getField(), src12_fieldWrapper.getAutoBind(), src12_typeWrapper, src12_resolver)));
//        BeanFieldWrapper src11_fieldWrapper = BeanClassWrapper.forClass(cn.autobind.core.example.Target.class).getField("src11");
//        FieldTypeWrapper src11_typeWrapper = TypeWrappers.getFieldType(src11_fieldWrapper.getField(), getTarget().getClass(), super.variableContext);
//        ResolvableConverter src11_resolver = ResolvableConverters.getConverter(src11_typeWrapper);
//        fieldEditors.put("src11", new FieldEditor(this.src11Value(object), new BeanFieldConverter(this, src11_fieldWrapper.getField(), src11_fieldWrapper.getAutoBind(), src11_typeWrapper, src11_resolver)));
//        BeanFieldWrapper src13_fieldWrapper = BeanClassWrapper.forClass(cn.autobind.core.example.Target.class).getField("src13");
//        FieldTypeWrapper src13_typeWrapper = TypeWrappers.getFieldType(src13_fieldWrapper.getField(), getTarget().getClass(), super.variableContext);
//        ResolvableConverter src13_resolver = ResolvableConverters.getConverter(src13_typeWrapper);
//        fieldEditors.put("src13", new FieldEditor(this.src13Value(object), new BeanFieldConverter(this, src13_fieldWrapper.getField(), src13_fieldWrapper.getAutoBind(), src13_typeWrapper, src13_resolver)));
//        BeanFieldWrapper src2_fieldWrapper = BeanClassWrapper.forClass(cn.autobind.core.example.Target.class).getField("src2");
//        FieldTypeWrapper src2_typeWrapper = TypeWrappers.getFieldType(src2_fieldWrapper.getField(), getTarget().getClass(), super.variableContext);
//        ResolvableConverter src2_resolver = ResolvableConverters.getConverter(src2_typeWrapper);
//        fieldEditors.put("src2", new FieldEditor(this.src2Value(object), new BeanFieldConverter(this, src2_fieldWrapper.getField(), src2_fieldWrapper.getAutoBind(), src2_typeWrapper, src2_resolver)));
//        BeanFieldWrapper target13_fieldWrapper = BeanClassWrapper.forClass(cn.autobind.core.example.Target.class).getField("target13");
//        FieldTypeWrapper target13_typeWrapper = TypeWrappers.getFieldType(target13_fieldWrapper.getField(), getTarget().getClass(), super.variableContext);
//        ResolvableConverter target13_resolver = ResolvableConverters.getConverter(target13_typeWrapper);
//        fieldEditors.put("target13", new FieldEditor(this.target13Value(object), new BeanFieldConverter(this, target13_fieldWrapper.getField(), target13_fieldWrapper.getAutoBind(), target13_typeWrapper, target13_resolver)));
//        BeanFieldWrapper target14_fieldWrapper = BeanClassWrapper.forClass(cn.autobind.core.example.Target.class).getField("target14");
//        FieldTypeWrapper target14_typeWrapper = TypeWrappers.getFieldType(target14_fieldWrapper.getField(), getTarget().getClass(), super.variableContext);
//        ResolvableConverter target14_resolver = ResolvableConverters.getConverter(target14_typeWrapper);
//        fieldEditors.put("target14", new FieldEditor(this.target14Value(object), new BeanFieldConverter(this, target14_fieldWrapper.getField(), target14_fieldWrapper.getAutoBind(), target14_typeWrapper, target14_resolver)));
//        super.addGlobalValidator(validator);
//        bind();
//    }
//
//
//    private void toBean4Bean(Object source, Validator validator) {
//        if (source != null && !(source instanceof cn.autobind.core.example.Source)) {
//            throw new IllegalStateException("param class is not an instance of source");
//        }
//        cn.autobind.core.example.Source object = (cn.autobind.core.example.Source) source;
//        EvaluationContext context = new StandardEvaluationContext(getTarget());
//        BeanFieldWrapper src9_fieldWrapper = BeanClassWrapper.forClass(cn.autobind.core.example.Target.class).getField("src9");
//        FieldTypeWrapper src9_typeWrapper = TypeWrappers.getFieldType(src9_fieldWrapper.getField(), getTarget().getClass(), super.variableContext);
//        ResolvableConverter src9_resolver = ResolvableConverters.getConverter(src9_typeWrapper);
//        fieldEditors.put("src9", new FieldEditor(this.src9Value(object), new BeanFieldConverter(this, src9_fieldWrapper.getField(), src9_fieldWrapper.getAutoBind(), src9_typeWrapper, src9_resolver)));
//        BeanFieldWrapper src16_fieldWrapper = BeanClassWrapper.forClass(cn.autobind.core.example.Target.class).getField("src16");
//        FieldTypeWrapper src16_typeWrapper = TypeWrappers.getFieldType(src16_fieldWrapper.getField(), getTarget().getClass(), super.variableContext);
//        ResolvableConverter src16_resolver = ResolvableConverters.getConverter(src16_typeWrapper);
//        fieldEditors.put("src16", new FieldEditor(this.src16Value(object), new BeanFieldConverter(this, src16_fieldWrapper.getField(), src16_fieldWrapper.getAutoBind(), src16_typeWrapper, src16_resolver)));
//        BeanFieldWrapper src18_fieldWrapper = BeanClassWrapper.forClass(cn.autobind.core.example.Target.class).getField("src18");
//        FieldTypeWrapper src18_typeWrapper = TypeWrappers.getFieldType(src18_fieldWrapper.getField(), getTarget().getClass(), super.variableContext);
//        ResolvableConverter src18_resolver = ResolvableConverters.getConverter(src18_typeWrapper);
//        fieldEditors.put("src18", new FieldEditor(this.src18Value(object), new BeanFieldConverter(this, src18_fieldWrapper.getField(), src18_fieldWrapper.getAutoBind(), src18_typeWrapper, src18_resolver)));
//        BeanFieldWrapper src17_fieldWrapper = BeanClassWrapper.forClass(cn.autobind.core.example.Target.class).getField("src17");
//        FieldTypeWrapper src17_typeWrapper = TypeWrappers.getFieldType(src17_fieldWrapper.getField(), getTarget().getClass(), super.variableContext);
//        ResolvableConverter src17_resolver = ResolvableConverters.getConverter(src17_typeWrapper);
//        fieldEditors.put("src17", new FieldEditor(this.src17Value(object), new BeanFieldConverter(this, src17_fieldWrapper.getField(), src17_fieldWrapper.getAutoBind(), src17_typeWrapper, src17_resolver)));
//        BeanFieldWrapper src5_fieldWrapper = BeanClassWrapper.forClass(cn.autobind.core.example.Target.class).getField("src5");
//        FieldTypeWrapper src5_typeWrapper = TypeWrappers.getFieldType(src5_fieldWrapper.getField(), getTarget().getClass(), super.variableContext);
//        ResolvableConverter src5_resolver = ResolvableConverters.getConverter(src5_typeWrapper);
//        fieldEditors.put("src5", new FieldEditor(this.src5Value(object), new BeanFieldConverter(this, src5_fieldWrapper.getField(), src5_fieldWrapper.getAutoBind(), src5_typeWrapper, src5_resolver)));
//        BeanFieldWrapper src4_fieldWrapper = BeanClassWrapper.forClass(cn.autobind.core.example.Target.class).getField("src4");
//        FieldTypeWrapper src4_typeWrapper = TypeWrappers.getFieldType(src4_fieldWrapper.getField(), getTarget().getClass(), super.variableContext);
//        ResolvableConverter src4_resolver = ResolvableConverters.getConverter(src4_typeWrapper);
//        fieldEditors.put("src4", new FieldEditor(this.src4Value(object), new BeanFieldConverter(this, src4_fieldWrapper.getField(), src4_fieldWrapper.getAutoBind(), src4_typeWrapper, src4_resolver)));
//        BeanFieldWrapper src7_fieldWrapper = BeanClassWrapper.forClass(cn.autobind.core.example.Target.class).getField("src7");
//        FieldTypeWrapper src7_typeWrapper = TypeWrappers.getFieldType(src7_fieldWrapper.getField(), getTarget().getClass(), super.variableContext);
//        ResolvableConverter src7_resolver = ResolvableConverters.getConverter(src7_typeWrapper);
//        fieldEditors.put("src7", new FieldEditor(this.src7Value(object), new BeanFieldConverter(this, src7_fieldWrapper.getField(), src7_fieldWrapper.getAutoBind(), src7_typeWrapper, src7_resolver)));
//        BeanFieldWrapper src10_fieldWrapper = BeanClassWrapper.forClass(cn.autobind.core.example.Target.class).getField("src10");
//        FieldTypeWrapper src10_typeWrapper = TypeWrappers.getFieldType(src10_fieldWrapper.getField(), getTarget().getClass(), super.variableContext);
//        ResolvableConverter src10_resolver = ResolvableConverters.getConverter(src10_typeWrapper);
//        fieldEditors.put("src10", new FieldEditor(this.src10Value(object), new BeanFieldConverter(this, src10_fieldWrapper.getField(), src10_fieldWrapper.getAutoBind(), src10_typeWrapper, src10_resolver)));
//        BeanFieldWrapper src12_fieldWrapper = BeanClassWrapper.forClass(cn.autobind.core.example.Target.class).getField("src12");
//        FieldTypeWrapper src12_typeWrapper = TypeWrappers.getFieldType(src12_fieldWrapper.getField(), getTarget().getClass(), super.variableContext);
//        ResolvableConverter src12_resolver = ResolvableConverters.getConverter(src12_typeWrapper);
//        fieldEditors.put("src12", new FieldEditor(this.src12Value(object), new BeanFieldConverter(this, src12_fieldWrapper.getField(), src12_fieldWrapper.getAutoBind(), src12_typeWrapper, src12_resolver)));
//        BeanFieldWrapper src11_fieldWrapper = BeanClassWrapper.forClass(cn.autobind.core.example.Target.class).getField("src11");
//        FieldTypeWrapper src11_typeWrapper = TypeWrappers.getFieldType(src11_fieldWrapper.getField(), getTarget().getClass(), super.variableContext);
//        ResolvableConverter src11_resolver = ResolvableConverters.getConverter(src11_typeWrapper);
//        fieldEditors.put("src11", new FieldEditor(this.src11Value(object), new BeanFieldConverter(this, src11_fieldWrapper.getField(), src11_fieldWrapper.getAutoBind(), src11_typeWrapper, src11_resolver)));
//        BeanFieldWrapper src13_fieldWrapper = BeanClassWrapper.forClass(cn.autobind.core.example.Target.class).getField("src13");
//        FieldTypeWrapper src13_typeWrapper = TypeWrappers.getFieldType(src13_fieldWrapper.getField(), getTarget().getClass(), super.variableContext);
//        ResolvableConverter src13_resolver = ResolvableConverters.getConverter(src13_typeWrapper);
//        fieldEditors.put("src13", new FieldEditor(this.src13Value(object), new BeanFieldConverter(this, src13_fieldWrapper.getField(), src13_fieldWrapper.getAutoBind(), src13_typeWrapper, src13_resolver)));
//        super.addValidator(new Validator() {
//            final ExpressionParser parser = new SpelExpressionParser();
//            public void validate(Object t, ValidationErrors errors) {
//                Expression exps = parser.parseExpression("src2 > 600");
//                Boolean exprs = exps.getValue(context, Boolean.class);
//                if (!Objects.equals(exprs, Boolean.TRUE)) {
//                    errors.collectError("src2", "src2.error");
//                }
//            }
//        });
//
//        BeanFieldWrapper src2_fieldWrapper = BeanClassWrapper.forClass(cn.autobind.core.example.Target.class).getField("src2");
//        FieldTypeWrapper src2_typeWrapper = TypeWrappers.getFieldType(src2_fieldWrapper.getField(), getTarget().getClass(), super.variableContext);
//        ResolvableConverter src2_resolver = ResolvableConverters.getConverter(src2_typeWrapper);
//        fieldEditors.put("src2", new FieldEditor(this.src2Value(object), new BeanFieldConverter(this, src2_fieldWrapper.getField(), src2_fieldWrapper.getAutoBind(), src2_typeWrapper, src2_resolver)));
//        BeanFieldWrapper target13_fieldWrapper = BeanClassWrapper.forClass(cn.autobind.core.example.Target.class).getField("target13");
//        FieldTypeWrapper target13_typeWrapper = TypeWrappers.getFieldType(target13_fieldWrapper.getField(), getTarget().getClass(), super.variableContext);
//        ResolvableConverter target13_resolver = ResolvableConverters.getConverter(target13_typeWrapper);
//        fieldEditors.put("target13", new FieldEditor(this.target13Value(object), new BeanFieldConverter(this, target13_fieldWrapper.getField(), target13_fieldWrapper.getAutoBind(), target13_typeWrapper, target13_resolver)));
//        BeanFieldWrapper target14_fieldWrapper = BeanClassWrapper.forClass(cn.autobind.core.example.Target.class).getField("target14");
//        FieldTypeWrapper target14_typeWrapper = TypeWrappers.getFieldType(target14_fieldWrapper.getField(), getTarget().getClass(), super.variableContext);
//        ResolvableConverter target14_resolver = ResolvableConverters.getConverter(target14_typeWrapper);
//        fieldEditors.put("target14", new FieldEditor(this.target14Value(object), new BeanFieldConverter(this, target14_fieldWrapper.getField(), target14_fieldWrapper.getAutoBind(), target14_typeWrapper, target14_resolver)));
//        super.addGlobalValidator(validator);
//        bind();
//    }
//
//}
