package cn.autobind.core.bean.field;


import cn.autobind.core.bean.BeanClass;
import cn.autobind.core.bean.BeanField;

import java.lang.reflect.Field;

/**
 * Bean 字段实现工厂扩展点（SPI）。
 *
 * <p>core 的 {@link BeanFields} 默认创建 {@code AutoBindFieldImpl}（识别 {@code @AutoBindField}）。
 * 对于 core 无法识别的注解（如 integrations 模块的 {@code @AutoBindExcelField}——core 不能依赖
 * integrations），由外部模块通过 ServiceLoader 注册本接口实现，在 {@code supports} 命中时
 * 提供注解专属的 {@link BeanField} 实现（如 excelName 列名映射）。</p>
 *
 * <p>注册方式：实现本接口 + {@code META-INF/services/cn.autobind.core.bean.field.BeanFieldFactory}
 * 声明实现类全名，与 {@code ConverterProvider} 的 SPI Converter 加载模式一致。</p>
 *
 * @author houqq
 * @version 1.0.0
 */
public interface BeanFieldFactory {

    /**
     * 是否支持处理该字段（字段携带本工厂能识别的注解且未被 ignore）。
     * 多个工厂都支持时按 ServiceLoader 加载顺序取首个命中。
     *
     * @param field 目标字段
     * @return 是否支持
     */
    boolean supports(Field field);

    /**
     * 创建注解专属的 BeanField 实现。
     * 调用前提：{@link #supports(Field)} 已返回 true。
     *
     * @param field     目标字段
     * @param beanClass 字段所属 BeanClass
     * @param beanType  字段是否为 bean 类型
     * @return BeanField 实现
     */
    BeanField create(Field field, BeanClass beanClass, boolean beanType);
}