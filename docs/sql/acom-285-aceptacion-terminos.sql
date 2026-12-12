-- ACOM-285: aceptación de los términos y la política de privacidad al registrarse (RGPD)
-- Producción usa ddl-auto=validate, así que estas columnas hay que crearlas A MANO
-- ANTES de desplegar la versión del back que trae los campos fechaAceptacionTerminos y versionTerminos.
-- En local (ddl-auto=update) Hibernate las crea solo.
-- Vacías (NULL) significa que la cuenta es anterior a la casilla de aceptación.

ALTER TABLE usuarios
  ADD COLUMN fecha_aceptacion_terminos DATETIME(6) NULL,
  ADD COLUMN version_terminos VARCHAR(255) NULL;
