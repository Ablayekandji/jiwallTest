package com.example.jiwalltest.observation.services;

import com.example.jiwalltest.observation.dtos.ObservationResponse;
import com.example.jiwalltest.observation.dtos.ProposalDto;
import com.example.jiwalltest.observation.entities.Observation;
import com.example.jiwalltest.observation.entities.Proposal;
import org.springframework.stereotype.Service;

@Service
public class ObservationMapper {

    public ObservationResponse toResponse(
            Observation observation,
            Proposal proposal,
            boolean exposePossiblyRelatedProblem
    ) {
        Long possiblyRelatedProblemId = exposePossiblyRelatedProblem
                ? observation.getPossiblyRelatedProblemId()
                : null;
        return new ObservationResponse(
                observation.getId(),
                observation.getRawText(),
                observation.getAuthorId(),
                observation.getObservedAt(),
                observation.getReceivedAt(),
                observation.getProcessingStatus(),
                observation.getProblemId(),
                observation.getClarificationQuestion(),
                possiblyRelatedProblemId,
                toProposalDto(proposal)
        );
    }

    public ProposalDto toProposalDto(Proposal proposal) {
        if (proposal == null) {
            return null;
        }
        return new ProposalDto(
                proposal.getProvider(),
                proposal.getModel(),
                proposal.getProjectCode(),
                proposal.getLotCode(),
                proposal.getRoom(),
                proposal.getProblemNature(),
                proposal.getDescribedAction(),
                proposal.getProposedActionType(),
                proposal.getCreatedAt()
        );
    }
}
