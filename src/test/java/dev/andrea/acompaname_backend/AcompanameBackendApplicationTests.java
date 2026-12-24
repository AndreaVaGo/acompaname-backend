package dev.andrea.acompaname_backend;

import org.junit.jupiter.api.Test;
import org.springframework.boot.test.context.SpringBootTest;

import dev.andrea.acompaname_backend.support.ContenedorMySqlAplicacion;

@SpringBootTest
// Usa la base de datos de los tests (contenedor), no la de desarrollo local
class AcompanameBackendApplicationTests extends ContenedorMySqlAplicacion {

	@Test
	void contextLoads() {
	}

}
