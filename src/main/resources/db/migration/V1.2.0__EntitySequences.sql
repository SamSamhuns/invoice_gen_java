-- Hibernate ORM 6+ (Quarkus 3) gives each entity its own sequence, <entity>_SEQ with increment 50,
-- instead of the shared HIBERNATE_SEQUENCE. Quarkus' default pooled-lo optimizer reads the sequence
-- value as the first id of a block of 50, so each sequence starts after the ids already in its table.
CREATE SEQUENCE JOB_SEQ START WITH (SELECT COALESCE(MAX(ID), 0) + 1 FROM JOB) INCREMENT BY 50;
CREATE SEQUENCE WORKSPACE_SEQ START WITH (SELECT COALESCE(MAX(ID), 0) + 1 FROM WORKSPACE) INCREMENT BY 50;

DROP SEQUENCE HIBERNATE_SEQUENCE;
