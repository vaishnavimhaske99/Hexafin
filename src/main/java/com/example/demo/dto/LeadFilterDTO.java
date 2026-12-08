
package com.example.demo.dto;

import com.example.demo.entity.LeadStatus;
import com.example.demo.entity.LoanProductType;

public class LeadFilterDTO {

    private Long enquiryIdFrom;
    private Long enquiryIdTo;

    private String assignmentStatus;

    private Long assignedToId;
    private Long importBatchId;

    private LeadStatus status;
    private LoanProductType product;

    private String search;

    // Getters and Setters

    public Long getEnquiryIdFrom() {
        return enquiryIdFrom;
    }

    public void setEnquiryIdFrom(Long enquiryIdFrom) {
        this.enquiryIdFrom = enquiryIdFrom;
    }

    public Long getEnquiryIdTo() {
        return enquiryIdTo;
    }

    public void setEnquiryIdTo(Long enquiryIdTo) {
        this.enquiryIdTo = enquiryIdTo;
    }

    public String getAssignmentStatus() {
        return assignmentStatus;
    }

    public void setAssignmentStatus(String assignmentStatus) {
        this.assignmentStatus = assignmentStatus;
    }

    public Long getAssignedToId() {
        return assignedToId;
    }

    public void setAssignedToId(Long assignedToId) {
        this.assignedToId = assignedToId;
    }

    public Long getImportBatchId() {
        return importBatchId;
    }

    public void setImportBatchId(Long importBatchId) {
        this.importBatchId = importBatchId;
    }

    public LeadStatus getStatus() {
        return status;
    }

    public void setStatus(LeadStatus status) {
        this.status = status;
    }

    public LoanProductType getProduct() {
        return product;
    }

    public void setProduct(LoanProductType product) {
        this.product = product;
    }

    public String getSearch() {
        return search;
    }

    public void setSearch(String search) {
        this.search = search;
    }
}
