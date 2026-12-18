package com.petcore.service;

import com.petcore.entity.CareSchedule;
import com.petcore.entity.Pet;
import com.petcore.exception.ResourceNotFoundException;
import com.petcore.repository.CareScheduleRepository;
import com.petcore.repository.PetRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

@Service
@RequiredArgsConstructor
public class CareScheduleService {

    private final CareScheduleRepository careScheduleRepository;
    private final PetRepository petRepository;
    private final EmailService emailService;

    public List<CareSchedule> getSchedulesByPet(Long petId) {
        return careScheduleRepository.findByPetPetId(petId);
    }

    public List<CareSchedule> getAllSchedules() {
        return careScheduleRepository.findAll();
    }

    public List<CareSchedule> getSchedulesByUser(Long userId) {
        List<Pet> pets = petRepository.findByUserUserIdAndIsDeletedFalse(userId);
        List<CareSchedule> schedules = new ArrayList<>();
        for (Pet pet : pets) {
            schedules.addAll(careScheduleRepository.findByPetPetId(pet.getPetId()));
        }
        return schedules;
    }

    @Transactional
    public CareSchedule createSchedule(CareSchedule req, Long userId) {
        if (req.getPet() == null || req.getPet().getPetId() == null) {
            throw new IllegalArgumentException("Thú cưng không được để trống");
        }
        Pet pet = petRepository.findById(req.getPet().getPetId())
                .orElseThrow(() -> new ResourceNotFoundException("Pet", req.getPet().getPetId()));
        if (!pet.getUser().getUserId().equals(userId)) {
            throw new SecurityException("Không có quyền tạo lịch cho thú cưng này");
        }
        req.setStatus("PENDING");
        return careScheduleRepository.save(req);
    }

    @Transactional
    public CareSchedule updateSchedule(Long scheduleId, CareSchedule updated, Long userId) {
        CareSchedule schedule = careScheduleRepository.findById(scheduleId)
                .orElseThrow(() -> new ResourceNotFoundException("CareSchedule", scheduleId));
        if (!schedule.getPet().getUser().getUserId().equals(userId)) {
            throw new SecurityException("Không có quyền cập nhật lịch này");
        }
        schedule.setType(updated.getType());
        schedule.setTitle(updated.getTitle());
        schedule.setScheduledDate(updated.getScheduledDate());
        schedule.setNotes(updated.getNotes());
        if (updated.getPet() != null && updated.getPet().getPetId() != null) {
            schedule.setPet(petRepository.getReferenceById(updated.getPet().getPetId()));
        }
        return careScheduleRepository.save(schedule);
    }

    @Transactional
    public void deleteSchedule(Long scheduleId, Long userId) {
        CareSchedule schedule = careScheduleRepository.findById(scheduleId)
                .orElseThrow(() -> new ResourceNotFoundException("CareSchedule", scheduleId));
        if (!schedule.getPet().getUser().getUserId().equals(userId)) {
            throw new SecurityException("Không có quyền xóa lịch này");
        }
        careScheduleRepository.delete(schedule);
    }

    @Transactional
    public void updateStatus(Long scheduleId, String status, Long userId) {
        CareSchedule schedule = careScheduleRepository.findById(scheduleId)
                .orElseThrow(() -> new ResourceNotFoundException("CareSchedule", scheduleId));
        if (!schedule.getPet().getUser().getUserId().equals(userId)) {
            throw new SecurityException("Không có quyền cập nhật lịch này");
        }
        schedule.setStatus(status);
        if ("DONE".equals(status)) {
            schedule.setReminderSentAt(LocalDateTime.now());
        }
        careScheduleRepository.save(schedule);
    }

