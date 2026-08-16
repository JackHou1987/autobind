package cn.autobind.core.bean.field;

import cn.autobind.core.bean.BeanField;
import cn.autobind.core.utils.CastUtils;
import cn.autobind.core.utils.TypeUtils;
import com.google.common.base.Strings;

/**
 * 字段调用链节点，如java bean中，有field1字段，所属为java bean1，java bean1中有field2字段
 * 则field1->field2调用链为field1.getField1().getField2()
 * @author houqq
 * @date: 2025年9月3日
 */
@Deprecated
public class BeanFieldNode {

    /**
     * 调用链当前节点
     */
    private BeanField current;

    /**
     * 调用链下一节点
     */
    private BeanFieldNode next;

    public void setNext(BeanFieldNode next) {
        this.next = next;
    }

    public BeanField getCurrent() {
        return current;
    }

    public void setCurrent(BeanField current) {
        this.current = current;
    }

    public String generateInvokeStub(String sourceObjectVarName) {
        StringBuilder body = new StringBuilder();
        if (current.getField().getType().isPrimitive()) {
            String primitiveTypeName = TypeUtils.getPrimitiveClassWrapName(current.getField().getType());
            body.append(CastUtils.format("return CastUtils.toWrap%sValue(%s.%s());", primitiveTypeName, sourceObjectVarName, current.getReadMethod().getName()));
            return body.toString();
        } else {
            body.append(CastUtils.format("if (%s == null || %s.%s() == null) {", sourceObjectVarName, sourceObjectVarName, current.getReadMethod().getName()));
            if (current.getFieldAnnotation() != null && !Strings.isNullOrEmpty(current.getDefaultValue())) {
                body.append(CastUtils.formatAndIndent2("return %s;", current.getDefaultValue()));
            } else {
                body.append(CastUtils.formatAndIndent2("return null;"));
            }
            body.append(CastUtils.format("} else {"));
            body.append(CastUtils.formatAndIndent2("%s %s = %s.%s();", TypeUtils.getCanonicalName(current.getField().getType()), sourceObjectVarName + "_" + current.getFieldName(), sourceObjectVarName, current.getReadMethod().getName()));
            if (next != null) {
                body.append(CastUtils.formatAndIndent2(next.generateInvokeStub(sourceObjectVarName + "_" + current.getFieldName())));
            } else {
                body.append(CastUtils.formatAndIndent2("return %s;", sourceObjectVarName + "_" + current.getFieldName()));
            }
            body.append(CastUtils.format("}"));
            return body.toString();
        }
    }

    public BeanFieldNode() {
    }

}
