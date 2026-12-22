create table tm_user (
    id text primary key,
    full_name text not null,
    email text not null
);

create table tm_student (
    id text primary key,
    user_id text not null,
    class_name text not null,
    unique (user_id)
);

create table tm_course (
    id text primary key,
    name text not null,
    manager_id text not null,
    instructor_id text not null,
    assessment_criteria jsonb not null,
    calculator_type text not null
);

create table tm_enrollment (
    id text primary key,
    course_id text not null,
    student_id text not null,
    unique (course_id,student_id)
);

create table tm_student_profile (
    id text primary key,
    student_id text not null,
    skills jsonb not null,
    experience text,
    updated_at timestamptz not null,
    unique (student_id)
);

create table tm_grade (
    id text primary key,
    profile_id text not null,
    course_code text not null,
    semester text not null,
    score double precision not null,
    credits integer not null,
    source text not null,
    unique (profile_id,course_code,semester)
);

create table tm_skill_evidence (
    id text primary key,
    profile_id text not null,
    file_id text not null,
    evidence_type text not null,
    description text,
    verification_status text not null,
    verified_skills jsonb,
    verified_at timestamptz
);

create table tm_course_competency (
    id text primary key,
    profile_id text not null,
    course_id text not null,
    result text,
    calculated_at timestamptz not null,
    has_missing_grades boolean not null,
    unique (profile_id,course_id)
);

create table tm_team_formation_round (
    id text primary key,
    course_id text not null,
    opened_at timestamptz not null,
    closed_at timestamptz not null,
    criteria jsonb not null
);

create table tm_team_application (
    id text primary key,
    round_id text not null,
    sender_id text,
    additional_criteria text
);

create table tm_participation_registration (
    id text primary key,
    round_id text not null,
    student_id text not null,
    application_id text,
    preferred_topic_id text,
    competency_id text,
    preferred_role text not null,
    preference text,
    unique (round_id,student_id)
);

create table tm_team_plan (
    id text primary key,
    round_id text not null,
    version integer not null,
    status text not null,
    finalized_at timestamptz
);

create table tm_team_allocation (
    id text primary key,
    plan_id text not null,
    registration_id text not null,
    proposed_team text,
    proposed_role text,
    unique (plan_id,registration_id)
);

create table tm_project_team (
    id text primary key,
    round_id text not null,
    plan_id text not null,
    application_id text not null,
    name text not null,
    status text not null,
    unique (application_id)
);

create table tm_team_member (
    id text primary key,
    team_id text not null,
    student_id text not null,
    team_role text not null,
    specialty text not null,
    unique (team_id,student_id)
);

create table tm_topic (
    id text primary key,
    round_id text not null,
    name text not null,
    requirements text not null,
    team_limit integer not null,
    status text not null
);

create table tm_topic_registration (
    id text primary key,
    application_id text not null,
    round_id text not null,
    representative_id text not null,
    topic_id text,
    status text not null,
    unique (application_id)
);

create table tm_topic_registration_round (
    id text primary key,
    course_id text not null,
    formation_round_id text not null,
    opened_at timestamptz not null,
    closed_at timestamptz not null,
    allow_proposals boolean not null,
    unique (formation_round_id)
);

create table tm_topic_proposal (
    id text primary key,
    registration_id text not null,
    content text not null,
    version integer not null,
    status text not null
);

create table tm_proposal_feedback (
    id text primary key,
    proposal_id text not null,
    instructor_id text not null,
    version integer not null,
    decision text not null,
    content text not null,
    at timestamptz not null
);

create table tm_project (
    id text primary key,
    team_id text not null,
    round_id text not null,
    topic_id text not null,
    end_date timestamptz,
    status text not null,
    unique (team_id)
);

create table tm_task_plan (
    id text primary key,
    project_id text not null,
    created_by text not null,
    created_at timestamptz not null
);

create table tm_task (
    id text primary key,
    plan_id text not null,
    title text not null,
    week integer not null,
    deadline timestamptz not null,
    position text not null,
    version integer not null,
    reported_status text not null,
    approval_status text not null
);

create table tm_task_assignment (
    id text primary key,
    task_id text not null,
    member_id text not null,
    assigned_at timestamptz not null,
    accepted_at timestamptz,
    finished_at timestamptz
);

create table tm_task_report (
    id text primary key,
    task_id text not null,
    submitter_id text not null,
    content text not null,
    status text not null,
    submitted_at timestamptz not null
);

create table tm_commit_evidence (
    id text primary key,
    report_id text not null,
    task_id text not null,
    commit_hash text not null
);

create table tm_report_comment (
    id text primary key,
    report_id text not null,
    author_id text not null,
    content text not null,
    at timestamptz not null
);

