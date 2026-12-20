package com.timcritt.tfg.infrastructure.web.controller;

import com.timcritt.tfg.domain.aggregate.classroom.Classroom;
import com.timcritt.tfg.domain.aggregate.classroom.ClassroomRole;
import com.timcritt.tfg.infrastructure.service.ClassroomAuthorizationService;
import com.timcritt.tfg.infrastructure.service.ClassroomDirectoryAdapter;
import com.timcritt.tfg.infrastructure.service.ClassroomManagementAdapter;
import com.timcritt.tfg.infrastructure.service.ClassroomMemberQueryAdapter;
import com.timcritt.tfg.infrastructure.service.ClassroomSummaryQueryAdapter;
import com.timcritt.tfg.infrastructure.web.dto.*;
import com.timcritt.tfg.infrastructure.web.dtoMapper.*;
import io.swagger.v3.oas.annotations.media.Content;
import io.swagger.v3.oas.annotations.media.Schema;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.responses.ApiResponses;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.stream.Collectors;


@RestController
@RequestMapping(value = "/api/classrooms",
        produces = MediaType.APPLICATION_JSON_VALUE)
@RequiredArgsConstructor
@Slf4j
public class ClassroomController {


    private final ClassroomManagementAdapter classroomManagementAdapter;
    private final ClassroomDirectoryAdapter classroomDirectoryAdapter;
    private final ClassroomAuthorizationService classroomAuthorizationService;
    private final ClassroomMemberQueryAdapter classroomMemberQueryAdapter;
    private final ClassroomSummaryQueryAdapter classroomSummaryQueryAdapter;
    private final ClassroomDtoMapper classroomDtoMapper;
    private final ClassroomSummaryDtoMapper classroomSummaryDtoMapper;



    //Only accessible to members of the classroom and to admin
    @GetMapping("/{classroomId}/members/teachers")
    public List<ClassroomMemberDto> getTeachersByClassroom(
            Authentication authentication,
            @PathVariable Long classroomId
    ) {
        classroomAuthorizationService.ensureCanReadTeachers(
                authentication,
                classroomId
        );

        return classroomMemberQueryAdapter
                .getTeachers(classroomId)
                .stream()
                .map(ClassroomMemberDtoMapper::toDto)
                .toList();
    }

    //Only accessible to teachers assigned to this classroom and to admin
    @GetMapping("/{classroomId}/members/students")
    public List<ClassroomMemberDto> getStudentsByClassroom(
            Authentication authentication,
            @PathVariable Long classroomId
    ) {
        classroomAuthorizationService.ensureCanReadStudents(
                authentication,
                classroomId
        );

        return classroomMemberQueryAdapter
                .getStudents(classroomId)
                .stream()
                .map(ClassroomMemberDtoMapper::toDto)
                .toList();
    }

    //Only accessible to the authenticated user with that userId and to admin
    @GetMapping("/member/{userId}")
    public List<ClassroomDto> getClassroomsByMember(Authentication authentication, @PathVariable Long userId) {
        classroomAuthorizationService.ensureCanReadMemberClassrooms(authentication, userId);
        return classroomDirectoryAdapter.getClassroomsByMember(userId).stream()
                .map(classroomDtoMapper::toDto)
                .collect(Collectors.toList());
    }

    //Only accessible to the authenticated user with that userId and to admin
    @GetMapping("/summary/member/{userId}")
    public List<ClassroomSummaryDto> getClassroomSummariesByMember(Authentication authentication, @PathVariable Long userId) {
        classroomAuthorizationService.ensureCanReadMemberSummaries(authentication, userId);
        return classroomSummaryQueryAdapter.getClassroomSummariesByMember(userId).stream()
                .map(classroomSummaryDtoMapper::toDto)
                .collect(Collectors.toList());
    }

    //Only accessible to the authenticated user, the classroom teacher, or admin
    @DeleteMapping("/{classroomId}/members/{userId}")
    public ResponseEntity<Void> removeMemberFromClassroom(
            Authentication authentication,
            @PathVariable Long classroomId,
            @PathVariable Long userId
    ) {
        classroomAuthorizationService.ensureCanRemoveMember(authentication, classroomId, userId);
        classroomManagementAdapter.removeMemberFromClassroom(classroomId, userId);
        return ResponseEntity.noContent().build();

    }

