alter table app_user
    add column email varchar(254),
    add constraint app_user_email_key unique (email),
    add constraint app_user_email_lowercase check (email = lower(email));
