package ls.co.elearner.grade.mapper;

import ls.co.elearner.account.entity.Account;
import ls.co.elearner.grade.dto.CreateGradeRequest;
import ls.co.elearner.grade.dto.GradeListResponse;
import ls.co.elearner.grade.dto.GradeResponse;
import ls.co.elearner.grade.dto.GroupResponse;
import ls.co.elearner.grade.entity.Grade;
import ls.co.elearner.grade.entity.Group;

import java.util.List;

public final class GradeMapper {

    private GradeMapper() {
    }

    public static Grade toGrade(CreateGradeRequest request, Account account) {
        Grade grade = new Grade();
        grade.setAccount(account);
        grade.setName(request.name());
        grade.setMultiGrouped(request.multiGrouped());
        return grade;
    }

    public static Group toGroup(Grade grade, String name) {
        Group group = new Group();
        group.setGrade(grade);
        group.setName(name);
        return group;
    }

    public static GradeResponse toGradeResponse(Grade grade) {
        List<GroupResponse> groups = grade.getGroups().stream()
                .map(GradeMapper::toGroupResponse)
                .toList();
        return new GradeResponse(grade.getId(), grade.getAccount().getId(), grade.getName(),
                grade.isMultiGrouped(), grade.getGradeLevel(), groups);
    }

    public static GradeListResponse toGradeListResponse(Grade grade, long learnerCount, long unallocatedLearners) {
        return new GradeListResponse(grade.getAccount().getId(), grade.getId(), grade.getName(),
                grade.isMultiGrouped(), grade.getGradeLevel(), grade.getCreatedAt(), grade.getCreatedBy(), learnerCount, learnerCount, unallocatedLearners);
    }

    public static GroupResponse toGroupResponse(Group group) {
        return toGroupResponse(group, 0L);
    }

    public static GroupResponse toGroupResponse(Group group, long learnerCount) {
        Long classTeacherId = group.getClassTeacher() != null ? group.getClassTeacher().getId() : null;
        return new GroupResponse(group.getId(), group.getGrade().getId(), group.getName(), learnerCount, classTeacherId);
    }
}
