alter table stock_movement
    alter column occurred_at type timestamptz using occurred_at at time zone 'Europe/Sofia';

alter table app_user
    alter column locked_until type timestamptz using locked_until at time zone 'Europe/Sofia';
