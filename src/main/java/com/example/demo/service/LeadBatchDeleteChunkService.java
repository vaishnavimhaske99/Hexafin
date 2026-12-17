
package com.example.demo.service;

import java.util.List;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;

@Service
public class LeadBatchDeleteChunkService {

    private final LeadService leadService;

    public LeadBatchDeleteChunkService(LeadService leadService) {
        this.leadService = leadService;
    }

    @Transactional(propagation = Propagation.REQUIRES_NEW)
    public int deleteChunk(List<Long> leadIds) {

        if (leadIds == null || leadIds.isEmpty()) {
            return 0;
        }

        for (Long leadId : leadIds) {
            leadService.deleteLead(leadId);
        }

        return leadIds.size();
    }
}
