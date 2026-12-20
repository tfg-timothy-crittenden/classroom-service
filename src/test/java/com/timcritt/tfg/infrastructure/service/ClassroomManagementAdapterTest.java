package com.timcritt.tfg.infrastructure.service;

import com.timcritt.tfg.application.port.outbound.JoinCodeGenerator;
import com.timcritt.tfg.application.port.outbound.MaterialDetailsRequestPublisherPort;
import com.timcritt.tfg.application.port.outbound.UserProfileDetailsRequestPublisherPort;
import com.timcritt.tfg.application.port.outbound.repository.ClassroomRepositoryPort;
import com.timcritt.tfg.application.port.outbound.repository.MaterialDetailsRepositoryPort;
import com.timcritt.tfg.application.port.outbound.repository.MemberProfileRepositoryPort;
import com.timcritt.tfg.application.port.outbound.repository.MembershipRepositoryPort;
import com.timcritt.tfg.domain.aggregate.classroom.Classroom;
import com.timcritt.tfg.domain.aggregate.classroom.ClassroomRole;
import com.timcritt.tfg.domain.aggregate.classroom.MaterialReference;
import com.timcritt.tfg.domain.projection.MaterialDetails;
import com.timcritt.tfg.infrastructure.web.dto.MaterialReferenceWithDetailsDto;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

class ClassroomManagementAdapterTest {

    @Test
    void enrichesMaterialsByRoleWithMaterialDetails() {
        ClassroomRepositoryPort classroomRepository =
                mock(ClassroomRepositoryPort.class);

        MembershipRepositoryPort memberRepository =
                mock(MembershipRepositoryPort.class);

        JoinCodeGenerator joinCodeGenerator =
                mock(JoinCodeGenerator.class);

        MemberRoleServiceAdapter memberRoleService =
                mock(MemberRoleServiceAdapter.class);

        MaterialDetailsRepositoryPort materialDetailsRepository =
                mock(MaterialDetailsRepositoryPort.class);

        MaterialDetailsRequestPublisherPort materialDetailsRequestPublisher =
                mock(MaterialDetailsRequestPublisherPort.class);

        MemberProfileRepositoryPort memberProfileRepository =
                mock(MemberProfileRepositoryPort.class);

        UserProfileDetailsRequestPublisherPort userProfileDetailsRequestPublisher =
                mock(UserProfileDetailsRequestPublisherPort.class);

        ClassroomManagementAdapter adapter =
                new ClassroomManagementAdapter(
                        classroomRepository,
                        memberRepository,
                        joinCodeGenerator,
                        memberRoleService,
                        materialDetailsRepository,
                        materialDetailsRequestPublisher,
                        memberProfileRepository,
                        userProfileDetailsRequestPublisher
                );

        Classroom classroom =
                new Classroom(
                        7L,
                        "classroom",
                        "desc"
                );

        classroom.replaceMaterials(
                List.of(
                        new MaterialReference(
                                1L,
                                101L,
                                ClassroomRole.STUDENT
                        )
                )
        );

        when(classroomRepository.findById(7L))
                .thenReturn(classroom);

        when(materialDetailsRepository.findByMaterialId(101L))
                .thenReturn(
                        MaterialDetails.builder()
                                .materialId(101L)
                                .name("Speaking Part 1")
                                .description("Practice response")
                                .part1Title("Warm-up")
                                .part2Title("Main task")
                                .build()
                );

        List<MaterialReferenceWithDetailsDto> result =
                adapter.getClassroomMaterialsByRole(
                        7L,
                        ClassroomRole.STUDENT
                );

        assertEquals(1, result.size());

        MaterialReferenceWithDetailsDto dto =
                result.getFirst();

        assertEquals(
                101L,
                dto.getMaterialId()
        );

        assertEquals(
                ClassroomRole.STUDENT,
                dto.getAssignedToRole()
        );

        assertEquals(
                "Speaking Part 1",
                dto.getName()
        );

        assertEquals(
                "Practice response",
                dto.getDescription()
        );

        assertEquals(
                "Warm-up",
                dto.getPart1Title()
        );

        assertEquals(
                "Main task",
                dto.getPart2Title()
        );

        verify(classroomRepository)
                .findById(7L);

        verify(materialDetailsRepository)
                .findByMaterialId(101L);
    }

    @Test
    void updateDetails_preservesMembersMaterialsAndJoinCode() {
        ClassroomRepositoryPort repository = mock(ClassroomRepositoryPort.class);

        ClassroomManagementAdapter adapter = new ClassroomManagementAdapter(
                repository,
                mock(MembershipRepositoryPort.class),
                mock(JoinCodeGenerator.class),
                mock(MemberRoleServiceAdapter.class),
                mock(MaterialDetailsRepositoryPort.class),
                mock(MaterialDetailsRequestPublisherPort.class),
                mock(MemberProfileRepositoryPort.class),
                mock(UserProfileDetailsRequestPublisherPort.class)
        );

        Classroom classroom = new Classroom(
                7L, "Original name", "Original description", "ABC123"
        );

        classroom.assignStudent(20L);
        classroom.assignTeacher(30L);

        classroom.replaceMaterials(List.of(
                new MaterialReference(1L, 101L, ClassroomRole.STUDENT)
        ));

        when(repository.findById(7L)).thenReturn(classroom);
        when(repository.save(classroom)).thenReturn(classroom);

        Classroom result = adapter.updateDetails(
                7L, "Updated name", "Updated description"
        );

        assertEquals(7L, result.getId());
        assertEquals("Updated name", result.getName());
        assertEquals("Updated description", result.getDescription());
        assertEquals("ABC123", result.getJoinCode());
        assertEquals(2, result.getMembers().size());
        assertEquals(ClassroomRole.STUDENT, result.getMembers().get(20L).getRole());
        assertEquals(ClassroomRole.TEACHER, result.getMembers().get(30L).getRole());
        assertEquals(1, result.getMaterials().size());
        assertEquals(101L, result.getMaterials().getFirst().getMaterialId());

        verify(repository).save(classroom);
    }

    @Test
    void updateDetails_missingClassroom_throwsException() {
        ClassroomRepositoryPort repository = mock(ClassroomRepositoryPort.class);

        ClassroomManagementAdapter adapter = new ClassroomManagementAdapter(
                repository,
                mock(MembershipRepositoryPort.class),
                mock(JoinCodeGenerator.class),
                mock(MemberRoleServiceAdapter.class),
                mock(MaterialDetailsRepositoryPort.class),
                mock(MaterialDetailsRequestPublisherPort.class),
                mock(MemberProfileRepositoryPort.class),
                mock(UserProfileDetailsRequestPublisherPort.class)
        );

        org.junit.jupiter.api.Assertions.assertThrows(
                com.timcritt.tfg.application.exception.ClassroomNotFoundException.class,
                () -> adapter.updateDetails(99L, "New name", null)
        );
    }

}
