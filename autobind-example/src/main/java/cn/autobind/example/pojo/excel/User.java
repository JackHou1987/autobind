package cn.autobind.example.pojo.excel;

import cn.autobind.excel.AutoBindExcelField;

/**
 * @author houqq
 * @version 1.0.0
 * @description
 * @date 2026/04/04
 */
public class User {

    @AutoBindExcelField(excelName = "姓名")
    private String name;

    @AutoBindExcelField(excelName = "年龄")
    private Integer age;

    @AutoBindExcelField(excelName = "居住地")
    private String address;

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

    public String getAddress() {
        return address;
    }

    public void setAddress(String address) {
        this.address = address;
    }
}
