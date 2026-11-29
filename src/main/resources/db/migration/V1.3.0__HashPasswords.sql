-- Replace the clear-text passwords of V1.0.0 with bcrypt hashes in Modular Crypt Format. The bcrypt password
-- mapper of Elytron reads this format (see application.properties). The passwords do not change: they are the
-- default passwords that the README gives. Use them only on localhost.
-- Made with io.quarkus.elytron.security.common.BcryptUtil.bcryptHash(password), cost 10.
UPDATE BUILTIN_USERS SET PASSWORD = '$2a$10$HfcMuDsw3Tncqw6MxVHN..1lEHAqgvyVJ1DAI83v1KmhVv6.AP25i' WHERE USERNAME = 'admin';
UPDATE BUILTIN_USERS SET PASSWORD = '$2a$10$tC4SmzeXI1ShQIJYgx9ez.2P2XtB2qhoF3EQf3cjkvyZ1uZIBTLs.' WHERE USERNAME = 'sheldon';
UPDATE BUILTIN_USERS SET PASSWORD = '$2a$10$TaydFem9pskIefl4w7XkB.2EcNAxdFAbQHw//o6Wv4M5zOHTw.yqy' WHERE USERNAME = 'penny';
