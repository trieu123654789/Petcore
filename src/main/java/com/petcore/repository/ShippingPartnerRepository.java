package com.petcore.repository;

import com.petcore.entity.ShippingPartner;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

@Repository
public interface ShippingPartnerRepository extends JpaRepository<ShippingPartner, Long> {
    Optional<ShippingPartner> findByName(String name);
    List<ShippingPartner> findByStatus(String status);
}
