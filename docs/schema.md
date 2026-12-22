# Schema PostgreSQL 17 · TeamMatch

Đối chiếu V1 và V2 của ProjectManagement. Mỗi bảng thuộc một UC hoặc phần chung. Mũi tên chỉ từ khóa ngoại đến bảng đích. Các cột không ghi NOT NULL hoặc PRIMARY KEY cho phép để trống.

## Chung

### tm_user

- `id text primary key`
- `full_name text not null`
- `email text not null`

### tm_student

- `id text primary key`
- `user_id text not null`
- `class_name text not null`
- `unique (user_id)`
- `(user_id) → tm_user(id)`

### tm_course

- `id text primary key`
- `name text not null`
- `manager_id text not null`
- `instructor_id text not null`
- `assessment_criteria jsonb not null`
- `calculator_type text not null`
- `(manager_id) → tm_user(id)`
- `(instructor_id) → tm_user(id)`

### tm_enrollment

- `id text primary key`
- `course_id text not null`
- `student_id text not null`
- `unique (course_id,student_id)`
- `(course_id) → tm_course(id)`
- `(student_id) → tm_student(id)`


### tm_access_token

- `token_hash text primary key`
- `user_id text not null` → tm_user(id)
- `expires_at timestamptz not null`

## UC01

### tm_student_profile

- `id text primary key`
- `student_id text not null`
- `skills jsonb not null`
- `experience text`
- `updated_at timestamptz not null`
- `unique (student_id)`
- `(student_id) → tm_student(id)`

### tm_grade

- `id text primary key`
- `profile_id text not null`
- `course_code text not null`
- `semester text not null`
- `score double precision not null`
- `credits integer not null`
- `source text not null`
- `unique (profile_id,course_code,semester)`
- `(profile_id) → tm_student_profile(id)`

### tm_skill_evidence

- `id text primary key`
- `profile_id text not null`
- `file_id text not null`
- `evidence_type text not null`
- `description text`
- `verification_status text not null`
- `verified_skills jsonb`
- `verified_at timestamptz`
- `(profile_id) → tm_student_profile(id)`

### tm_course_competency

- `id text primary key`
- `profile_id text not null`
- `course_id text not null`
- `result text`
- `calculated_at timestamptz not null`
- `has_missing_grades boolean not null`
- `unique (profile_id,course_id)`
- `(profile_id) → tm_student_profile(id)`
- `(course_id) → tm_course(id)`


### tm_grade_source

- `student_id text` → tm_student(id)
- `course_code text`, `semester text`
- `score double precision not null` từ 0 đến 10
- `credits int not null` lớn hơn 0
- `primary key(student_id,course_code,semester)`

## UC02

### tm_team_formation_round

- `id text primary key`
- `course_id text not null`
- `opened_at timestamptz not null`
- `closed_at timestamptz not null`
- `criteria jsonb not null`
- `(course_id) → tm_course(id)`

### tm_team_application

- `id text primary key`
- `round_id text not null`
- `sender_id text`
- `additional_criteria text`
- `(round_id) → tm_team_formation_round(id)`
- `(sender_id) → tm_student(id)`

### tm_participation_registration

- `id text primary key`
- `round_id text not null`
- `student_id text not null`
- `application_id text`
- `preferred_topic_id text`
- `competency_id text`
- `preferred_role text not null`
- `preference text`
- `unique (round_id,student_id)`
- `(round_id) → tm_team_formation_round(id)`
- `(student_id) → tm_student(id)`
- `(application_id) → tm_team_application(id)`
- `(preferred_topic_id) → tm_topic(id)`
- `(competency_id) → tm_course_competency(id)`

### tm_team_plan

- `id text primary key`
- `round_id text not null`
- `version integer not null`
- `status text not null`
- `finalized_at timestamptz`
- `(round_id) → tm_team_formation_round(id)`
- Duy nhất `(round_id) where status='FINAL'`
- Duy nhất `(round_id) where status='DRAFT'`

### tm_team_allocation

- `id text primary key`
- `plan_id text not null`
- `registration_id text not null`
- `proposed_team text`
- `proposed_role text`
- `unique (plan_id,registration_id)`
- `(plan_id) → tm_team_plan(id)`
- `(registration_id) → tm_participation_registration(id)`

### tm_project_team

- `id text primary key`
- `round_id text not null`
- `plan_id text not null`
- `application_id text not null`
- `name text not null`
- `status text not null`
- `unique (application_id)`
- `(round_id) → tm_team_formation_round(id)`
- `(plan_id) → tm_team_plan(id)`
- `(application_id) → tm_team_application(id)`

