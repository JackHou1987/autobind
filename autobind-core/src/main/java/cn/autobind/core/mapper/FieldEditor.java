/**
 *
 */
package cn.autobind.core.mapper;

import cn.autobind.core.bean.BeanField;
import cn.autobind.core.converter.FieldConverter;
import cn.autobind.core.exception.AutoBindException;

/**
 * @ClassName: FieldEditor
 * @Description: TODO
 * @author houqq
 * @date: 2025年11月10日
 */
public class FieldEditor<S, T> {

    private final S source;

    private final FieldConverter<S, T> fieldConverter;

    public FieldEditor(S source, FieldConverter<S, T> fieldConverter) {
        this.source = source;
        if (fieldConverter == null) {
            throw new IllegalArgumentException("can not convert source to target, converter not found");
        }
        this.fieldConverter = fieldConverter;
    }

    public void edit() {
        Object value = fieldConverter.convert(source);
        if (value == null) {
            return;
        }
        BeanField field = fieldConverter.getField();
        if (field == null) {
            throw new AutoBindException("bean bind exception: field not found");
        }
        Object target = fieldConverter.getTarget();
        if (target == null) {
            throw new AutoBindException("bean bind exception: target not found");
        }
        field.setValue(target, value);
    }

    public Object convert() {
        return fieldConverter.convert(source);
    }

}
