
package com.example.demo.dto;

public class LeadDateSummaryDTO {

    private String key;
    private String label;
    private Long count;

    public LeadDateSummaryDTO() {
    }

    public LeadDateSummaryDTO(String key, String label, Long count) {
        this.key = key;
        this.label = label;
        this.count = count;
    }

    public String getKey() {
        return key;
    }

    public void setKey(String key) {
        this.key = key;
    }

    public String getLabel() {
        return label;
    }

    public void setLabel(String label) {
        this.label = label;
    }

    public Long getCount() {
        return count;
    }

    public void setCount(Long count) {
        this.count = count;
    }
}
