package com.evroute.charging.infrastructure.persistence.repository;

import com.evroute.charging.infrastructure.persistence.entity.AdministrativeAreaJpaEntity;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface AdministrativeAreaJpaRepository extends JpaRepository<AdministrativeAreaJpaEntity, Short> {

    List<AdministrativeAreaJpaEntity> findAllByOrderByCityNameAscNameAsc();

    List<AdministrativeAreaJpaEntity> findByActiveTrueOrderByCityNameAscNameAsc();

    List<AdministrativeAreaJpaEntity> findByCityNameOrderByCityNameAscNameAsc(String cityName);

    List<AdministrativeAreaJpaEntity> findByCityNameAndActiveTrueOrderByCityNameAscNameAsc(String cityName);
}