create table tm_progress_update (
    id text primary key,
    task_id text not null,
    updated_by text not null,
    reported_status text not null,
    note text,
    result text,
    at timestamptz not null,
    percentage double precision
);

create table tm_completion_approval (
    id text primary key,
    update_id text not null,
    leader_id text not null,
    at timestamptz not null,
    unique (update_id)
);

create table tm_progress_comment (
    id text primary key,
    project_id text not null,
    author_id text not null,
    text text not null,
    at timestamptz not null
);

create table tm_review_round (
    id text primary key,
    project_id text not null,
    opened_at timestamptz not null,
    closed_at timestamptz not null,
    status text not null,
    confirmed_at timestamptz
);

create table tm_criterion (
    id text primary key,
    round_id text not null,
    name text not null,
    required boolean not null,
    max_score double precision not null
);

create table tm_review_form (
    id text primary key,
    round_id text not null,
    sender_id text not null,
    recipient_id text not null,
    comment text,
    sent_at timestamptz not null,
    unique (round_id,sender_id,recipient_id)
);

create table tm_review_detail (
    id text primary key,
    form_id text not null,
    criterion_id text not null,
    score double precision not null,
    unique (form_id,criterion_id)
);

create table tm_review_result (
    id text primary key,
    round_id text not null,
    member_id text not null,
    aggregate_score double precision,
    received_count integer not null,
    expected_review_count integer not null,
    unique (round_id,member_id)
);

create table tm_criterion_result (
    id text primary key,
    result_id text not null,
    criterion_id text not null,
    aggregate_score double precision,
    valid_review_count integer not null,
    unique (result_id,criterion_id)
);

create table tm_final_review (
    project_id text not null,
    member_id text not null,
    result_id text not null,
    confirmed_at timestamptz,
    primary key(project_id, member_id),
    unique (result_id)
);

create table tm_final_report (
    id text primary key,
    project_id text not null,
    status text not null,
    published_at timestamptz,
    version integer not null,
    source_snapshot jsonb not null,
    captured_at timestamptz not null,
    missing_data jsonb not null,
    unique (project_id)
);

create table tm_team_grade (
    id text primary key,
    report_id text not null,
    team_id text not null,
    common_score double precision not null,
    unique (report_id)
);

create table tm_individual_grade (
    id text primary key,
    team_grade_id text not null,
    member_id text not null,
    total_score double precision not null,
    unique (team_grade_id,member_id)
);

create table tm_grade_component (
    id text primary key,
    individual_grade_id text,
    team_grade_id text,
    type text not null,
    value double precision not null,
    source_status text not null
);

create table tm_appeal (
    id text primary key,
    report_id text not null,
    sender_id text not null,
    content text not null,
    sent_at timestamptz not null,
    status text not null,
    resolved_by text,
    resolved_at timestamptz,
    result text
);

create table tm_grade_adjustment (
    id text primary key,
    component_id text not null,
    appeal_id text,
    old_score double precision not null,
    new_score double precision not null,
    reason text not null,
    changed_by text not null,
    at timestamptz not null
);

