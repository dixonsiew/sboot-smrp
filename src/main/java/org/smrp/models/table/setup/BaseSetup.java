package org.smrp.models.table.setup;

import java.time.LocalDateTime;

import org.springframework.data.annotation.Id;

import com.fasterxml.jackson.annotation.JsonProperty;

public abstract class BaseSetup {
    
    @Id 
    private Long id;
    private String code;
    private String desc;
    private String ref;

    @JsonProperty("created_by")
    private Long createdBy;

    @JsonProperty("created_date")
    private LocalDateTime createdDate;

    @JsonProperty("modified_by")
    private Long modifiedBy;

    @JsonProperty ("modified_date")
    private LocalDateTime modifiedDate;
    private Boolean deleted;

    @JsonProperty("deleted_by")
    private Long deletedBy;
    
    @JsonProperty("deleted_date")
    private LocalDateTime deletedDate;
    
    public Long getId() {
        return id;
    }
    
    public void setId(Long id) {
        this.id = id;
    }
    
    public String getCode() {
        return code;
    }
    
    public void setCode(String code) {
        this.code = code;
    }
    
    public String getDesc() {
        return desc;
    }
    
    public void setDesc(String desc) {
        this.desc = desc;
    }
    
    public String getRef() {
        return ref;
    }
    
    public void setRef(String ref) {
        this.ref = ref;
    }
    
    public Long getCreatedBy() {
        return createdBy;
    }
    
    public void setCreatedBy(Long createdBy) {
        this.createdBy = createdBy;
    }
    
    public LocalDateTime getCreatedDate() {
        return createdDate;
    }
    
    public void setCreatedDate(LocalDateTime createdDate) {
        this.createdDate = createdDate;
    }
    
    public Long getModifiedBy() {
        return modifiedBy;
    }
    
    public void setModifiedBy(Long modifiedBy) {
        this.modifiedBy = modifiedBy;
    }
    
    public LocalDateTime getModifiedDate() {
        return modifiedDate;
    }
    
    public void setModifiedDate(LocalDateTime modifiedDate) {
        this.modifiedDate = modifiedDate;
    }
    
    public Boolean getDeleted() {
        return deleted;
    }
    
    public void setDeleted(Boolean deleted) {
        this.deleted = deleted;
    }
    
    public Long getDeletedBy() {
        return deletedBy;
    }
    
    public void setDeletedBy(Long deletedBy) {
        this.deletedBy = deletedBy;
    }
    
    public LocalDateTime getDeletedDate() {
        return deletedDate;
    }
    
    public void setDeletedDate(LocalDateTime deletedDate) {
        this.deletedDate = deletedDate;
    }
}
