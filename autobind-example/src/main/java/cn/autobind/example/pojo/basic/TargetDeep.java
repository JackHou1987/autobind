package cn.autobind.example.pojo.basic;

/**
 * @author houqq
 * @version 1.0.0
 * @description
 * @date 2026/01/18
 */
public class TargetDeep {

    private Long id;

    private String name;

    private Integer age;

    private String mapKey;

    private Target source;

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

    public String getMapKey() {
        return mapKey;
    }

    public void setMapKey(String mapKey) {
        this.mapKey = mapKey;
    }

    public Target getSource() {
        return source;
    }

    public void setSource(Target source) {
        this.source = source;
    }
}