    //Only for ad //TODO check that this is still needed
    @GetMapping("/{classroomId}/materials")
    public List<MaterialReferenceDto> getMaterialsByClassroom(Authentication authentication, @PathVariable Long classroomId) {
        classroomAuthorizationService.ensureSystemAdmin(authentication);
        return classroomManagementAdapter.getClassroomMaterials(classroomId).stream()
                .map(MaterialReferenceDtoMapper::toDto)
                .collect(Collectors.toList());
    }

    //Only accessible to members of that classroom and system admin. Teachers of the classroom can see all. Student members of classroom can only access material assigned to student members.
    @GetMapping("/{classroomId}/materials/role/{role}")
    public List<MaterialReferenceWithDetailsDto> getMaterialsByClassroomAndRole(
            Authentication authentication,
            @PathVariable Long classroomId,
            @PathVariable ClassroomRole role
    ) {
        classroomAuthorizationService.ensureCanReadMaterials(authentication, classroomId, role);
        return classroomManagementAdapter.getClassroomMaterialsByRole(classroomId, role);
    }

    //Only accessible to the authenticated user with that userId
    @GetMapping("/{classroomId}/members/{userId}/role")
    public RoleCheckDto getRoleInClassroom(Authentication authentication,
            @PathVariable Long classroomId,
            @PathVariable Long userId
    ) {
        classroomAuthorizationService.ensureCanReadMemberRole(authentication, userId);
        return RoleCheckDtoMapper.toDto(
                classroomId,
                userId,
                classroomManagementAdapter.getRoleInClassroom(classroomId, userId).orElse(null)
        );
    }

    //Only be accessible by an authenticated system admin
    @PostMapping(
            value = "/{classroomId}/assign-teacher",
            consumes = MediaType.APPLICATION_JSON_VALUE,
            produces = MediaType.APPLICATION_JSON_VALUE
    )
    public ResponseEntity<ClassroomDto> assignTeacher(
            Authentication authentication,
            @PathVariable Long classroomId,
            @Valid @RequestBody TeacherDto teacherDto
    ) {
        classroomAuthorizationService.ensureSystemAdmin(authentication);
        Classroom classroom = classroomManagementAdapter.assignTeacherToClassroom(classroomId, teacherDto);
        return ResponseEntity.ok(classroomDtoMapper.toDto(classroom));
    }

    //Only for authenticated admins
    @GetMapping
    public List<ClassroomSummaryDto> getAllClassroomSummaries(Authentication authentication) {
        classroomAuthorizationService.ensureSystemAdmin(authentication);
        return classroomSummaryQueryAdapter.getAllClassroomSummaries().stream()
                .map(classroomSummaryDtoMapper::toDto)
                .collect(Collectors.toList());
    }

    //Only accessible to authenticated admins
    @ApiResponses({
            @ApiResponse(responseCode = "201", description = "Classroom created"),
            @ApiResponse(responseCode = "400", description = "Invalid request body",
                    content = @Content(schema = @Schema(implementation = ApiErrorResponse.class))),
            @ApiResponse(responseCode = "403", description = "Admin privileges required",
                    content = @Content(schema = @Schema(implementation = ApiErrorResponse.class))),
            @ApiResponse(responseCode = "409", description = "Classroom with same data already exists",
                    content = @Content(schema = @Schema(implementation = ApiErrorResponse.class)))
    })
    @PostMapping(
            consumes = MediaType.APPLICATION_JSON_VALUE,
            produces = MediaType.APPLICATION_JSON_VALUE
    )
    public ResponseEntity<Void> createClassroom(
            Authentication authentication,
            @Valid @RequestBody CreateClassroomRequest request
    ) {
        classroomAuthorizationService.ensureSystemAdmin(authentication);
        Classroom classroom = new Classroom(null, request.getName(), request.getDescription());
        classroomManagementAdapter.save(classroom);
        return ResponseEntity.status(HttpStatus.CREATED).build();
    }

    //Only accessible to authenticated admins
    @PutMapping(
            value = "/{classroomId}/materials",
            consumes = MediaType.APPLICATION_JSON_VALUE

    )
    public ResponseEntity<Void> updateClassroomMaterials(
            Authentication authentication,
            @PathVariable Long classroomId,
            @Valid @RequestBody UpdateClassroomMaterialsRequest request
    ) {
        classroomAuthorizationService.ensureSystemAdmin(authentication);
        classroomManagementAdapter.replaceMaterials(classroomId, request);
        return ResponseEntity.ok().build();
    }

