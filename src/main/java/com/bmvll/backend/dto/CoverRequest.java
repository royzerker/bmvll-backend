package com.bmvll.backend.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

public record CoverRequest(
        @NotBlank @Size(max = 500) @Pattern(regexp = "^https?://.*") String coverUrl) {
}
