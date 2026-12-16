package ls.co.elearner.grade.service;

import ls.co.elearner.grade.dto.CreateGradeRequest;
import ls.co.elearner.grade.dto.CreateGroupRequest;
import ls.co.elearner.grade.dto.GradeListResponse;
import ls.co.elearner.grade.dto.GradeResponse;
import ls.co.elearner.grade.dto.UpdateGradeRequest;
import ls.co.elearner.grade.entity.Grade;
import ls.co.elearner.grade.entity.Group;

import java.util.List;
import java.util.Map;

public interface GradeService {

    Grade createGrade(CreateGradeRequest request);

    List<Grade> createGrades(Long accountId, List<String> names, boolean multiGrouped, List<String> skipped);

    List<Grade> listGrades(Long accountId);

    GradeResponse toResponse(Grade grade);

    GradeListResponse toListResponse(Grade grade);

    Grade getGrade(Long gradeId);

    Grade updateGrade(Long gradeId, UpdateGradeRequest request);

    void deleteGrade(Long gradeId);

    List<Group> listGroups(Long gradeId);

    List<Group> listGroupsForAccount(Long accountId);

    Group addGroup(Long gradeId, CreateGroupRequest request);

    Group updateGroup(Long gradeId, Long groupId, CreateGroupRequest request);

    void deleteGroup(Long gradeId, Long groupId);

    Group getGroupForAccount(Long groupId, Long accountId);

    Map<Long, Long> countLearnersByGroupIds(List<Long> groupIds);
}