alter table tm_student add foreign key (user_id) references tm_user(id);
create index on tm_student (user_id);
alter table tm_course add foreign key (manager_id) references tm_user(id);
create index on tm_course (manager_id);
alter table tm_course add foreign key (instructor_id) references tm_user(id);
create index on tm_course (instructor_id);
alter table tm_enrollment add foreign key (course_id) references tm_course(id);
create index on tm_enrollment (course_id);
alter table tm_enrollment add foreign key (student_id) references tm_student(id);
create index on tm_enrollment (student_id);
alter table tm_student_profile add foreign key (student_id) references tm_student(id);
create index on tm_student_profile (student_id);
alter table tm_grade add foreign key (profile_id) references tm_student_profile(id);
create index on tm_grade (profile_id);
alter table tm_skill_evidence add foreign key (profile_id) references tm_student_profile(id);
create index on tm_skill_evidence (profile_id);
alter table tm_course_competency add foreign key (profile_id) references tm_student_profile(id);
create index on tm_course_competency (profile_id);
alter table tm_course_competency add foreign key (course_id) references tm_course(id);
create index on tm_course_competency (course_id);
alter table tm_team_formation_round add foreign key (course_id) references tm_course(id);
create index on tm_team_formation_round (course_id);
alter table tm_team_application add foreign key (round_id) references tm_team_formation_round(id);
create index on tm_team_application (round_id);
alter table tm_team_application add foreign key (sender_id) references tm_student(id);
create index on tm_team_application (sender_id);
alter table tm_participation_registration add foreign key (round_id) references tm_team_formation_round(id);
create index on tm_participation_registration (round_id);
alter table tm_participation_registration add foreign key (student_id) references tm_student(id);
create index on tm_participation_registration (student_id);
alter table tm_participation_registration add foreign key (application_id) references tm_team_application(id);
create index on tm_participation_registration (application_id);
alter table tm_participation_registration add foreign key (preferred_topic_id) references tm_topic(id);
create index on tm_participation_registration (preferred_topic_id);
alter table tm_participation_registration add foreign key (competency_id) references tm_course_competency(id);
create index on tm_participation_registration (competency_id);
alter table tm_team_plan add foreign key (round_id) references tm_team_formation_round(id);
create index on tm_team_plan (round_id);
alter table tm_team_allocation add foreign key (plan_id) references tm_team_plan(id);
create index on tm_team_allocation (plan_id);
alter table tm_team_allocation add foreign key (registration_id) references tm_participation_registration(id);
create index on tm_team_allocation (registration_id);
alter table tm_project_team add foreign key (round_id) references tm_team_formation_round(id);
create index on tm_project_team (round_id);
alter table tm_project_team add foreign key (plan_id) references tm_team_plan(id);
create index on tm_project_team (plan_id);
alter table tm_project_team add foreign key (application_id) references tm_team_application(id);
create index on tm_project_team (application_id);
alter table tm_team_member add foreign key (team_id) references tm_project_team(id);
create index on tm_team_member (team_id);
alter table tm_team_member add foreign key (student_id) references tm_student(id);
create index on tm_team_member (student_id);
alter table tm_topic add foreign key (round_id) references tm_topic_registration_round(id);
create index on tm_topic (round_id);
alter table tm_topic_registration add foreign key (application_id) references tm_team_application(id);
create index on tm_topic_registration (application_id);
alter table tm_topic_registration add foreign key (round_id) references tm_topic_registration_round(id);
create index on tm_topic_registration (round_id);
alter table tm_topic_registration add foreign key (representative_id) references tm_student(id);
create index on tm_topic_registration (representative_id);
alter table tm_topic_registration add foreign key (topic_id) references tm_topic(id);
create index on tm_topic_registration (topic_id);
alter table tm_topic_registration_round add foreign key (course_id) references tm_course(id);
create index on tm_topic_registration_round (course_id);
alter table tm_topic_registration_round add foreign key (formation_round_id) references tm_team_formation_round(id);
create index on tm_topic_registration_round (formation_round_id);
alter table tm_topic_proposal add foreign key (registration_id) references tm_topic_registration(id);
create index on tm_topic_proposal (registration_id);
alter table tm_proposal_feedback add foreign key (proposal_id) references tm_topic_proposal(id);
create index on tm_proposal_feedback (proposal_id);
alter table tm_proposal_feedback add foreign key (instructor_id) references tm_user(id);
create index on tm_proposal_feedback (instructor_id);
alter table tm_project add foreign key (team_id) references tm_project_team(id);
create index on tm_project (team_id);
alter table tm_project add foreign key (round_id) references tm_topic_registration_round(id);
create index on tm_project (round_id);
alter table tm_project add foreign key (topic_id) references tm_topic(id);
create index on tm_project (topic_id);
alter table tm_task_plan add foreign key (project_id) references tm_project(id);
create index on tm_task_plan (project_id);
alter table tm_task_plan add foreign key (created_by) references tm_team_member(id);
create index on tm_task_plan (created_by);
alter table tm_task add foreign key (plan_id) references tm_task_plan(id);
create index on tm_task (plan_id);
alter table tm_task_assignment add foreign key (task_id) references tm_task(id);
create index on tm_task_assignment (task_id);
alter table tm_task_assignment add foreign key (member_id) references tm_team_member(id);
create index on tm_task_assignment (member_id);
alter table tm_task_report add foreign key (task_id) references tm_task(id);
create index on tm_task_report (task_id);
alter table tm_task_report add foreign key (submitter_id) references tm_team_member(id);
create index on tm_task_report (submitter_id);
alter table tm_commit_evidence add foreign key (report_id) references tm_task_report(id);
create index on tm_commit_evidence (report_id);
alter table tm_commit_evidence add foreign key (task_id) references tm_task(id);
create index on tm_commit_evidence (task_id);
alter table tm_report_comment add foreign key (report_id) references tm_task_report(id);
create index on tm_report_comment (report_id);
alter table tm_report_comment add foreign key (author_id) references tm_user(id);
create index on tm_report_comment (author_id);
alter table tm_progress_update add foreign key (task_id) references tm_task(id);
create index on tm_progress_update (task_id);
alter table tm_progress_update add foreign key (updated_by) references tm_team_member(id);
create index on tm_progress_update (updated_by);
alter table tm_completion_approval add foreign key (update_id) references tm_progress_update(id);
create index on tm_completion_approval (update_id);
alter table tm_completion_approval add foreign key (leader_id) references tm_team_member(id);
create index on tm_completion_approval (leader_id);
alter table tm_progress_comment add foreign key (project_id) references tm_project(id);
create index on tm_progress_comment (project_id);
alter table tm_progress_comment add foreign key (author_id) references tm_user(id);
create index on tm_progress_comment (author_id);
alter table tm_review_round add foreign key (project_id) references tm_project(id);
create index on tm_review_round (project_id);
alter table tm_criterion add foreign key (round_id) references tm_review_round(id);
create index on tm_criterion (round_id);
alter table tm_review_form add foreign key (round_id) references tm_review_round(id);
create index on tm_review_form (round_id);
alter table tm_review_form add foreign key (sender_id) references tm_team_member(id);
create index on tm_review_form (sender_id);
alter table tm_review_form add foreign key (recipient_id) references tm_team_member(id);
create index on tm_review_form (recipient_id);
alter table tm_review_detail add foreign key (form_id) references tm_review_form(id);
create index on tm_review_detail (form_id);
alter table tm_review_detail add foreign key (criterion_id) references tm_criterion(id);
create index on tm_review_detail (criterion_id);
alter table tm_review_result add foreign key (round_id) references tm_review_round(id);
create index on tm_review_result (round_id);
alter table tm_review_result add foreign key (member_id) references tm_team_member(id);
create index on tm_review_result (member_id);
alter table tm_criterion_result add foreign key (result_id) references tm_review_result(id);
create index on tm_criterion_result (result_id);
alter table tm_criterion_result add foreign key (criterion_id) references tm_criterion(id);
create index on tm_criterion_result (criterion_id);
alter table tm_final_review add foreign key (project_id) references tm_project(id);
create index on tm_final_review (project_id);
alter table tm_final_review add foreign key (member_id) references tm_team_member(id);
create index on tm_final_review (member_id);
alter table tm_final_review add foreign key (result_id) references tm_review_result(id);
create index on tm_final_review (result_id);
alter table tm_final_report add foreign key (project_id) references tm_project(id);
create index on tm_final_report (project_id);
alter table tm_team_grade add foreign key (report_id) references tm_final_report(id);
create index on tm_team_grade (report_id);
alter table tm_team_grade add foreign key (team_id) references tm_project_team(id);
create index on tm_team_grade (team_id);
alter table tm_individual_grade add foreign key (team_grade_id) references tm_team_grade(id);
create index on tm_individual_grade (team_grade_id);
alter table tm_individual_grade add foreign key (member_id) references tm_team_member(id);
create index on tm_individual_grade (member_id);
alter table tm_grade_component add foreign key (individual_grade_id) references tm_individual_grade(id);
create index on tm_grade_component (individual_grade_id);
alter table tm_grade_component add foreign key (team_grade_id) references tm_team_grade(id);
create index on tm_grade_component (team_grade_id);
alter table tm_appeal add foreign key (report_id) references tm_final_report(id);
create index on tm_appeal (report_id);
alter table tm_appeal add foreign key (sender_id) references tm_team_member(id);
create index on tm_appeal (sender_id);
alter table tm_appeal add foreign key (resolved_by) references tm_user(id);
create index on tm_appeal (resolved_by);
alter table tm_grade_adjustment add foreign key (component_id) references tm_grade_component(id);
create index on tm_grade_adjustment (component_id);
alter table tm_grade_adjustment add foreign key (appeal_id) references tm_appeal(id);
create index on tm_grade_adjustment (appeal_id);
alter table tm_grade_adjustment add foreign key (changed_by) references tm_user(id);
create index on tm_grade_adjustment (changed_by);
create unique index one_current_assignment on tm_task_assignment(task_id) where finished_at is null;
create unique index one_leader on tm_team_member(team_id) where team_role='LEADER';
create unique index one_final_plan on tm_team_plan(round_id) where status='FINAL';
create unique index one_draft on tm_team_plan(round_id) where status='DRAFT';
alter table tm_review_form add check(sender_id <> recipient_id);
alter table tm_grade_component add check(num_nonnulls(individual_grade_id,team_grade_id)=1);
alter table tm_progress_update add check(percentage between 0 and 100);
alter table tm_criterion add check(max_score > 0);
alter table tm_review_detail add check(score >= 0);
alter table tm_topic add check(team_limit > 0);
alter table tm_review_round add check(closed_at > opened_at);
create table tm_access_token(token_hash text primary key, user_id text not null references tm_user(id), expires_at timestamptz not null);
create table tm_grade_source(student_id text references tm_student(id),course_code text,semester text,score double precision not null check(score between 0 and 10),credits int not null check(credits>0),primary key(student_id,course_code,semester));
create table tm_notification(plan_id text references tm_team_plan(id),student_id text references tm_student(id),message text not null,primary key(plan_id,student_id));
