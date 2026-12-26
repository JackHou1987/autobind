package cn.autobind.core.config;


import cn.autobind.core.ResolveConfig;
import cn.autobind.core.bean.BeanField;

/**
 * Bean 字段配置合并扩展点（SPI）。
 *
 * <p>core 的 {@link ResolveConfigs#create} 默认用 {@code AutoBindFieldResolveConfig.merge}
 * 识别 {@code @AutoBindField} 合并字段级配置。对于 core 无法识别的注解（如 integrations 模块的
 * {@code @AutoBindExcelField}——core 不能依赖 integrations），由外部模块通过 ServiceLoader 注册
 * 本接口实现，在 {@code supports} 命中时提供注解专属的配置合并（如 dateFormat/scale/decimalFormat）。</p>
 *
 * <p>注册方式：实现本接口 + {@code META-INF/services/cn.autobind.core.config.BeanFieldConfigMerger}
 * 声明实现类全名。</p>
 *
 * @author houqq
 * @version 1.0.0
 */
public interface BeanFieldConfigMerger {

    /**
     * 是否支持合并该字段的配置（字段携带本 merger 能识别的注解）。
     * 多个 merger 都支持时按 ServiceLoader 加载顺序取首个命中。
     *
     * @param beanField 目标字段
     * @return 是否支持
     */
    boolean supports(BeanField beanField);

    /**
     * 合并全局配置与字段注解，返回字段级配置。
     * 调用前提：{@link #supports(BeanField)} 已返回 true。
     *
     * @param globalConfig  全局配置（不可为 null）
     * @param beanField     目标字段
     * @return 合并后的字段级配置
     */
    ResolveConfig merge(ResolveConfig globalConfig, BeanField beanField);
}