package cn.autobind.example.pojo.basic;

import java.time.LocalDate;
import java.util.Date;

/**
 * @author houqq
 * @version 1.0.0
 * @description
 * @date 2026/01/17
 */
public class Target {

    private Long id;

    private String name;

    private Integer age;

    private String birthday;

    private Date updateTime;

    private LocalDate createDate;

    private TargetDeep source;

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

    public String getBirthday() {
        return birthday;
    }

    public void setBirthday(String birthday) {
        this.birthday = birthday;
    }

    public Date getUpdateTime() {
        return updateTime;
    }

    public void setUpdateTime(Date updateTime) {
        this.updateTime = updateTime;
    }

    public LocalDate getCreateDate() {
        return createDate;
    }

    public void setCreateDate(LocalDate createDate) {
        this.createDate = createDate;
    }

    public TargetDeep getSource() {
        return source;
    }

    public void setSource(TargetDeep source) {
        this.source = source;
    }
}
