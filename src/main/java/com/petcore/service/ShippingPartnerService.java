package com.petcore.service;

import com.petcore.entity.ShippingPartner;
import com.petcore.exception.ResourceNotFoundException;
import com.petcore.repository.ShippingPartnerRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Service
@RequiredArgsConstructor
public class ShippingPartnerService {

    private final ShippingPartnerRepository shippingPartnerRepository;

    public List<ShippingPartner> getAll() {
        return shippingPartnerRepository.findAll();
    }

    public ShippingPartner getById(Long id) {
        return shippingPartnerRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("ShippingPartner", id));
    }

    @Transactional
    public ShippingPartner create(ShippingPartner partner) {
        return shippingPartnerRepository.save(partner);
    }

    @Transactional
    public ShippingPartner update(Long id, ShippingPartner updated) {
        ShippingPartner partner = shippingPartnerRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("ShippingPartner", id));
        partner.setName(updated.getName());
        partner.setContactPhone(updated.getContactPhone());
        partner.setStatus(updated.getStatus());
        return shippingPartnerRepository.save(partner);
    }

    @Transactional
    public void delete(Long id) {
        ShippingPartner partner = shippingPartnerRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("ShippingPartner", id));
        shippingPartnerRepository.delete(partner);
    }
}
