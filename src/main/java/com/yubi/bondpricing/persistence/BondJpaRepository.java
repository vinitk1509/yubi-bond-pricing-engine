package com.yubi.bondpricing.persistence;

import org.springframework.data.jpa.repository.JpaRepository;

public interface BondJpaRepository extends JpaRepository<BondEntity, String> {
}
