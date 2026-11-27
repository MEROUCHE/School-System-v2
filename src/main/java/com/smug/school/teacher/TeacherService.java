package com.smug.school.teacher;

import com.smug.school.common.BadRequestException;
import com.smug.school.common.ConflictException;
import com.smug.school.common.NotFoundException;
import com.smug.school.common.PageResponse;
import com.smug.school.subject.Subject;
import com.smug.school.subject.SubjectService;
import com.smug.school.teacher.dto.TeacherMapper;
import com.smug.school.teacher.dto.TeacherRequest;
import com.smug.school.teacher.dto.TeacherResponse;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@Transactional(readOnly = true)
public class TeacherService {

    private final TeacherRepository repository;
    private final TeacherMapper mapper;
    private final SubjectService subjectService;

    public TeacherService(TeacherRepository repository, TeacherMapper mapper, SubjectService subjectService) {
        this.repository = repository;
        this.mapper = mapper;
        this.subjectService = subjectService;
    }

    public PageResponse<TeacherResponse> findAll(Long subjectId, Pageable pageable) {
        Page<TeacherResponse> page = repository.findByFilters(subjectId, pageable)
                .map(mapper::toResponse);
        return PageResponse.from(page);
    }

    public TeacherResponse findById(Long id) {
        return mapper.toResponse(getOrThrow(id));
    }

    @Transactional
    public TeacherResponse create(TeacherRequest request) {
        validateEmail(request.email(), null);
        validateMaxHours(request.maxHoursPerDay());
        Subject subject = subjectService.getOrThrow(request.subjectId());

        Teacher entity = new Teacher();
        entity.setFirstName(request.firstName().trim());
        entity.setLastName(request.lastName().trim());
        entity.setEmail(request.email() != null && !request.email().isBlank() ? request.email().trim() : null);
        entity.setSubject(subject);
        entity.setMaxHoursPerDay(request.maxHoursPerDay());

        return mapper.toResponse(repository.save(entity));
    }

    @Transactional
    public TeacherResponse update(Long id, TeacherRequest request) {
        Teacher entity = getOrThrow(id);
        validateEmail(request.email(), id);
        validateMaxHours(request.maxHoursPerDay());

        // BR-12: Changing subject is refused if teacher has assignments
        Subject newSubject = subjectService.getOrThrow(request.subjectId());
        if (!entity.getSubject().getId().equals(newSubject.getId())) {
            if (repository.hasTeachingAssignments(id)) {
                throw new ConflictException(
                        "Cannot change subject: teacher already has teaching assignments");
            }
        }

        entity.setFirstName(request.firstName().trim());
        entity.setLastName(request.lastName().trim());
        entity.setEmail(request.email() != null && !request.email().isBlank() ? request.email().trim() : null);
        entity.setSubject(newSubject);
        entity.setMaxHoursPerDay(request.maxHoursPerDay());

        return mapper.toResponse(repository.save(entity));
    }

    @Transactional
    public void delete(Long id) {
        Teacher entity = getOrThrow(id);
        repository.delete(entity);
    }

    public Teacher getOrThrow(Long id) {
        return repository.findWithSubjectById(id)
                .orElseThrow(() -> new NotFoundException("Teacher not found with id: " + id));
    }

    private void validateEmail(String email, Long excludeId) {
        if (email == null || email.isBlank()) return;
        String trimmed = email.trim();
        if (excludeId == null) {
            if (repository.existsByEmail(trimmed)) {
                throw new ConflictException("Teacher with email '" + trimmed + "' already exists");
            }
        } else {
            if (repository.existsByEmailAndIdNot(trimmed, excludeId)) {
                throw new ConflictException("Teacher with email '" + trimmed + "' already exists");
            }
        }
    }

    private void validateMaxHours(Short maxHoursPerDay) {
        if (maxHoursPerDay != null && (maxHoursPerDay < 1 || maxHoursPerDay > 7)) {
            throw new BadRequestException("Max hours per day must be between 1 and 7");
        }
    }
}
