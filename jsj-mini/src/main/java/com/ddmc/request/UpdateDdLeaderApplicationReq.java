package com.ddmc.request;

import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;
import lombok.ToString;
import org.springframework.format.annotation.DateTimeFormat;
import com.fasterxml.jackson.annotation.JsonFormat;
import java.io.Serializable;
import java.util.Date;
import java.util.List;
import com.fasterxml.jackson.databind.annotation.JsonSerialize;
import com.fasterxml.jackson.databind.ser.std.ToStringSerializer;

/**
 *
 * @author 
 * @since 2026-12-25
 */
@Getter
@Setter
@ToString
@NoArgsConstructor
public class UpdateDdLeaderApplicationReq implements Serializable {
        //表字段
        @JsonSerialize(using = ToStringSerializer.class)
        private Long id;

        @JsonSerialize(using = ToStringSerializer.class)
        private Long userId;

        private String applicantName;

        private String phone;

        private String pointName;

        private String province;

        private String city;

        private String district;

        private String address;

        private String applyRemark;

        private Integer auditStatus;

        @JsonSerialize(using = ToStringSerializer.class)
        private Long auditBy;

        @DateTimeFormat(pattern = "yyyy-MM-dd HH:mm:ss")
        @JsonFormat(pattern = "yyyy-MM-dd HH:mm:ss", timezone = "GMT+8")
        private Date auditTime;

        private String auditRemark;

        @JsonSerialize(using = ToStringSerializer.class)
        private Long leaderId;

        @JsonSerialize(using = ToStringSerializer.class)
        private Long pickupPointId;

        @JsonSerialize(using = ToStringSerializer.class)
        private Long createBy;

        @JsonSerialize(using = ToStringSerializer.class)
        private Long updateBy;

        @DateTimeFormat(pattern = "yyyy-MM-dd HH:mm:ss")
        @JsonFormat(pattern = "yyyy-MM-dd HH:mm:ss", timezone = "GMT+8")
        private Date createTime;

        @DateTimeFormat(pattern = "yyyy-MM-dd HH:mm:ss")
        @JsonFormat(pattern = "yyyy-MM-dd HH:mm:ss", timezone = "GMT+8")
        private Date updateTime;

        private Integer isDelete;

        //=====================自定义字段=====================

        //id
        private List<String> idList;
}
