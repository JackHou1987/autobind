package cn.autobind.api.pojo.basic;


import java.util.Date;

/**
 * @author houqq
 * @version 1.0.0
 * @description
 * @date 2026/01/17
 */
public class Source {

    private Long id;

    private String name;

    private Integer age;

    private Date birthday;

    private String updateTime;

    private String createDate;

    private String mapKey;

//    private SourceDeep deep;

    public Source(Long id, String name, Integer age) {
        this.id = id;
        this.name = name;
        this.age = age;
    }

    public Source() {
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

    public Date getBirthday() {
        return birthday;
    }

    public void setBirthday(Date birthday) {
        this.birthday = birthday;
    }

    public String getUpdateTime() {
        return updateTime;
    }

    public void setUpdateTime(String updateTime) {
        this.updateTime = updateTime;
    }

    public String getCreateDate() {
        return createDate;
    }

    public void setCreateDate(String createDate) {
        this.createDate = createDate;
    }

    public String getMapKey() {
        return mapKey;
    }

    public void setMapKey(String mapKey) {
        this.mapKey = mapKey;
    }

//    public SourceDeep getDeep() {
//        return deep;
//    }
//
//    public void setDeep(SourceDeep deep) {
//        this.deep = deep;
//    }
}
