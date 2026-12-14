package com.kfp.aams.domain.codemanagement.dto;

import java.time.LocalDateTime;
import com.fasterxml.jackson.annotation.JsonProperty;
import lombok.AccessLevel;
import lombok.Data;
import lombok.Getter;
import lombok.Setter;

@Data
public class ManualDto {
    private String bun, workTime, title, workUser, updateUser, bfname, cwork;
    @Getter(AccessLevel.NONE) @Setter(AccessLevel.NONE) private String mBun;
    @Getter(AccessLevel.NONE) @Setter(AccessLevel.NONE) private String mTimeZone;
    private LocalDateTime updateDt;
    private Boolean isNew;
    private Boolean isUpdated;
    private Boolean isDeleted;
    private String rowStatus;

    @JsonProperty("mBun") public String getMBun() { return mBun; }
    @JsonProperty("mBun") public void setMBun(String value) { this.mBun = value; }
    @JsonProperty("mTimeZone") public String getMTimeZone() { return mTimeZone; }
    @JsonProperty("mTimeZone") public void setMTimeZone(String value) { this.mTimeZone = value; }
}
