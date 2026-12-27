-- Mỗi service một database và một user riêng; user này không kết nối được database của service khác.
\set ON_ERROR_STOP on

CREATE ROLE patient_user LOGIN PASSWORD :'patient_pw';
CREATE DATABASE patient_db OWNER patient_user;
REVOKE CONNECT ON DATABASE patient_db FROM PUBLIC;

CREATE ROLE doctor_user LOGIN PASSWORD :'doctor_pw';
CREATE DATABASE doctor_db OWNER doctor_user;
REVOKE CONNECT ON DATABASE doctor_db FROM PUBLIC;

CREATE ROLE appointment_user LOGIN PASSWORD :'appointment_pw';
CREATE DATABASE appointment_db OWNER appointment_user;
REVOKE CONNECT ON DATABASE appointment_db FROM PUBLIC;

CREATE ROLE examination_user LOGIN PASSWORD :'examination_pw';
CREATE DATABASE examination_db OWNER examination_user;
REVOKE CONNECT ON DATABASE examination_db FROM PUBLIC;

CREATE ROLE billing_user LOGIN PASSWORD :'billing_pw';
CREATE DATABASE billing_db OWNER billing_user;
REVOKE CONNECT ON DATABASE billing_db FROM PUBLIC;

CREATE ROLE notification_user LOGIN PASSWORD :'notification_pw';
CREATE DATABASE notification_db OWNER notification_user;
REVOKE CONNECT ON DATABASE notification_db FROM PUBLIC;
