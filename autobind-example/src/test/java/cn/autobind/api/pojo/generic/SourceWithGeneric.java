package cn.autobind.api.pojo.generic;


import cn.autobind.api.pojo.annotation.SourceWithAnnotation;
import cn.autobind.api.pojo.basic.SourceDeep;

import java.util.Date;

/**
 * @author houqq
 * @version 1.0.0
 * @description
 * @date 2026/01/17
 */

public class SourceWithGeneric {

    private Long id;

    private String name;

    private Integer age;

    private SourceWithGenericSub generic;

    public SourceWithGeneric() {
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

    public SourceWithGenericSub getGeneric() {
        return generic;
    }

    public void setGeneric(SourceWithGenericSub generic) {
        this.generic = generic;
    }

    public static class SourceWithGenericSub {

        private String name;

        private String desc;

        private Integer[] arrays;

        private SourceWithGenericSub2 object;

        public String getDesc() {
            return desc;
        }

        public void setDesc(String desc) {
            this.desc = desc;
        }

        public String getName() {
            return name;
        }

        public void setName(String name) {
            this.name = name;
        }

        public Integer[] getArrays() {
            return arrays;
        }

        public void setArrays(Integer[] arrays) {
            this.arrays = arrays;
        }

        public SourceWithGenericSub2 getObject() {
            return object;
        }

        public void setObject(SourceWithGenericSub2 object) {
            this.object = object;
        }
    }

    public static class SourceWithGenericSub2 {

        private String name;

        public String getName() {
            return name;
        }

        public void setName(String name) {
            this.name = name;
        }
    }

}
