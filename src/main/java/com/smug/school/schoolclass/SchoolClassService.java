package com.smug.school.schoolclass;

import com.smug.school.academicyear.AcademicYear;
import com.smug.school.academicyear.AcademicYearService;
import com.smug.school.common.ConflictException;
import com.smug.school.common.NotFoundException;
import com.smug.school.common.PageResponse;
import com.smug.school.level.Level;
import com.smug.school.level.LevelService;
import com.smug.school.room.Room;
import com.smug.school.room.RoomService;
import com.smug.school.schoolclass.dto.SchoolClassMapper;
import com.smug.school.schoolclass.dto.SchoolClassRequest;
import com.smug.school.schoolclass.dto.SchoolClassResponse;
import com.smug.school.stream.Stream;
import com.smug.school.stream.StreamService;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@Transactional(readOnly = true)
public class SchoolClassService {

    private final SchoolClassRepository repository;
    private final SchoolClassMapper mapper;
    private final LevelService levelService;
    private final StreamService streamService;
    private final AcademicYearService academicYearService;
    private final RoomService roomService;

    public SchoolClassService(
            SchoolClassRepository repository,
            SchoolClassMapper mapper,
            LevelService levelService,
            StreamService streamService,
            AcademicYearService academicYearService,
            RoomService roomService
    ) {
        this.repository = repository;
        this.mapper = mapper;
        this.levelService = levelService;
        this.streamService = streamService;
        this.academicYearService = academicYearService;
        this.roomService = roomService;
    }

    public PageResponse<SchoolClassResponse> findAll(Long academicYearId, Long levelId, Long streamId, Pageable pageable) {
        Page<SchoolClassResponse> page = repository.findByFilters(academicYearId, levelId, streamId, pageable)
                .map(mapper::toResponse);
        return PageResponse.from(page);
    }

    public SchoolClassResponse findById(Long id) {
        SchoolClass entity = repository.findWithDetailsById(id)
                .orElseThrow(() -> new NotFoundException("Class not found with id: " + id));
        return mapper.toResponse(entity);
    }

    @Transactional
    public SchoolClassResponse create(SchoolClassRequest request) {
        String name = request.name().trim();
        if (repository.existsByAcademicYearIdAndName(request.academicYearId(), name)) {
            throw new ConflictException("A class named '" + name + "' already exists in this academic year");
        }

        SchoolClass entity = new SchoolClass();
        populateEntity(entity, request, name);
        return mapper.toResponse(repository.save(entity));
    }

    @Transactional
    public SchoolClassResponse update(Long id, SchoolClassRequest request) {
        SchoolClass entity = repository.findWithDetailsById(id)
                .orElseThrow(() -> new NotFoundException("Class not found with id: " + id));

        String name = request.name().trim();
        if (repository.existsByAcademicYearIdAndNameAndIdNot(request.academicYearId(), name, id)) {
            throw new ConflictException("A class named '" + name + "' already exists in this academic year");
        }

        populateEntity(entity, request, name);
        return mapper.toResponse(repository.save(entity));
    }

    @Transactional
    public void delete(Long id) {
        SchoolClass entity = repository.findById(id)
                .orElseThrow(() -> new NotFoundException("Class not found with id: " + id));
        repository.delete(entity);
    }

    // Package-private for use in Step 6 (Enrollment / TeachingAssignment services)
    public SchoolClass getOrThrow(Long id) {
        return repository.findById(id)
                .orElseThrow(() -> new NotFoundException("Class not found with id: " + id));
    }

    private void populateEntity(SchoolClass entity, SchoolClassRequest request, String name) {
        Level level = levelService.getOrThrow(request.levelId());
        Stream stream = streamService.getOrThrow(request.streamId());
        AcademicYear academicYear = academicYearService.getOrThrow(request.academicYearId());
        Room homeRoom = request.homeRoomId() != null ? roomService.getOrThrow(request.homeRoomId()) : null;

        entity.setName(name);
        entity.setLevel(level);
        entity.setStream(stream);
        entity.setAcademicYear(academicYear);
        entity.setHomeRoom(homeRoom);
        entity.setCapacity(request.capacity());
    }
}
