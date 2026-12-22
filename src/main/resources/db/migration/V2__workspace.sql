alter table tm_topic_registration alter column representative_id drop not null;
alter table tm_final_report add column appeal_until timestamptz;
alter table tm_criterion add column weight double precision not null default 1 check (weight > 0);
