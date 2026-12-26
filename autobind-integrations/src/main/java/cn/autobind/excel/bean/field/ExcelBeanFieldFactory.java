package cn.autobind.excel.bean.field;


import cn.autobind.core.bean.BeanClass;
import cn.autobind.core.bean.BeanField;
import cn.autobind.core.bean.field.BeanFieldFactory;
import cn.autobind.excel.AutoBindExcelField;

import java.lang.reflect.Field;

/**
 * {@code @AutoBindExcelField} 字段实现工厂：经 ServiceLoader 注册到 core 的
 * {@code BeanFieldFactoryRegistry}，使 Excel 注解字段创建 {@link AutoBindExcelFieldImpl}
 * （getFieldName 返回 excelName 列名，匹配 Excel 列头）。
 *
 * <p>core 不能依赖 integrations，故字段实现分派经本工厂扩展点完成。</p>
 *
 * @author houqq
 * @version 1.0.0
 */
public class ExcelBeanFieldFactory implements BeanFieldFactory {

    @Override
    public boolean supports(Field field) {
        if (field == null) {
            return false;
        }
        AutoBindExcelField annotation = field.getAnnotation(AutoBindExcelField.class);
        // 携带 @AutoBindExcelField 且未 ignore 才支持（ignore 字段交回默认路径处理）
        return annotation != null && !annotation.ignore();
    }

    @Override
    public BeanField create(Field field, BeanClass beanClass, boolean beanType) {
        return new AutoBindExcelFieldImpl(field, beanClass, beanType);
    }
}