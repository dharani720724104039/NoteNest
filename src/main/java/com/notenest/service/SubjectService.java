package com.notenest.service;

import com.notenest.dto.subject.SubjectDto;
import com.notenest.entity.Subject;
import com.notenest.exception.DuplicateResourceException;
import com.notenest.exception.ResourceNotFoundException;
import com.notenest.repository.SubjectRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.Locale;
import java.util.Optional;
import java.util.UUID;
import java.util.regex.Pattern;

@Service
public class SubjectService {

    private static final Pattern SAFE_SUBJECT_NAME = Pattern.compile("^[A-Za-z0-9][A-Za-z0-9 &+.,()/'-]*$");

    private final SubjectRepository subjectRepository;

    public SubjectService(SubjectRepository subjectRepository) {
        this.subjectRepository = subjectRepository;
    }

    @Transactional(readOnly = true)
    public List<SubjectDto> listSubjects(Integer semester) {
        List<Subject> subjects = (semester != null)
                ? subjectRepository.findBySemesterOrderByNameAsc(semester)
                : subjectRepository.findAllByOrderBySemesterAscNameAsc();
        return subjects.stream().map(SubjectDto::from).toList();
    }

    @Transactional(readOnly = true)
    public SubjectDto getById(Long id) {
        Subject subject = subjectRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Subject not found."));
        return SubjectDto.from(subject);
    }

    @Transactional
    public SubjectDto create(SubjectDto dto) {
        String name = normalizeName(dto.getName());
        String code = dto.getCode().trim().toUpperCase(Locale.ROOT);
        if (subjectRepository.existsByCodeIgnoreCase(code)) {
            throw new DuplicateResourceException("A subject with code '" + code + "' already exists.");
        }
        if (subjectRepository.existsByNameIgnoreCase(name)) {
            throw new DuplicateResourceException("A subject named '" + name + "' already exists.");
        }
        Subject subject = new Subject(
                name,
                code,
                dto.getSemester(),
                dto.getDepartment().trim(),
                dto.getDescription() != null ? dto.getDescription().trim() : null
        );
        return SubjectDto.from(subjectRepository.save(subject));
    }

    @Transactional
    public SubjectDto update(Long id, SubjectDto dto) {
        Subject subject = subjectRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Subject not found."));
        String name = normalizeName(dto.getName());
        String newCode = dto.getCode().trim().toUpperCase(Locale.ROOT);
        if (!subject.getCode().equalsIgnoreCase(newCode) && subjectRepository.existsByCodeIgnoreCase(newCode)) {
            throw new DuplicateResourceException("A subject with code '" + newCode + "' already exists.");
        }
        if (!subject.getName().equalsIgnoreCase(name) && subjectRepository.existsByNameIgnoreCase(name)) {
            throw new DuplicateResourceException("A subject named '" + name + "' already exists.");
        }
        subject.setName(name);
        subject.setCode(newCode);
        subject.setSemester(dto.getSemester());
        subject.setDepartment(dto.getDepartment().trim());
        subject.setDescription(dto.getDescription() != null ? dto.getDescription().trim() : null);
        return SubjectDto.from(subjectRepository.save(subject));
    }

    /**
     * Validates a custom subject name entered when a student selects "Other".
     * Returns the normalized name without writing to the database yet so failed
     * or duplicate file uploads never leave behind unused subject rows.
     */
    public String validateCustomSubjectName(String rawName) {
        if (rawName == null || rawName.isBlank()) {
            throw new IllegalArgumentException("Please enter a subject name when 'Other' is selected.");
        }
        String normalized = normalizeName(rawName);
        if (normalized.length() < 2 || normalized.length() > 120) {
            throw new IllegalArgumentException("Subject name must be between 2 and 120 characters.");
        }
        if (!SAFE_SUBJECT_NAME.matcher(normalized).matches()) {
            throw new IllegalArgumentException(
                    "Subject name can only contain letters, numbers, spaces, and basic symbols (+ & - . / ' ()).");
        }
        return normalized;
    }

    /**
     * Resolves an existing subject by ID or safely reuses/creates a student-entered
     * custom subject (case-insensitive deduplication prevents duplicate subject names).
     */
    @Transactional
    public Subject resolveSubject(Long subjectId, String customSubjectName, int semester, String department) {
        boolean hasCustom = customSubjectName != null && !customSubjectName.isBlank();
        if (hasCustom) {
            String normalized = validateCustomSubjectName(customSubjectName);
            Optional<Subject> existing = subjectRepository.findByNameIgnoreCase(normalized);
            if (existing.isPresent()) {
                return existing.get();
            }
            String dept = (department != null && !department.isBlank()) ? department.trim() : "General";
            String code = generateUniqueSubjectCode(normalized);
            Subject custom = new Subject(
                    normalized,
                    code,
                    semester,
                    dept,
                    "Student-contributed subject."
            );
            return subjectRepository.save(custom);
        }

        if (subjectId == null) {
            throw new IllegalArgumentException("Please select a subject or choose 'Other' to enter one.");
        }
        return subjectRepository.findById(subjectId)
                .orElseThrow(() -> new ResourceNotFoundException("Selected subject was not found."));
    }

    private String normalizeName(String raw) {
        return raw == null ? "" : raw.trim().replaceAll("\\s+", " ");
    }

    private String generateUniqueSubjectCode(String name) {
        String base = name.replaceAll("[^A-Za-z0-9]", "").toUpperCase(Locale.ROOT);
        if (base.length() > 8) {
            base = base.substring(0, 8);
        }
        if (base.isEmpty()) {
            base = "SUBJ";
        }
        String candidate = base;
        if (!subjectRepository.existsByCodeIgnoreCase(candidate) && candidate.length() <= 20) {
            return candidate;
        }
        for (int attempt = 0; attempt < 20; attempt++) {
            String suffix = UUID.randomUUID().toString().replace("-", "").substring(0, 4).toUpperCase(Locale.ROOT);
            candidate = base + "-" + suffix;
            if (!subjectRepository.existsByCodeIgnoreCase(candidate)) {
                return candidate;
            }
        }
        return "SUBJ-" + UUID.randomUUID().toString().replace("-", "").substring(0, 8).toUpperCase(Locale.ROOT);
    }

    @Transactional
    public void delete(Long id) {
        Subject subject = subjectRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Subject not found."));
        subjectRepository.delete(subject);
    }
}