### tm_team_member

- `id text primary key`
- `team_id text not null`
- `student_id text not null`
- `team_role text not null`
- `specialty text not null`
- `unique (team_id,student_id)`
- `(team_id) → tm_project_team(id)`
- `(student_id) → tm_student(id)`
- Duy nhất `(team_id) where team_role='LEADER'`


### tm_notification

- `plan_id text` → tm_team_plan(id)
- `student_id text` → tm_student(id)
- `message text not null`
- `primary key(plan_id,student_id)`

## UC03

### tm_topic

- `id text primary key`
- `round_id text not null`
- `name text not null`
- `requirements text not null`
- `team_limit integer not null`
- `status text not null`
- `(round_id) → tm_topic_registration_round(id)`
- `check(team_limit > 0)`

### tm_topic_registration

- `id text primary key`
- `application_id text not null`
- `round_id text not null`
- `representative_id text`
- `topic_id text`
- `status text not null`
- `unique (application_id)`
- `(application_id) → tm_team_application(id)`
- `(round_id) → tm_topic_registration_round(id)`
- `(representative_id) → tm_student(id)`
- `(topic_id) → tm_topic(id)`

### tm_topic_registration_round

- `id text primary key`
- `course_id text not null`
- `formation_round_id text not null`
- `opened_at timestamptz not null`
- `closed_at timestamptz not null`
- `allow_proposals boolean not null`
- `unique (formation_round_id)`
- `(course_id) → tm_course(id)`
- `(formation_round_id) → tm_team_formation_round(id)`

### tm_topic_proposal

- `id text primary key`
- `registration_id text not null`
- `content text not null`
- `version integer not null`
- `status text not null`
- `(registration_id) → tm_topic_registration(id)`

### tm_proposal_feedback

- `id text primary key`
- `proposal_id text not null`
- `instructor_id text not null`
- `version integer not null`
- `decision text not null`
- `content text not null`
- `at timestamptz not null`
- `(proposal_id) → tm_topic_proposal(id)`
- `(instructor_id) → tm_user(id)`

### tm_project

- `id text primary key`
- `team_id text not null`
- `round_id text not null`
- `topic_id text not null`
- `end_date timestamptz`
- `status text not null`
- `unique (team_id)`
- `(team_id) → tm_project_team(id)`
- `(round_id) → tm_topic_registration_round(id)`
- `(topic_id) → tm_topic(id)`


## UC04

### tm_task_plan

- `id text primary key`
- `project_id text not null`
- `created_by text not null`
- `created_at timestamptz not null`
- `(project_id) → tm_project(id)`
- `(created_by) → tm_team_member(id)`

### tm_task

- `id text primary key`
- `plan_id text not null`
- `title text not null`
- `week integer not null`
- `deadline timestamptz not null`
- `position text not null`
- `version integer not null`
- `reported_status text not null`
- `approval_status text not null`
- `(plan_id) → tm_task_plan(id)`

### tm_task_assignment

- `id text primary key`
- `task_id text not null`
- `member_id text not null`
- `assigned_at timestamptz not null`
- `accepted_at timestamptz`
- `finished_at timestamptz`
- `(task_id) → tm_task(id)`
- `(member_id) → tm_team_member(id)`
- Duy nhất `(task_id) where finished_at is null`

### tm_task_report

- `id text primary key`
- `task_id text not null`
- `submitter_id text not null`
- `content text not null`
- `status text not null`
- `submitted_at timestamptz not null`
- `(task_id) → tm_task(id)`
- `(submitter_id) → tm_team_member(id)`

### tm_commit_evidence

- `id text primary key`
- `report_id text not null`
- `task_id text not null`
- `commit_hash text not null`
- `(report_id) → tm_task_report(id)`
- `(task_id) → tm_task(id)`

### tm_report_comment

- `id text primary key`
- `report_id text not null`
- `author_id text not null`
- `content text not null`
- `at timestamptz not null`
- `(report_id) → tm_task_report(id)`
- `(author_id) → tm_user(id)`


## UC05

### tm_progress_update

- `id text primary key`
- `task_id text not null`
- `updated_by text not null`
- `reported_status text not null`
- `note text`
- `result text`
- `at timestamptz not null`
- `percentage double precision`
- `(task_id) → tm_task(id)`
- `(updated_by) → tm_team_member(id)`
- `check(percentage between 0 and 100)`

### tm_completion_approval

- `id text primary key`
- `update_id text not null`
- `leader_id text not null`
- `at timestamptz not null`
- `unique (update_id)`
- `(update_id) → tm_progress_update(id)`
- `(leader_id) → tm_team_member(id)`

