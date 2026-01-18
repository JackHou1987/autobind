package cn.autobind.core.type;

import java.lang.reflect.Field;
import java.lang.reflect.Method;
import java.util.Arrays;
import java.util.HashMap;
import java.util.Map;
import java.util.stream.Collectors;

import cn.autobind.core.AutoBindField;

import com.google.common.base.Strings;



/**
 * @ClassName: FieldDesc
 * @Description: TODO
 * @author houqq
 * @date: 2025年7月1日
 *
 */
public class BeanFieldWrapper {

    private final Field field;

    private final AutoBindField autoBind;

    private final Method writeMethod;

    private final Method readMethod;

    private final String recvFieldName;

    private final String[] sendFieldName;

    /**
     * declaring class
     */
    private final BeanClassWrapper beanClassWrapper;

    public BeanFieldWrapper(BeanClassWrapper beanClassWrapper, Field field, Method getterMethod, Method setterMethod) {
        if (field == null || getterMethod == null || setterMethod == null || beanClassWrapper == null) {
            throw new IllegalArgumentException("field or property desc can not be null");
        }
        this.beanClassWrapper = beanClassWrapper;
        this.field = field;
        this.autoBind = field.getAnnotation(AutoBindField.class);
        readMethod = getterMethod;
        writeMethod = setterMethod;
        if (autoBind != null) {
            if (!Strings.isNullOrEmpty(autoBind.recvFieldName())) {
                recvFieldName = autoBind.recvFieldName();
            } else {
                recvFieldName = field.getName();
            }
            if (autoBind.sendFieldName() != null && autoBind.sendFieldName().length != 0) {
                sendFieldName = new String[autoBind.sendFieldName().length];
                System.arraycopy(autoBind.sendFieldName(), 0, sendFieldName, 0, autoBind.sendFieldName().length);
            } else {
                sendFieldName = new String[] {field.getName()};
            }
        } else {
            recvFieldName = field.getName();
            sendFieldName = new String[] {field.getName()};
        }
    }

    public Field getField() {
        return field;
    }

    public AutoBindField getAutoBind() {
        return autoBind;
    }

    public Method getWriteMethod() {
        return writeMethod;
    }

    public Method getReadMethod() {
        return readMethod;
    }

    public String getRecvFieldName() {
        return recvFieldName;
    }

    public String[] getSendFieldName() {
        return sendFieldName;
    }

    public Map<String, BeanFieldWrapper> getSendFieldNameMap() {
        if (sendFieldName == null || sendFieldName.length == 0) {
            return new HashMap<>();
        } else {
            return Arrays.stream(sendFieldName).collect(Collectors.toMap((value) -> value, (value) -> {return this;}));
        }
    }
    public BeanClassWrapper getClassWrapper() {
        return beanClassWrapper;
    }

    public Class<?> getFieldType() {
        return this.field.getType();
    }

    public String getFieldName() {
        return this.field.getName();
    }

}
