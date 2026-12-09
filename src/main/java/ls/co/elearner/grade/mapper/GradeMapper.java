package ls.co.elearner.grade.mapper;

import ls.co.elearner.account.entity.Account;
import ls.co.elearner.grade.dto.CreateGradeRequest;
import ls.co.elearner.grade.dto.GradeResponse;
import ls.co.elearner.grade.dto.GroupResponse;
import ls.co.elearner.grade.entity.Grade;
import ls.co.elearner.grade.entity.Group;

import java.time.Instant;
import java.util.List;

public final class GradeMapper {

    private GradeMapper() {
    }

    public static Grade toGrade(CreateGradeRequest request, Account account, Instant now) {
        Grade grade = new Grade();
        grade.setAccount(account);
        grade.setName(request.name());
        grade.setCreatedAt(now);
        grade.setUpdatedAt(now);
        return grade;
    }

    public static Group toGroup(Grade grade, String name, Instant now) {
        Group group = new Group();
        group.setGrade(grade);
        group.setName(name);
        group.setCreatedAt(now);
        group.setUpdatedAt(now);
        return group;
    }

    public static GradeResponse toGradeResponse(Grade grade) {
        List<GroupResponse> groups = grade.getGroups().stream()
                .map(GradeMapper::toGroupResponse)
                .toList();
        return new GradeResponse(grade.getId(), grade.getAccount().getId(), grade.getName(), groups);
    }

    public static GroupResponse toGroupResponse(Group group) {
        return new GroupResponse(group.getId(), group.getGrade().getId(), group.getName());
    }
}
