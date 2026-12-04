alter table app_user drop constraint app_user_role_check;

update app_user set role = 'EMPLOYEE' where role = 'WORKER';

alter table app_user
    add constraint app_user_role_check check (role in ('ADMIN', 'MANAGER', 'EMPLOYEE')),
    add column active                boolean   not null default true,
    add column failed_login_attempts integer   not null default 0 check (failed_login_attempts >= 0),
    add column locked_until          timestamp;