    @Transactional
    public int generateSchedulesForPet(Long petId, Long userId) {
        Pet pet = petRepository.findById(petId)
                .orElseThrow(() -> new ResourceNotFoundException("Pet", petId));
        if (!pet.getUser().getUserId().equals(userId)) {
            throw new SecurityException("Không có quyền tạo lịch cho thú cưng này");
        }
        if (pet.getDateOfBirth() == null) {
            throw new IllegalArgumentException("Thú cưng chưa có ngày sinh, không thể tạo lịch tự động");
        }

        List<CareSchedule> existing = careScheduleRepository.findByPetPetId(petId);
        long pendingCount = existing.stream().filter(s -> "PENDING".equals(s.getStatus())).count();
        if (pendingCount > 0) {
            return 0;
        }

        LocalDate birth = pet.getDateOfBirth();
        boolean isDog = "DOG".equals(pet.getSpecies());
        LocalDate today = LocalDate.now();
        long ageMonths = java.time.temporal.ChronoUnit.MONTHS.between(birth, today);
        int count = 0;

        if (ageMonths <= 6) {
            if (isDog) {
                count += createScheduleIfFuture(pet, "VACCINE", "Tiêm 5in1/7in1 mũi 1", birth.plusWeeks(6), "Mũi đầu tiên");
                count += createScheduleIfFuture(pet, "VACCINE", "Tiêm 5in1/7in1 mũi 2", birth.plusWeeks(10), "Mũi nhắc lại");
                count += createScheduleIfFuture(pet, "VACCINE", "Tiêm 5in1/7in1 mũi 3 + Dại", birth.plusWeeks(14), "Mũi cuối + phòng dại");
            } else {
                count += createScheduleIfFuture(pet, "VACCINE", "Tiêm 3in1/4in1 mũi 1", birth.plusWeeks(8), "Mũi đầu tiên");
                count += createScheduleIfFuture(pet, "VACCINE", "Tiêm 3in1/4in1 mũi 2", birth.plusWeeks(12), "Mũi nhắc lại");
                count += createScheduleIfFuture(pet, "VACCINE", "Tiêm 3in1/4in1 mũi 3 + Dại", birth.plusWeeks(16), "Mũi cuối + phòng dại");
            }
            count += createScheduleIfFuture(pet, "DEWORM", "Tẩy giun lần 1", birth.plusWeeks(2), "Bắt đầu tẩy giun từ 2 tuần tuổi");
            count += createScheduleIfFuture(pet, "DEWORM", "Tẩy giun lần 2", birth.plusWeeks(4), "Tẩy giun định kỳ");
            count += createScheduleIfFuture(pet, "DEWORM", "Tẩy giun lần 3", birth.plusWeeks(6), "Tẩy giun định kỳ");
            count += createScheduleIfFuture(pet, "DEWORM", "Tẩy giun định kỳ 3 tháng/lần", birth.plusWeeks(8), "Cứ 3 tháng tẩy giun 1 lần");
        } else {
            LocalDate nextBooster = today.withYear(today.getYear() + 1).withMonth(birth.getMonthValue()).withDayOfMonth(birth.getDayOfMonth());
            if (nextBooster.isBefore(today)) {
                nextBooster = nextBooster.plusYears(1);
            }
            count += createScheduleIfFuture(pet, "VACCINE", isDog ? "Nhắc lại vắc xin 5in1/7in1 hàng năm" : "Nhắc lại vắc xin 3in1/4in1 hàng năm", nextBooster, "Tiêm nhắc mỗi năm");

            LocalDate nextDeworm = today;
            while (nextDeworm.isBefore(today) || nextDeworm.isEqual(today)) {
                nextDeworm = nextDeworm.plusMonths(3);
            }
            count += createScheduleIfFuture(pet, "DEWORM", "Tẩy giun định kỳ 3 tháng/lần", nextDeworm, "Cứ 3 tháng tẩy giun 1 lần");
        }

        return count;
    }

    private int createScheduleIfFuture(Pet pet, String type, String title, LocalDate date, String notes) {
        if (date.isBefore(LocalDate.now())) return 0;
        CareSchedule s = new CareSchedule();
        s.setPet(pet);
        s.setType(type);
        s.setTitle(title);
        s.setScheduledDate(date);
        s.setNotes(notes);
        s.setStatus("PENDING");
        careScheduleRepository.save(s);
        return 1;
    }

    @Transactional
    public void checkOverdue() {
        List<CareSchedule> pending = careScheduleRepository
                .findByStatusAndScheduledDateBefore("PENDING", LocalDate.now());
        for (CareSchedule s : pending) {
            s.setStatus("OVERDUE");
            careScheduleRepository.save(s);
        }
    }

    @Transactional
    public void sendReminders() {
        LocalDate threeDaysFromNow = LocalDate.now().plusDays(3);
        List<CareSchedule> upcoming = careScheduleRepository
                .findByScheduledDateAndStatus(threeDaysFromNow, "PENDING");
        for (CareSchedule s : upcoming) {
            Pet pet = s.getPet();
            if (pet != null && pet.getUser() != null && pet.getUser().getEmail() != null) {
                String subject = "Nhắc nhở lịch chăm sóc thú cưng";
                String body = "Xin chào " + pet.getUser().getFullName() + ",\n\n"
                        + "Đây là lời nhắc về lịch chăm sóc cho thú cưng " + pet.getName() + ":\n"
                        + "- Loại: " + s.getType() + "\n"
                        + "- Tiêu đề: " + s.getTitle() + "\n"
                        + "- Ngày dự kiến: " + s.getScheduledDate() + "\n"
                        + "- Ghi chú: " + (s.getNotes() != null ? s.getNotes() : "Không có") + "\n\n"
                        + "Vui lòng thực hiện đúng lịch để đảm bảo sức khỏe cho thú cưng của bạn.\n"
                        + "Trân trọng,\nPetCore Team";
                emailService.sendEmail(pet.getUser().getEmail(), subject, body);
                s.setReminderSentAt(LocalDateTime.now());
                careScheduleRepository.save(s);
            }
        }
    }
}
