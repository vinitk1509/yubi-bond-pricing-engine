package com.yubi.bondpricing.service;

import com.yubi.bondpricing.domain.Bond;
import com.yubi.bondpricing.domain.DomainValidationException;
import com.yubi.bondpricing.persistence.BondEntity;
import com.yubi.bondpricing.persistence.BondJpaRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class BondService {

    private final BondJpaRepository bondRepository;

    public BondService(BondJpaRepository bondRepository) {
        this.bondRepository = bondRepository;
    }

    @Transactional
    public Bond createBond(Bond bond) {
        if (bondRepository.existsById(bond.bondId())) {
            throw new DomainValidationException("Bond already exists with bondId: " + bond.bondId());
        }
        return bondRepository.save(BondEntity.fromDomain(bond)).toDomain();
    }

    @Transactional(readOnly = true)
    public Bond getBond(String bondId) {
        return bondRepository.findById(bondId)
                .map(BondEntity::toDomain)
                .orElseThrow(() -> new ResourceNotFoundException("Bond not found: " + bondId));
    }
}
