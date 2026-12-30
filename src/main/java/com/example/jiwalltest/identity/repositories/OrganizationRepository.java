package com.example.jiwalltest.identity.repositories;

import com.example.jiwalltest.identity.entities.Organization;
import com.example.jiwalltest.identity.entities.OrganizationType;
import com.example.jiwalltest.identity.entities.Trade;
import java.util.Collection;
import java.util.List;
import org.springframework.data.jpa.repository.JpaRepository;

public interface OrganizationRepository extends JpaRepository<Organization, Long> {

    List<Organization> findByIdInAndTypeAndTrade(
            Collection<Long> ids,
            OrganizationType type,
            Trade trade
    );
}
