package com.careerportal.app.repository;

import com.careerportal.app.model.OneTimeCode;
import com.careerportal.app.model.OneTimeCodePurpose;
import org.springframework.data.jpa.repository.JpaRepository;

import java.time.Instant;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface OneTimeCodeRepository extends JpaRepository<OneTimeCode, UUID> {
    List<OneTimeCode> findAllByUserIdAndPurposeAndConsumedAtIsNull(UUID userId, OneTimeCodePurpose purpose);

    Optional<OneTimeCode> findFirstByUserIdAndPurposeAndConsumedAtIsNullOrderByCreatedAtDesc(
            UUID userId,
            OneTimeCodePurpose purpose
    );

    long countByUserIdAndPurposeAndCreatedAtAfter(
            UUID userId,
            OneTimeCodePurpose purpose,
            Instant after
    );
}
