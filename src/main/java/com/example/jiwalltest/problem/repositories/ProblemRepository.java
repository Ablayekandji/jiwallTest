package com.example.jiwalltest.problem.repositories;

import com.example.jiwalltest.problem.entities.Problem;
import com.example.jiwalltest.problem.entities.ProblemNature;
import com.example.jiwalltest.problem.entities.ProblemStatus;
import java.util.Collection;
import java.util.List;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface ProblemRepository extends JpaRepository<Problem, Long> {

    @Query("""
            select distinct p from Problem p
            left join fetch p.concernedOrganizationIds
            order by p.id asc
            """)
    List<Problem> findAllWithOrganizations();

    @Query("""
            select distinct p from Problem p
            left join fetch p.concernedOrganizationIds
            where p.projectId in :projectIds
            order by p.id asc
            """)
    List<Problem> findVisibleToInternal(@Param("projectIds") Collection<Long> projectIds);

    @Query("""
            select distinct p from Problem p
            left join fetch p.concernedOrganizationIds
            where p.projectId in :projectIds
              and :organizationId member of p.concernedOrganizationIds
            order by p.id asc
            """)
    List<Problem> findVisibleToExternal(
            @Param("projectIds") Collection<Long> projectIds,
            @Param("organizationId") Long organizationId
    );

    @Query("""
            select p from Problem p
            where p.projectId = :projectId
              and p.lotId = :lotId
              and p.status <> :resolvedStatus
              and (:room is null or lower(p.room) = lower(:room))
              and (:nature is null or p.problemNature = :nature)
              and (:organizationId is null or :organizationId in elements(p.concernedOrganizationIds))
            order by p.id asc
            """)
    List<Problem> findAttachmentCandidates(
            @Param("projectId") Long projectId,
            @Param("lotId") Long lotId,
            @Param("room") String room,
            @Param("nature") ProblemNature nature,
            @Param("organizationId") Long organizationId,
            @Param("resolvedStatus") ProblemStatus resolvedStatus
    );

    @Query("""
            select p from Problem p
            where p.projectId = :projectId
              and p.id <> :excludedProblemId
              and p.status <> :resolvedStatus
              and (:room is null or lower(p.room) = lower(:room))
              and (:nature is null or p.problemNature = :nature)
            order by p.id asc
            """)
    List<Problem> findPossibleRelatedCandidates(
            @Param("projectId") Long projectId,
            @Param("excludedProblemId") Long excludedProblemId,
            @Param("room") String room,
            @Param("nature") ProblemNature nature,
            @Param("resolvedStatus") ProblemStatus resolvedStatus
    );
}