    //Only accessible to authenticated admins
    @PutMapping(
            value = "/{classroomId}/teachers",
            consumes = MediaType.APPLICATION_JSON_VALUE,
            produces = MediaType.APPLICATION_JSON_VALUE
    )
    public ResponseEntity<ClassroomDto> syncTeachers(
            Authentication authentication,
            @PathVariable Long classroomId,
            @Valid @RequestBody SyncTeachersRequest request
    ) {
        classroomAuthorizationService.ensureSystemAdmin(authentication);
        Classroom classroom = classroomManagementAdapter.syncTeachersForClassroom(classroomId, request.getTeachers());
        return ResponseEntity.ok(classroomDtoMapper.toDto(classroom));
    }

    @PatchMapping(
            value = "/{classroomId}",
            consumes = MediaType.APPLICATION_JSON_VALUE
    )
    public ResponseEntity<Void> updateClassroomDetails(
            Authentication authentication,
            @PathVariable Long classroomId,
            @Valid @RequestBody UpdateClassroomDetailsRequest request
    ) {
        classroomAuthorizationService.ensureSystemAdmin(authentication);

        classroomManagementAdapter.updateDetails(
                classroomId,
                request.getName(),
                request.getDescription()
        );

        return ResponseEntity.noContent().build();
    }

    //Only for authenticated admins
    @DeleteMapping("/{classroomId}")
    public ResponseEntity<Void> deleteClassroom(Authentication authentication, @PathVariable Long classroomId) {
        classroomAuthorizationService.ensureSystemAdmin(authentication);
        classroomDirectoryAdapter.deleteClassroomById(classroomId);
        return ResponseEntity.ok().build();
    }

    //Only for authenticated admins
    @DeleteMapping(
            value = "/batch",
            consumes = MediaType.APPLICATION_JSON_VALUE,
            produces = MediaType.APPLICATION_JSON_VALUE
    )
    public ResponseEntity<Void> deleteClassroomsBatch(Authentication authentication, @Valid @RequestBody DeleteClassroomsRequest request) {
        classroomAuthorizationService.ensureSystemAdmin(authentication);
        classroomDirectoryAdapter.deleteClassroomsByIds(request.getClassroomIds());
        return ResponseEntity.ok().build();
    }

    //Only accessible to teachers of that classroom and admins
    @GetMapping("/{classroomId}/join-code")
    public ResponseEntity<String> getJoinCode(Authentication authentication, @PathVariable Long classroomId) {
        classroomAuthorizationService.ensureCanReadJoinCode(authentication, classroomId);
        Classroom classroom = classroomDirectoryAdapter.getClassroomById(classroomId);
        if (classroom == null) {
            return ResponseEntity.notFound().build();
        }
        return ResponseEntity.ok(classroom.getJoinCode());
    }

    //Accessible to any authenticated user
    @PostMapping(
            value = "/join",
            consumes = MediaType.APPLICATION_JSON_VALUE,
            produces = MediaType.APPLICATION_JSON_VALUE
    )
    public ResponseEntity<JoinClassroomResponse> joinClassroom(
            @AuthenticationPrincipal Jwt jwt,
            @Valid @RequestBody JoinClassroomRequest request) {

        if (jwt == null) {
            return ResponseEntity.status(HttpStatus.UNAUTHORIZED).build();
        }

        String userIdStr = jwt.getClaimAsString("userId");
        if (userIdStr == null) {
            return ResponseEntity.status(HttpStatus.UNAUTHORIZED).build();
        }

        Long userId = Long.valueOf(userIdStr);
//        String name = jwt.getClaimAsString("name");
//        String surname = jwt.getClaimAsString("surname");

        Classroom classroom = classroomManagementAdapter.joinClassroom(
                userId,
                request.getJoinCode()
        );

        JoinClassroomResponse response = new JoinClassroomResponse(
                classroom.getId(),
                classroom.getName(),
                ClassroomRole.STUDENT,
                "Joined classroom successfully"
        );

        return ResponseEntity.ok(response);
    }

}