### tm_progress_comment

- `id text primary key`
- `project_id text not null`
- `author_id text not null`
- `text text not null`
- `at timestamptz not null`
- `(project_id) → tm_project(id)`
- `(author_id) → tm_user(id)`


## UC06

### tm_review_round

- `id text primary key`
- `project_id text not null`
- `opened_at timestamptz not null`
- `closed_at timestamptz not null`
- `status text not null`
- `confirmed_at timestamptz`
- `(project_id) → tm_project(id)`
- `check(closed_at > opened_at)`

### tm_criterion

- `id text primary key`
- `round_id text not null`
- `name text not null`
- `required boolean not null`
- `max_score double precision not null`
- `weight double precision not null default 1 check (weight > 0)`
- `(round_id) → tm_review_round(id)`
- `check(max_score > 0)`

### tm_review_form

- `id text primary key`
- `round_id text not null`
- `sender_id text not null`
- `recipient_id text not null`
- `comment text`
- `sent_at timestamptz not null`
- `unique (round_id,sender_id,recipient_id)`
- `(round_id) → tm_review_round(id)`
- `(sender_id) → tm_team_member(id)`
- `(recipient_id) → tm_team_member(id)`
- `check(sender_id <> recipient_id)`

### tm_review_detail

- `id text primary key`
- `form_id text not null`
- `criterion_id text not null`
- `score double precision not null`
- `unique (form_id,criterion_id)`
- `(form_id) → tm_review_form(id)`
- `(criterion_id) → tm_criterion(id)`
- `check(score >= 0)`

### tm_review_result

- `id text primary key`
- `round_id text not null`
- `member_id text not null`
- `aggregate_score double precision`
- `received_count integer not null`
- `expected_review_count integer not null`
- `unique (round_id,member_id)`
- `(round_id) → tm_review_round(id)`
- `(member_id) → tm_team_member(id)`

### tm_criterion_result

- `id text primary key`
- `result_id text not null`
- `criterion_id text not null`
- `aggregate_score double precision`
- `valid_review_count integer not null`
- `unique (result_id,criterion_id)`
- `(result_id) → tm_review_result(id)`
- `(criterion_id) → tm_criterion(id)`


### tm_final_review

- `project_id text not null`
- `member_id text not null`
- `result_id text not null`
- `confirmed_at timestamptz`
- `primary key(project_id, member_id)`
- `unique (result_id)`
- `(project_id) → tm_project(id)`
- `(member_id) → tm_team_member(id)`
- `(result_id) → tm_review_result(id)`

## UC07

### tm_final_report

- `id text primary key`
- `project_id text not null`
- `status text not null`
- `published_at timestamptz`
- `version integer not null`
- `source_snapshot jsonb not null`
- `captured_at timestamptz not null`
- `missing_data jsonb not null`
- `unique (project_id)`
- `appeal_until timestamptz`
- `(project_id) → tm_project(id)`

### tm_team_grade

- `id text primary key`
- `report_id text not null`
- `team_id text not null`
- `common_score double precision not null`
- `unique (report_id)`
- `(report_id) → tm_final_report(id)`
- `(team_id) → tm_project_team(id)`

### tm_individual_grade

- `id text primary key`
- `team_grade_id text not null`
- `member_id text not null`
- `total_score double precision not null`
- `unique (team_grade_id,member_id)`
- `(team_grade_id) → tm_team_grade(id)`
- `(member_id) → tm_team_member(id)`

### tm_grade_component

- `id text primary key`
- `individual_grade_id text`
- `team_grade_id text`
- `type text not null`
- `value double precision not null`
- `source_status text not null`
- `(individual_grade_id) → tm_individual_grade(id)`
- `(team_grade_id) → tm_team_grade(id)`
- `check(num_nonnulls(individual_grade_id,team_grade_id)=1)`

### tm_appeal

- `id text primary key`
- `report_id text not null`
- `sender_id text not null`
- `content text not null`
- `sent_at timestamptz not null`
- `status text not null`
- `resolved_by text`
- `resolved_at timestamptz`
- `result text`
- `(report_id) → tm_final_report(id)`
- `(sender_id) → tm_team_member(id)`
- `(resolved_by) → tm_user(id)`

### tm_grade_adjustment

- `id text primary key`
- `component_id text not null`
- `appeal_id text`
- `old_score double precision not null`
- `new_score double precision not null`
- `reason text not null`
- `changed_by text not null`
- `at timestamptz not null`
- `(component_id) → tm_grade_component(id)`
- `(appeal_id) → tm_appeal(id)`
- `(changed_by) → tm_user(id)`
