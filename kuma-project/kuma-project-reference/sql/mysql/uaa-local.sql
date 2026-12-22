-- Local kuma_uaa only. Existing clients, permissions and role grants are preserved.
START TRANSACTION;
INSERT INTO oauth2_registered_client
    (id, client_id, client_name, client_authentication_methods,
     authorization_grant_types, redirect_uris, scopes, client_settings, token_settings)
SELECT UUID(), 'reference', 'Kuma Reference Local', 'none',
       'authorization_code', 'http://127.0.0.1:19093/callback', 'reference',
       '{"@class":"java.util.Collections$UnmodifiableMap","settings.client.require-proof-key":true,"settings.client.require-authorization-consent":true}',
       '{"@class":"java.util.Collections$UnmodifiableMap","settings.token.access-token-format":{"@class":"org.springframework.security.oauth2.server.authorization.settings.OAuth2TokenFormat","value":"self-contained"}}'
WHERE NOT EXISTS (SELECT 1 FROM oauth2_registered_client WHERE client_id = 'reference');

INSERT INTO uaa_permission (code, name)
VALUES ('reference:orders:read', 'Reference - Read orders'),
       ('reference:orders:write', 'Reference - Write orders'),
       ('reference:scope:main', 'Reference - MAIN'),
       ('reference:scope:sandbox', 'Reference - SANDBOX'),
       ('reference:metrics:read', 'Reference - Read metrics')
ON DUPLICATE KEY UPDATE code = uaa_permission.code;
COMMIT;
