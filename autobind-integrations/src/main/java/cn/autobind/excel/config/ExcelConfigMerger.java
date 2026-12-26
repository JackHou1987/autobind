package cn.autobind.excel.config;


import cn.autobind.core.ResolveConfig;
import cn.autobind.core.bean.BeanField;
import cn.autobind.core.config.BeanFieldConfigMerger;
import cn.autobind.excel.AutoBindExcelField;

/**
 * {@code @AutoBindExcelField} 配置合并器：经 ServiceLoader 注册到 core 的
 * {@code BeanFieldConfigMergerRegistry}，使 Excel 注解字段的 dateFormat/scale/decimalFormat
 * 等属性经 {@link AutoBindExcelFieldResolveConfig#merge} 合并进字段级配置。
 *
 * <p>core 不能依赖 integrations，故配置合并分派经本 merger 扩展点完成。</p>
 *
 * @author houqq
 * @version 1.0.0
 */
public class ExcelConfigMerger implements BeanFieldConfigMerger {

    @Override
    public boolean supports(BeanField beanField) {
        if (beanField == null) {
            return false;
        }
        // 字段注解类型为 @AutoBindExcelField 才支持（AutoBindExcelFieldImpl 的注解类型）
        return beanField.getFieldAnnotationType() == AutoBindExcelField.class;
    }

    @Override
    public ResolveConfig merge(ResolveConfig globalConfig, BeanField beanField) {
        return new AutoBindExcelFieldResolveConfig(globalConfig).merge(beanField);
    }
}