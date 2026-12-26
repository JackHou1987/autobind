package cn.autobind.core.bean.field;


import cn.autobind.core.bean.BeanClass;
import cn.autobind.core.bean.BeanField;
import cn.autobind.core.utils.ServiceLoaderUtils;

import java.lang.reflect.Field;
import java.util.ArrayList;
import java.util.List;

/**
 * {@link BeanFieldFactory} 注册表：ServiceLoader 懒加载外部模块注册的字段工厂。
 *
 * <p>懒加载（首次 create 时加载并缓存）而非静态块：确保 integrations 等外部模块
 * 在注册表初始化前已就绪于 classpath。无工厂注册时回退默认 {@code AutoBindFieldImpl}，
 * core 单独使用时行为不变。</p>
 *
 * @author houqq
 * @version 1.0.0
 */
public final class BeanFieldFactoryRegistry {

    private static volatile List<BeanFieldFactory> factories;

    private BeanFieldFactoryRegistry() {
    }

    /**
     * 创建字段的 BeanField 实现：按注册顺序取首个 {@code supports} 命中的工厂；
     * 无命中回退默认 {@link AutoBindFieldImpl}（@AutoBindField / 无注解字段）。
     *
     * @param field     目标字段
     * @param beanClass 字段所属 BeanClass
     * @param beanType  字段是否为 bean 类型
     * @return BeanField 实现
     */
    public static BeanField create(Field field, BeanClass beanClass, boolean beanType) {
        List<BeanFieldFactory> registered = factories();
        for (BeanFieldFactory factory : registered) {
            try {
                if (factory.supports(field)) {
                    return factory.create(field, beanClass, beanType);
                }
            } catch (Exception ignored) {
                // 单个工厂异常不阻断其余工厂与默认回退
            }
        }
        return new AutoBindFieldImpl(field, beanClass, beanType);
    }

    private static List<BeanFieldFactory> factories() {
        List<BeanFieldFactory> result = factories;
        if (result == null) {
            synchronized (BeanFieldFactoryRegistry.class) {
                result = factories;
                if (result == null) {
                    List<BeanFieldFactory> loaded = new ArrayList<>(ServiceLoaderUtils.loadClass(BeanFieldFactory.class));
                    result = loaded;
                    factories = loaded;
                }
            }
        }
        return result;
    }
}