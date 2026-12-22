-- Supply @reference_web_hash as a Spring {bcrypt} encoded secret before running.
INSERT INTO oauth2_registered_client
    (id, client_id, client_secret, client_name, client_authentication_methods,
     authorization_grant_types, redirect_uris, scopes, client_settings, token_settings)
SELECT UUID(), 'reference-web', @reference_web_hash, 'Kuma Reference Web', 'client_secret_basic',
       'authorization_code,refresh_token',
       'http://localhost:19092/login/oauth2/code/reference,http://127.0.0.1:19092/login/oauth2/code/reference',
       'openid,profile,offline_access',
       '{"@class":"java.util.Collections$UnmodifiableMap","settings.client.require-proof-key":true,"settings.client.require-authorization-consent":true}',
       token_settings
FROM oauth2_registered_client
WHERE client_id = 'blog' AND @reference_web_hash IS NOT NULL
  AND NOT EXISTS (SELECT 1 FROM oauth2_registered_client WHERE client_id = 'reference-web');
