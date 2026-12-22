package org.chivqsss.web.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import org.chivqsss.domains.Instruction;
import org.chivqsss.domains.Post;
import org.chivqsss.domains.PostStatus;

import java.time.Instant;
import java.util.UUID;

/**
 * DTO сенсорних постів та їхніх інструкцій.
 */
public final class PostDtos {

    private PostDtos() {
    }

    public record PostRequest(
            @NotNull UUID siteId,
            UUID thresholdProfileId,
            @NotBlank @Size(max = 200) String name,
            @NotBlank @Size(max = 100) String serialNumber,
            @Size(max = 100) String model,
            PostStatus status,
            @Size(max = 50) String firmwareVersion,
            @Size(max = 100) String deviceKey) {
    }

    public record PostResponse(
            UUID id,
            UUID siteId,
            UUID thresholdProfileId,
            String name,
            String serialNumber,
            String model,
            PostStatus status,
            String firmwareVersion,
            Instant installedAt,
            Instant lastSeenAt,
            Instant createdAt,
            Instant updatedAt) {

        public static PostResponse from(Post post) {
            return new PostResponse(post.getId(), post.getSiteId(), post.getThresholdProfileId(),
                    post.getName(), post.getSerialNumber(), post.getModel(), post.getStatus(),
                    post.getFirmwareVersion(), post.getInstalledAt(), post.getLastSeenAt(),
                    post.getCreatedAt(), post.getUpdatedAt());
        }
    }

    public record InstructionRequest(@NotBlank String content) {
    }

    public record InstructionResponse(
            UUID postId,
            String content,
            int version,
            Instant updatedAt) {

        public static InstructionResponse from(Instruction instruction) {
            return new InstructionResponse(instruction.getPostId(), instruction.getContent(),
                    instruction.getVersion(), instruction.getUpdatedAt());
        }
    }
}
