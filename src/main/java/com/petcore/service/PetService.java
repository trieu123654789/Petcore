package com.petcore.service;

import com.petcore.dto.request.PetRequest;
import com.petcore.entity.CareSchedule;
import com.petcore.entity.Pet;
import com.petcore.entity.WeightHistory;
import com.petcore.exception.ResourceNotFoundException;
import com.petcore.repository.CareScheduleRepository;
import com.petcore.repository.PetRepository;
import com.petcore.repository.UserRepository;
import com.petcore.repository.WeightHistoryRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;

@Service
@RequiredArgsConstructor
public class PetService {

    private final PetRepository petRepository;
    private final WeightHistoryRepository weightHistoryRepository;
    private final UserRepository userRepository;
    private final CareScheduleRepository careScheduleRepository;

    public List<Pet> getPetsByUser(Long userId) {
        return petRepository.findByUserUserIdAndIsDeletedFalse(userId);
    }

    public Pet getPetById(Long petId) {
        return petRepository.findByPetIdAndIsDeletedFalse(petId)
                .orElseThrow(() -> new ResourceNotFoundException("Pet", petId));
    }

    @Transactional
    public Pet createPet(Long userId, PetRequest req) {
        Pet pet = new Pet();
        pet.setName(req.getName());
        pet.setSpecies(req.getSpecies());
        pet.setBreed(req.getBreed());
        pet.setGender(req.getGender());
        pet.setDateOfBirth(req.getDateOfBirth());
        pet.setCurrentWeight(BigDecimal.valueOf(req.getCurrentWeight()));
        pet.setActivityLevel(req.getActivityLevel());
        pet.setHealthNote(req.getHealthNote());
        pet.setCreatedAt(LocalDateTime.now());
        pet.setUser(userRepository.getReferenceById(userId));
        pet = petRepository.save(pet);
        WeightHistory wh = new WeightHistory();
        wh.setPet(pet);
        wh.setWeight(pet.getCurrentWeight());
        wh.setRecordedAt(LocalDate.now());
        weightHistoryRepository.save(wh);
        generateDefaultSchedules(pet);
        return pet;
    }

    private void generateDefaultSchedules(Pet pet) {
        LocalDate birth = pet.getDateOfBirth();
        if (birth == null) return;
        boolean isDog = "DOG".equals(pet.getSpecies());

        if (isDog) {
            createIfFuture(pet, "VACCINE", "Tiêm 5in1/7in1 mũi 1", birth.plusWeeks(6), "Mũi đầu tiên");
            createIfFuture(pet, "VACCINE", "Tiêm 5in1/7in1 mũi 2", birth.plusWeeks(10), "Mũi nhắc lại");
            createIfFuture(pet, "VACCINE", "Tiêm 5in1/7in1 mũi 3 + Dại", birth.plusWeeks(14), "Mũi cuối + phòng dại");
            createIfFuture(pet, "VACCINE", "Nhắc lại vắc xin hàng năm", birth.plusYears(1), "Tiêm nhắc mỗi năm");
        } else {
            createIfFuture(pet, "VACCINE", "Tiêm 3in1/4in1 mũi 1", birth.plusWeeks(8), "Mũi đầu tiên");
            createIfFuture(pet, "VACCINE", "Tiêm 3in1/4in1 mũi 2", birth.plusWeeks(12), "Mũi nhắc lại");
            createIfFuture(pet, "VACCINE", "Tiêm 3in1/4in1 mũi 3 + Dại", birth.plusWeeks(16), "Mũi cuối + phòng dại");
            createIfFuture(pet, "VACCINE", "Nhắc lại vắc xin hàng năm", birth.plusYears(1), "Tiêm nhắc mỗi năm");
        }

        createIfFuture(pet, "DEWORM", "Tẩy giun lần 1", birth.plusWeeks(2), "Bắt đầu tẩy giun từ 2 tuần tuổi");
        createIfFuture(pet, "DEWORM", "Tẩy giun lần 2", birth.plusWeeks(4), "Tẩy giun định kỳ");
        createIfFuture(pet, "DEWORM", "Tẩy giun lần 3", birth.plusWeeks(6), "Tẩy giun định kỳ");
        createIfFuture(pet, "DEWORM", "Tẩy giun định kỳ 3 tháng/lần", birth.plusWeeks(8), "Cứ 3 tháng tẩy giun 1 lần");
    }

    private void createIfFuture(Pet pet, String type, String title, LocalDate date, String notes) {
        if (date.isBefore(LocalDate.now())) return;
        CareSchedule s = new CareSchedule();
        s.setPet(pet);
        s.setType(type);
        s.setTitle(title);
        s.setScheduledDate(date);
        s.setNotes(notes);
        s.setStatus("PENDING");
        careScheduleRepository.save(s);
    }

    @Transactional
    public Pet updatePet(Long petId, PetRequest req) {
        Pet pet = petRepository.findByPetIdAndIsDeletedFalse(petId)
                .orElseThrow(() -> new ResourceNotFoundException("Pet", petId));
        pet.setName(req.getName());
        pet.setSpecies(req.getSpecies());
        pet.setBreed(req.getBreed());
        pet.setGender(req.getGender());
        pet.setDateOfBirth(req.getDateOfBirth());
        pet.setCurrentWeight(BigDecimal.valueOf(req.getCurrentWeight()));
        pet.setActivityLevel(req.getActivityLevel());
        pet.setHealthNote(req.getHealthNote());
        return petRepository.save(pet);
    }

    @Transactional
    public void deletePet(Long petId) {
        Pet pet = petRepository.findByPetIdAndIsDeletedFalse(petId)
                .orElseThrow(() -> new ResourceNotFoundException("Pet", petId));
        pet.setIsDeleted(true);
        petRepository.save(pet);
    }

    public List<WeightHistory> getWeightHistory(Long petId) {
        return weightHistoryRepository.findByPetPetIdOrderByRecordedAtAsc(petId);
    }

    @Transactional
    public WeightHistory addWeightRecord(Long petId, BigDecimal weight, LocalDate date) {
        Pet pet = petRepository.findByPetIdAndIsDeletedFalse(petId)
                .orElseThrow(() -> new ResourceNotFoundException("Pet", petId));
        pet.setCurrentWeight(weight);
        petRepository.save(pet);
        WeightHistory wh = new WeightHistory();
        wh.setPet(pet);
        wh.setWeight(weight);
        wh.setRecordedAt(date != null ? date : LocalDate.now());
        return weightHistoryRepository.save(wh);
    }
}
