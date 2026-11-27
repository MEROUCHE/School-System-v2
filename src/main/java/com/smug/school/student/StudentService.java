package com.smug.school.student;

import com.smug.school.common.BadRequestException;
import com.smug.school.common.NotFoundException;
import com.smug.school.common.PageResponse;
import com.smug.school.student.dto.StudentMapper;
import com.smug.school.student.dto.StudentRequest;
import com.smug.school.student.dto.StudentResponse;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;

@Service
@Transactional(readOnly = true)
public class StudentService {

    private final StudentRepository repository;
    private final StudentMapper mapper;

    public StudentService(StudentRepository repository, StudentMapper mapper) {
        this.repository = repository;
        this.mapper = mapper;
    }

    public PageResponse<StudentResponse> findAll(String search, Pageable pageable) {
        String normalizedSearch = (search != null && !search.isBlank()) ? search.trim() : null;
        Page<StudentResponse> page = repository.search(normalizedSearch, pageable)
                .map(mapper::toResponse);
        return PageResponse.from(page);
    }

    public StudentResponse findById(Long id) {
        return mapper.toResponse(getOrThrow(id));
    }

    @Transactional
    public StudentResponse create(StudentRequest request) {
        validateBirthDate(request.birthDate());
        Student entity = new Student();
        mapper.updateEntity(entity, request);
        return mapper.toResponse(repository.save(entity));
    }

    @Transactional
    public StudentResponse update(Long id, StudentRequest request) {
        validateBirthDate(request.birthDate());
        Student entity = getOrThrow(id);
        mapper.updateEntity(entity, request);
        return mapper.toResponse(repository.save(entity));
    }

    @Transactional
    public void delete(Long id) {
        Student entity = getOrThrow(id);
        repository.delete(entity);
    }

    public Student getOrThrow(Long id) {
        return repository.findById(id)
                .orElseThrow(() -> new NotFoundException("Student not found with id: " + id));
    }

    private void validateBirthDate(LocalDate birthDate) {
        if (birthDate != null && birthDate.isAfter(LocalDate.now())) {
            throw new BadRequestException("Birth date cannot be in the future");
        }
    }
}
