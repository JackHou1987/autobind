package cn.autobind.core.config;


import cn.autobind.core.ResolveConfig;
import cn.autobind.core.bean.BeanField;
import cn.autobind.core.utils.ServiceLoaderUtils;

import java.util.ArrayList;
import java.util.List;

/**
 * {@link BeanFieldConfigMerger} 注册表：ServiceLoader 懒加载外部模块注册的配置合并器。
 *
 * <p>懒加载（首次 mergeIfSupported 时加载并缓存）而非静态块：确保 integrations 等外部模块
 * 在注册表初始化前已就绪于 classpath。无 merger 注册时 {@code mergeIfSupported} 返回 null，
 * 调用方回退默认合并路径，core 单独使用时行为不变。</p>
 *
 * @author houqq
 * @version 1.0.0
 */
public final class BeanFieldConfigMergerRegistry {

    private static volatile List<BeanFieldConfigMerger> mergers;

    private BeanFieldConfigMergerRegistry() {
    }

    /**
     * 尝试用注册的配置合并器合并字段配置：按注册顺序取首个 {@code supports} 命中的 merger。
     *
     * @param globalConfig 全局配置（不可为 null）
     * @param beanField    目标字段
     * @return 合并后的字段级配置；无 merger 命中时返回 null（调用方回退默认路径）
     */
    public static ResolveConfig mergeIfSupported(ResolveConfig globalConfig, BeanField beanField) {
        for (BeanFieldConfigMerger merger : mergers()) {
            try {
                if (merger.supports(beanField)) {
                    return merger.merge(globalConfig, beanField);
                }
            } catch (Exception ignored) {
                // 单个 merger 异常不阻断其余 merger 与默认回退
            }
        }
        return null;
    }

    private static List<BeanFieldConfigMerger> mergers() {
        List<BeanFieldConfigMerger> result = mergers;
        if (result == null) {
            synchronized (BeanFieldConfigMergerRegistry.class) {
                result = mergers;
                if (result == null) {
                    List<BeanFieldConfigMerger> loaded = new ArrayList<>(ServiceLoaderUtils.loadClass(BeanFieldConfigMerger.class));
                    result = loaded;
                    mergers = loaded;
                }
            }
        }
        return result;
    }
}