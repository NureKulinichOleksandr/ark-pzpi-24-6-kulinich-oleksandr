package org.chivqsss.repository;

import org.springframework.data.jpa.repository.JpaRepository;
import org.chivqsss.domains.Instruction;

import java.util.Optional;
import java.util.UUID;

public interface InstructionRepository extends JpaRepository<Instruction, UUID> {

    Optional<Instruction> findByPostId(UUID postId);
}
