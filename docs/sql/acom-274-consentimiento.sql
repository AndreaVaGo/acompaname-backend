-- ACOM-274: consentimiento explícito de la familia al enviar una solicitud (RGPD, art. 9)
-- Producción usa ddl-auto=validate, así que estas columnas hay que crearlas A MANO
-- ANTES de desplegar la versión del back que trae los campos fechaConsentimiento y versionConsentimiento.
-- En local (ddl-auto=update) Hibernate las crea solo.
-- Vacías (NULL) significa que la solicitud es anterior a la casilla de consentimiento.

ALTER TABLE solicitudes
  ADD COLUMN fecha_consentimiento DATETIME(6) NULL,
  ADD COLUMN version_consentimiento VARCHAR(255) NULL;
