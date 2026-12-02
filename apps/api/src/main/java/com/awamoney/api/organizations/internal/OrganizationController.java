// REST controller exposing /api/v1/organizations CRUD endpoints.
package com.awamoney.api.organizations.internal;

import com.awamoney.api.memberships.OrganizationRole;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.media.Schema;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

import java.time.Instant;
import java.util.List;
import java.util.UUID;

/**
 * REST endpoints for creating, listing, inspecting, and updating organizations.
 */
@RestController
@RequestMapping(path = "/api/v1/organizations", produces = MediaType.APPLICATION_JSON_VALUE)
@Tag(name = "Organizations", description = "Organization profile and settings management")
class OrganizationController {

    private final OrganizationService organizationService;

    OrganizationController(OrganizationService organizationService) {
        this.organizationService = organizationService;
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    @Operation(summary = "Create a new organization and assign caller as OWNER")
    OrganizationResponse create(@Valid @RequestBody CreateOrganizationRequest request) {
        return OrganizationResponse.from(
            organizationService.createOrganization(request.name(), request.description(), request.defaultCurrency())
        );
    }

    @GetMapping
    @Operation(summary = "List organizations where the authenticated user is an active member")
    List<OrganizationResponse> listMine() {
        return organizationService.listMyOrganizations().stream()
            .map(OrganizationResponse::from)
            .toList();
    }

    @GetMapping("/{organizationId}")
    @Operation(summary = "Get details of an organization")
    OrganizationResponse getOne(@PathVariable UUID organizationId) {
        return OrganizationResponse.from(organizationService.getOrganization(organizationId));
    }

    @PatchMapping("/{organizationId}")
    @Operation(summary = "Update organization profile settings")
    OrganizationResponse update(
        @PathVariable UUID organizationId,
        @Valid @RequestBody UpdateOrganizationRequest request
    ) {
        return OrganizationResponse.from(
            organizationService.updateOrganization(
                organizationId,
                request.name(),
                request.description(),
                request.defaultCurrency()
            )
        );
    }

    record CreateOrganizationRequest(
        @NotBlank @Size(min = 2, max = 150) String name,
        @Size(max = 2000) String description,
        @Pattern(regexp = "^[A-Za-z]{3}$", message = "Currency must be a 3-letter ISO code") String defaultCurrency
    ) {
    }

    record UpdateOrganizationRequest(
        @Size(min = 2, max = 150) String name,
        @Size(max = 2000) String description,
        @Pattern(regexp = "^[A-Za-z]{3}$", message = "Currency must be a 3-letter ISO code") String defaultCurrency
    ) {
    }

    record OrganizationResponse(
        @Schema(requiredMode = Schema.RequiredMode.REQUIRED) UUID organizationId,
        @Schema(requiredMode = Schema.RequiredMode.REQUIRED) String name,
        @Schema(requiredMode = Schema.RequiredMode.REQUIRED) String slug,
        String description,
        @Schema(requiredMode = Schema.RequiredMode.REQUIRED) String defaultCurrency,
        @Schema(requiredMode = Schema.RequiredMode.REQUIRED) OrganizationRole currentUserRole,
        @Schema(requiredMode = Schema.RequiredMode.REQUIRED) UUID createdBy,
        @Schema(requiredMode = Schema.RequiredMode.REQUIRED) Instant createdAt,
        @Schema(requiredMode = Schema.RequiredMode.REQUIRED) Instant updatedAt
    ) {
        static OrganizationResponse from(OrganizationService.OrganizationView view) {
            return new OrganizationResponse(
                view.organizationId(),
                view.name(),
                view.slug(),
                view.description(),
                view.defaultCurrency(),
                view.currentUserRole(),
                view.createdBy(),
                view.createdAt(),
                view.updatedAt()
            );
        }
    }
}
