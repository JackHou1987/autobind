package cn.autobind.api.pojo.generic;

import cn.autobind.api.pojo.basic.TargetDeep;

import java.time.LocalDate;
import java.util.Date;

/**
 * @author houqq
 * @version 1.0.0
 * @description
 * @date 2026/01/17
 */
public class TargetWithGeneric<T> {

    private Long id;

    private String name;

    private Integer age;

    private T generic;

    public T getGeneric() {
        return generic;
    }

    public void setGeneric(T generic) {
        this.generic = generic;
    }

    public Long getId() {
        return id;
    }

    public void setId(Long id) {
        this.id = id;
    }

    public String getName() {
        return name;
    }

    public void setName(String name) {
        this.name = name;
    }

    public Integer getAge() {
        return age;
    }

    public void setAge(Integer age) {
        this.age = age;
    }

    public static class TargetWithGenericSub<E, D, F> {

        private D arrays;

        private E name;

        private String desc;

        private F object;

        public String getDesc() {
            return desc;
        }

        public void setDesc(String desc) {
            this.desc = desc;
        }

        public E getName() {
            return name;
        }

        public void setName(E name) {
            this.name = name;
        }

        public D getArrays() {
            return arrays;
        }

        public void setArrays(D arrays) {
            this.arrays = arrays;
        }

        public F getObject() {
            return object;
        }

        public void setObject(F object) {
            this.object = object;
        }
    }
}
