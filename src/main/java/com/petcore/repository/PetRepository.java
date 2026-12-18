package com.petcore.repository;

import com.petcore.entity.Pet;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

@Repository
public interface PetRepository extends JpaRepository<Pet, Long> {
    List<Pet> findByUserUserIdAndIsDeletedFalse(Long userId);
    Optional<Pet> findByPetIdAndIsDeletedFalse(Long petId);
}
